package game;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import java.util.ArrayDeque;
import java.util.Random;

/**
 * Tones and noise by synthesis, on the Java Sound API.
 * <p>
 * One daemon thread owns the output line: it negotiates the format, opens the
 * device once and then writes until the player closes. Between sounds, it writes
 * silence, so the line is never left dry: a line that runs out of data restarts
 * with a click, which is exactly what a new sound would then sound like.
 * </p>
 * <p>
 * At most four sounds wait for that thread. When it falls behind, new requests
 * are dropped instead of played late, so the sound stays with the animation.
 * A sustained hiss, when requested, takes over the line until it is stopped;
 * queued sounds wait for it.
 * </p>
 */
final class Synthesizer {

    /** Preferred audio formats, tried in order until one is supported. */
    private static final AudioFormat[] FORMATS = {
            new AudioFormat(44100f, 16, 1, true, false),
            new AudioFormat(22050f, 16, 1, true, false),
            new AudioFormat(8000f, 8, 1, true, false)
    };
    private static final int TONE_DURATION_MS = 75;
    private static final int MIN_FREQUENCY_HZ = 200;
    private static final int MAX_FREQUENCY_HZ = 800;
    /** Sample amplitude for 8-bit audio, kept well below 127 so the feedback stays quiet. */
    private static final int TONE_VOLUME = 60;
    /** Sample amplitude for 16-bit audio, scaled to match the 8-bit loudness. */
    private static final int TONE_VOLUME_16_BIT = 6000;
    /** Maximum sounds waiting for the audio thread; extra requests are dropped. */
    private static final int MAX_PENDING = 4;
    /** Longest noise burst, so one request can never allocate an unbounded buffer. */
    private static final int MAX_NOISE_MS = 1000;
    /** Slow waver of the sustained hiss, in Hz: propulsion, not blows. */
    private static final double HISS_WAVER_HZ = 8;
    /** Depth of the waver: the amplitude swings between 70% and 100%, never to silence. */
    private static final double HISS_WAVER_DEPTH = 0.3;
    /** Fade-in of the first block of a hiss, so it breathes in instead of clicking. */
    private static final int HISS_ATTACK_MS = 10;

    /** One queued sound: a tone when frequency is above zero, noise when it is zero. */
    private record Request(int frequency, int durationMs, double volume) {
    }

    /** Sounds waiting for the audio thread, oldest first; guarded by itself. */
    private final ArrayDeque<Request> pending = new ArrayDeque<>();
    /** The open output line, or {@code null} while it is not open yet. */
    private volatile SourceDataLine line;
    /** One tone of samples, rewritten by every tone; owned by the audio thread. */
    private byte[] buffer;
    /** Set when the player closes, or when the system has no audio: ends the audio thread. */
    private volatile boolean closed;
    /** Source of the white noise; owned by the audio thread. */
    private final Random random = new Random();
    /** Sustained hiss requested by the player; the audio thread acts on it. */
    private volatile boolean hissing;
    private volatile double hissVolume;
    /** Phase of the waver, kept across blocks so they join without a seam; audio thread only. */
    private double hissPhase;

    /** Starts the audio thread, which opens the line on its first step. */
    Synthesizer() {
        Thread worker = new Thread(this::playLoop, "sound-synthesizer");
        worker.setDaemon(true);
        worker.start();
    }

    void playTone(double pitch) {
        double clamped = Math.max(0, Math.min(1, pitch));
        int frequency = MIN_FREQUENCY_HZ + (int) ((MAX_FREQUENCY_HZ - MIN_FREQUENCY_HZ) * clamped);
        enqueue(new Request(frequency, TONE_DURATION_MS, 1.0));
    }

    void playNoise(int durationMs, double volume) {
        int capped = Math.max(1, Math.min(MAX_NOISE_MS, durationMs));
        double clamped = Math.max(0, Math.min(1, volume));
        enqueue(new Request(0, capped, clamped));
    }

    void startNoise(double volume) {
        hissVolume = Math.max(0, Math.min(1, volume));
        hissing = true;
    }

