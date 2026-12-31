package engine;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;

import engine.Sound.Instrument;
import resid.ISIDDefs.sampling_method;
import resid.SID;

/**
 * Plays instruments on an emulated SID, the sound chip of the Commodore 64: three voices that sound
 * at the same time.
 *
 * <p>The chip is reSID, by Dag Lem, ported to Java by Ken Händel and taken from JaC64
 * (https://github.com/catseye/JaC64). It is in the package {@code resid}, unchanged, under the GNU
 * General Public License. This class hides its registers: it shares the notes out among the voices
 * and sends what the chip plays to the sound card.
 *
 * <p>A thread of its own asks the chip for a short block of sound after another, silence included,
 * and writes it to the sound card. The game only presses and releases keys, so it never waits.
 */
final class Synthesizer {
    /** Cycles per second of the clock of a European Commodore 64. */
    private static final double CLOCK_HZ = 985_248;
    private static final int SAMPLES_PER_SECOND = 44_100;
    /** Samples the chip plays at a time: 10 ms, which is also the precision of the notes. */
    private static final int BLOCK = SAMPLES_PER_SECOND / 100;

    // Registers of the SID. Each voice has seven, one voice after another; the volume is common.
    private static final int FREQUENCY_LOW = 0;
    private static final int FREQUENCY_HIGH = 1;
    private static final int PULSE_WIDTH_HIGH = 3;
    private static final int CONTROL = 4;
    private static final int ATTACK_DECAY = 5;
    private static final int SUSTAIN_RELEASE = 6;
    private static final int VOLUME = 24;

    private final SID sid = new SID();
    private final Voice[] voices = {new Voice(0), new Voice(1), new Voice(2)};
    private volatile boolean closed;

    Synthesizer() {
        sid.set_sampling_parameters(CLOCK_HZ, sampling_method.SAMPLE_FAST, SAMPLES_PER_SECOND, -1, 0.97);
        sid.write(VOLUME, 15);
        // The chip clicks when it is switched on: its first second is thrown away.
        for (int i = 0; i < 100; i++) {
            nextBlock();
        }
        Thread player = new Thread(this::playLoop, "sound-synthesizer");
        player.setDaemon(true);
        player.start();
    }

    /** Plays one note, which ends by itself. */
    void play(Instrument instrument, double hz, int durationMs) {
        slide(instrument, hz, hz, durationMs);
    }

    /** Plays one note that slides from one frequency to another and ends by itself. */
    synchronized void slide(Instrument instrument, double fromHz, double toHz, int durationMs) {
        Voice voice = voiceForNote();
        if (voice != null) {
            int samples = (int) (durationMs * (long) SAMPLES_PER_SECOND / 1000);
            voice.press(instrument, fromHz, Math.max(1, samples));
            voice.slideTo(toHz);
        }
    }

    /** Starts a note that lasts until {@link #stop}; if it already sounds, it goes on. */
    synchronized void start(Instrument instrument, double hz) {
        for (Voice voice : voices) {
            if (voice.held && voice.instrument == instrument) {
                return;
            }
        }
        Voice voice = voiceForNote();
        if (voice != null) {
            voice.press(instrument, hz, 0);
            voice.held = true;
        }
    }

    /** Ends the note that {@link #start} began with the instrument, if there is one. */
    synchronized void stop(Instrument instrument) {
        for (Voice voice : voices) {
            if (voice.held && voice.instrument == instrument) {
                voice.release();
            }
        }
    }

    /** Ends all the notes begun with {@link #start}. */
    synchronized void stopAll() {
        for (Voice voice : voices) {
            if (voice.held) {
                voice.release();
            }
        }
    }

    void shutdown() {
        closed = true;
    }

    /**
     * The voice for a new note: the one that has fewest samples left, so a free one if there is
     * any. Held notes are never cut.
     *
     * @return the voice, or {@code null} when the three are held
     */
    private Voice voiceForNote() {
        Voice best = null;
        for (Voice voice : voices) {
            if (!voice.held && (best == null || voice.samplesLeft < best.samplesLeft)) {
                best = voice;
            }
        }
        return best;
    }