    void stopNoise() {
        hissing = false;
    }

    private void enqueue(Request request) {
        synchronized (pending) {
            if (closed || pending.size() >= MAX_PENDING) {
                return;
            }
            pending.add(request);
        }
    }

    void shutdown() {
        closed = true;
        hissing = false;
        SourceDataLine open = line;
        if (open != null) {
            open.stop();
            open.close();
        }
    }

    /**
     * Opens the line and then writes for the rest of the player's life: the next
     * queued sound, or silence when none is waiting. Runs on the audio thread.
     */
    private void playLoop() {
        SourceDataLine open = openLine();
        if (open == null) {
            return;
        }
        byte[] silence = new byte[buffer.length];
        boolean wasHissing = false;
        try {
            while (!closed) {
                if (hissing) {
                    synthesizeHiss(open, !wasHissing, false);
                    open.write(buffer, 0, buffer.length);
                    wasHissing = true;
                    continue;
                }
                if (wasHissing) {
                    synthesizeHiss(open, false, true);   // one decaying block, then silence
                    open.write(buffer, 0, buffer.length);
                    wasHissing = false;
                    continue;
                }
                Request request = poll();
                if (request == null) {
                    open.write(silence, 0, silence.length);
                    continue;
                }
                if (request.frequency() == 0) {
                    byte[] noise = synthesizeNoise(open, request.durationMs(), request.volume());
                    open.write(noise, 0, noise.length);
                } else {
                    synthesizeTone(open, request.frequency());
                    open.write(buffer, 0, buffer.length);
                }
            }
        } catch (IllegalStateException e) {
            // The line was closed under the loop: the player is shutting down
        }
    }

    /** @return the oldest queued request, or {@code null} when none is waiting */
    private Request poll() {
        synchronized (pending) {
            return pending.poll();
        }
    }

    /**
     * Opens the first supported output line, once and on the audio thread.
     *
     * @return the open line, or {@code null} when this system has no usable audio
     */
    private SourceDataLine openLine() {
        for (AudioFormat candidate : FORMATS) {
            try {
                DataLine.Info info = new DataLine.Info(SourceDataLine.class, candidate);
                if (!AudioSystem.isLineSupported(info)) {
                    continue;
                }
                int toneBytes = sampleCount(candidate) * candidate.getFrameSize();
                SourceDataLine opened = (SourceDataLine) AudioSystem.getLine(info);
                opened.open(candidate, toneBytes * 2);
                opened.start();
                buffer = new byte[toneBytes];
                line = opened;
                return opened;
            } catch (LineUnavailableException e) {
                // Try the next format if the current one is unavailable
            }
        }
        closed = true;
        System.err.println(
                "Audio not available: no supported audio output format was found for this system.");
        return null;
    }

    /** @return how many samples one tone of the given format takes */
    private static int sampleCount(AudioFormat format) {
        return Math.max(1, (int) Math.ceil(TONE_DURATION_MS * format.getSampleRate() / 1000.0));
    }

    /**
     * Rewrites the tone buffer with a sine wave and a fade-in/fade-out envelope,
     * so the tone does not click at its ends. Runs on the audio thread.
     *
     * @param line      the open line, which fixes the sample format
     * @param frequency tone frequency in Hz
     */
    private void synthesizeTone(SourceDataLine line, int frequency) {
        AudioFormat format = line.getFormat();
        int sampleCount = buffer.length / format.getFrameSize();
        int fadeLength = Math.min(sampleCount / 7, 20);
        boolean eightBit = format.getSampleSizeInBits() == 8;
        double samplesPerCycle = format.getSampleRate() / frequency;

        for (int i = 0; i < sampleCount; i++) {
            double angle = i / samplesPerCycle * 2.0 * Math.PI;

            double envelope;
            if (i < fadeLength) {
                envelope = (double) i / fadeLength;                 // fade in
            } else if (i > sampleCount - fadeLength) {
                envelope = (double) (sampleCount - i) / fadeLength;  // fade out
            } else {
                envelope = 1.0;
            }

            if (eightBit) {
                buffer[i] = (byte) (Math.sin(angle) * TONE_VOLUME * envelope);
            } else {
                short sample = (short) (Math.sin(angle) * TONE_VOLUME_16_BIT * envelope);
                buffer[i * 2] = (byte) (sample & 0xFF);
                buffer[i * 2 + 1] = (byte) ((sample >> 8) & 0xFF);
            }
        }
    }