    /** Sends what the chip plays to the sound card, block after block, until the game closes. */
    private void playLoop() {
        AudioFormat format = new AudioFormat(SAMPLES_PER_SECOND, 16, 1, true, false);
        byte[] bytes = new byte[BLOCK * 2];
        try (SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
            // Six blocks wait in the card: fewer answer sooner, more resist a busy computer.
            line.open(format, bytes.length * 6);
            line.start();
            while (!closed) {
                toBytes(nextBlock(), bytes);
                line.write(bytes, 0, bytes.length);    // waits until there is room
            }
        } catch (LineUnavailableException | IllegalArgumentException e) {
            System.err.println("Audio not available: " + e.getMessage());
        }
    }

    /** The next samples of the chip, with its three voices already mixed. */
    synchronized short[] nextBlock() {
        for (Voice voice : voices) {
            voice.countDown();
        }
        short[] block = new short[BLOCK];
        // More cycles than needed: the chip stops when the block is full.
        sid.clock(sid.new CycleCount((int) CLOCK_HZ), block, BLOCK, 1);
        return block;
    }

    /** Each sample as two bytes, the low one first, as the sound card wants them. */
    private static void toBytes(short[] samples, byte[] bytes) {
        for (int i = 0; i < samples.length; i++) {
            bytes[2 * i] = (byte) samples[i];
            bytes[2 * i + 1] = (byte) (samples[i] >> 8);
        }
    }

    /** One of the three voices of the chip: a key that is pressed and released. */
    private final class Voice {
        /** First of the seven registers of this voice. */
        private final int base;
        private Instrument instrument;
        /** Whether the note lasts until it is stopped. */
        private boolean held;
        /** Samples until the key is released by itself; 0 when it is already up. */
        private int samplesLeft;
        /** Frequency of the note now, and how much it changes with each block of sound. */
        private double hz;
        private double hzPerBlock;

        Voice(int number) {
            base = number * 7;    // each voice has seven registers
        }

        void press(Instrument newInstrument, double newHz, int samples) {
            release();    // the chip only starts a note when the key goes from up to down
            instrument = newInstrument;
            samplesLeft = samples;
            hzPerBlock = 0;
            setFrequency(newHz);
            sid.write(base + PULSE_WIDTH_HIGH, 8);    // half up and half down: a square wave
            sid.write(base + ATTACK_DECAY, instrument.attack() << 4 | instrument.decay());
            sid.write(base + SUSTAIN_RELEASE, instrument.sustain() << 4 | instrument.release());
            sid.write(base + CONTROL, waveBit() | 1);    // the last bit holds the key down
        }

        /** The frequency will reach this one when the note ends. */
        void slideTo(double endHz) {
            hzPerBlock = (endHz - hz) * BLOCK / samplesLeft;
        }

        private void setFrequency(double newHz) {
            hz = newHz;
            // The chip measures the frequency in steps of its clock divided by 2^24.
            int frequency = (int) Math.min(0xFFFF, Math.round(hz * (1 << 24) / CLOCK_HZ));
            sid.write(base + FREQUENCY_LOW, frequency & 0xFF);
            sid.write(base + FREQUENCY_HIGH, frequency >> 8);
        }

        /** Lifts the key: the note dies away with the release of its instrument. */
        void release() {
            held = false;
            samplesLeft = 0;
            if (instrument != null) {
                sid.write(base + CONTROL, waveBit());
            }
        }

        /** A block of sound goes by: the note slides, and the key is lifted when its time is over. */
        void countDown() {
            if (samplesLeft > 0) {
                samplesLeft -= BLOCK;
                if (samplesLeft <= 0) {
                    release();
                } else if (hzPerBlock != 0) {
                    setFrequency(hz + hzPerBlock);
                }
            }
        }

        /** Bit of the control register that chooses the wave. */
        private int waveBit() {
            return switch (instrument.wave()) {
                case TRIANGLE -> 0x10;
                case SAWTOOTH -> 0x20;
                case PULSE -> 0x40;
                case NOISE -> 0x80;
            };
        }
    }
}