    /**
     * Builds one burst of white noise: uniform random samples under a short fade-in
     * and a linear decay to silence, so the burst ends like a hit dying away instead
     * of cutting with a click. Runs on the audio thread.
     *
     * @param line       the open line, which fixes the sample format
     * @param durationMs length of the burst in milliseconds
     * @param volume     loudness, between 0 and 1
     */
    private byte[] synthesizeNoise(SourceDataLine line, int durationMs, double volume) {
        AudioFormat format = line.getFormat();
        int sampleCount = Math.max(1,
                (int) Math.ceil(durationMs * format.getSampleRate() / 1000.0));
        boolean eightBit = format.getSampleSizeInBits() == 8;
        int amplitude = (int) Math.round((eightBit ? TONE_VOLUME : TONE_VOLUME_16_BIT) * volume);
        int fadeLength = Math.max(1, Math.min(sampleCount / 10, 20));
        byte[] samples = new byte[sampleCount * format.getFrameSize()];

        for (int i = 0; i < sampleCount; i++) {
            double envelope;
            if (i < fadeLength) {
                envelope = (double) i / fadeLength;                          // fade in
            } else {
                envelope = (double) (sampleCount - i) / sampleCount;         // decay to silence
            }
            int sample = (int) Math.round((random.nextDouble() * 2 - 1) * amplitude * envelope);
            if (eightBit) {
                samples[i] = (byte) sample;
            } else {
                samples[i * 2] = (byte) (sample & 0xFF);
                samples[i * 2 + 1] = (byte) ((sample >> 8) & 0xFF);
            }
        }
        return samples;
    }

    /**
     * One block of the sustained hiss: white noise under a slow waver whose phase
     * is kept across blocks, so consecutive blocks join without a seam. The first
     * block fades in and the block after {@code stopNoise} decays out, so neither
     * end of the hiss clicks. Runs on the audio thread.
     *
     * @param line   the open line, which fixes the sample format
     * @param attack true for the first block of a hiss: short fade-in
     * @param decay  true for the last block of a hiss: decay to silence
     */
    private void synthesizeHiss(SourceDataLine line, boolean attack, boolean decay) {
        AudioFormat format = line.getFormat();
        int sampleCount = buffer.length / format.getFrameSize();
        boolean eightBit = format.getSampleSizeInBits() == 8;
        int amplitude = (int) Math.round((eightBit ? TONE_VOLUME : TONE_VOLUME_16_BIT) * hissVolume);
        int attackSamples = Math.max(1, (int) (HISS_ATTACK_MS * format.getSampleRate() / 1000));
        double phaseStep = 2 * Math.PI * HISS_WAVER_HZ / format.getSampleRate();

        for (int i = 0; i < sampleCount; i++) {
            double waver = 1 - HISS_WAVER_DEPTH / 2 + HISS_WAVER_DEPTH / 2 * Math.sin(hissPhase);
            hissPhase += phaseStep;
            if (hissPhase > 2 * Math.PI) {
                hissPhase -= 2 * Math.PI;
            }
            double envelope = waver;
            if (attack && i < attackSamples) {
                envelope *= (double) i / attackSamples;
            }
            if (decay) {
                envelope *= (double) (sampleCount - i) / sampleCount;
            }
            int sample = (int) Math.round((random.nextDouble() * 2 - 1) * amplitude * envelope);
            if (eightBit) {
                buffer[i] = (byte) sample;
            } else {
                buffer[i * 2] = (byte) (sample & 0xFF);
                buffer[i * 2 + 1] = (byte) ((sample >> 8) & 0xFF);
            }
        }
    }
}