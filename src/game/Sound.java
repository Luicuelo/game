package game;

/**
 * The sound of the game, as an interface so that the rules do not depend on
 * any audio toolkit. How each sound is made, and whether anything is played at
 * all, is the business of the implementation ({@link GameSound}, chosen by the
 * shell that starts the game).
 */
interface Sound {

    /** Plays the named clip at full volume. */
    void play(String name);

    /** Plays the named clip at the given volume, between 0 and 1. */
    void play(String name, double volume);

    /**
     * Plays one note, which ends by itself: shots, explosions, beeps.
     *
     * @param instrument how it sounds
     * @param hz         frequency of the note, up to 3848; with noise, how sharp it is
     * @param durationMs time until the note starts to die away
     */
    void play(Instrument instrument, double hz, int durationMs);

    /** Plays one note that slides from one frequency to another and ends by itself: a laser. */
    void slide(Instrument instrument, double fromHz, double toHz, int durationMs);

    /**
     * Starts a note that lasts until {@link #stop}: thrusters, wind, alarms. Calling it again
     * while the note sounds changes nothing, so it can be repeated on every tick.
     */
    void start(Instrument instrument, double hz);

    /** Ends the note that {@link #start} began with the instrument; nothing if there is none. */
    void stop(Instrument instrument);

    /** Ends all the notes begun with {@link #start}. */
    void stopAll();

    /** Releases audio resources. */
    void shutdown();

    /** Implementation that does nothing: runs the game without audio. */
    Sound SILENT = new Sound() {
        @Override
        public void play(String name) {
        }

        @Override
        public void play(String name, double volume) {
        }

        @Override
        public void play(Instrument instrument, double hz, int durationMs) {
        }

        @Override
        public void slide(Instrument instrument, double fromHz, double toHz, int durationMs) {
        }

        @Override
        public void start(Instrument instrument, double hz) {
        }

        @Override
        public void stop(Instrument instrument) {
        }

        @Override
        public void stopAll() {
        }

        @Override
        public void shutdown() {
        }
    };

    /**
     * How a sound is, whatever note it plays: the shape of its wave and how its volume changes from the
     * moment it starts until it dies away. It is described with the numbers of the SID, the sound chip
     * of the Commodore 64, all of them from 0 to 15:
     *
     * <pre>
     *   volume
     *     |    /\
     *     |   /  \________
     *     |  /            \
     *     | /              \
     *     +--------------------- time
     *      A   D    S      R
     * </pre>
     *
     * @param wave    shape of the wave
     * @param attack  time to reach the full volume: 0 is 2 ms, 8 is 100 ms, 15 is 8 s
     * @param decay   time to come down to the sustained volume: 0 is 6 ms, 8 is 300 ms, 15 is 24 s
     * @param sustain volume kept while the note lasts: 0 is silence, 15 the full volume
     * @param release time to die away when the note ends, in the same steps as the decay
     */
    record Instrument(Wave wave, int attack, int decay, int sustain, int release) {

        /** The four waves of the SID, from the softest to the harshest. */
        enum Wave {
            TRIANGLE, SAWTOOTH, PULSE, NOISE
        }

        /** Thruster: a steady hiss, for {@link Sound#start}. */
        static final Instrument ENGINE = new Instrument(Wave.NOISE, 2, 0, 7, 6);
        /** Steps of a march: a short, deep blow. */
        static final Instrument MARCH = new Instrument(Wave.PULSE, 0, 0, 8, 4);
        /** Explosion: a blow that dies away slowly. */
        static final Instrument EXPLOSION = new Instrument(Wave.NOISE, 0, 9, 0, 9);
        /** Bubble that bursts backwards: it swells and is cut off at its loudest. */
        static final Instrument BLOP = new Instrument(Wave.TRIANGLE, 5, 0, 15, 0);
        /** Laser: hard, it starts loud and dies away. It is played with {@link Sound#slide}. */
        static final Instrument LASER = new Instrument(Wave.PULSE, 0, 8, 2, 0);
        /** Clonk: a dry knock on something hard. It is played with {@link Sound#slide}. */
        static final Instrument CLONK = new Instrument(Wave.PULSE, 0, 5, 0, 5);
        /** Little bell: it starts at once and rings while it dies away. */
        static final Instrument BELL = new Instrument(Wave.TRIANGLE, 0, 8, 0, 8);
        /** Trombone: it swells a little and mourns, for the sad moments. */
        static final Instrument TROMBONE = new Instrument(Wave.SAWTOOTH, 5, 0, 10, 7);
        /** Beep: a clean note, for scores and menus. */
        static final Instrument BEEP = new Instrument(Wave.TRIANGLE, 0, 0, 15, 3);

        public Instrument {
            requireStep(attack);
            requireStep(decay);
            requireStep(sustain);
            requireStep(release);
        }

        private static void requireStep(int value) {
            if (value < 0 || value > 15) {
                throw new IllegalArgumentException("The SID counts from 0 to 15, not " + value);
            }
        }
    }

    /**
     * The twelve notes of an octave, so that music is written with names instead of frequencies:
     * {@code Note.A.hz(4)} is the A of the tuning fork, 440 Hz.
     */
    enum Note {
        C, C_SHARP, D, D_SHARP, E, F, F_SHARP, G, G_SHARP, A, A_SHARP, B;

        /**
         * Frequency of the note in an octave. Going up one octave doubles it, and the twelve notes
         * share that doubling out equally: each one is the previous times the twelfth root of two.
         *
         * @param octave octave of the piano: 4 is the middle one, lower numbers are deeper
         */
        double hz(int octave) {
            int notesFromA4 = (octave - 4) * 12 + ordinal() - A.ordinal();
            return 440 * Math.pow(2, notesFromA4 / 12.0);
        }
    }

    /**
     * A few notes played by one instrument, one at each call, over and over. Whoever has the tune
     * decides when the next note comes, and so the rhythm.
     */
    final class Tune {
        private final Instrument instrument;
        private final int noteMs;
        private final double[] notes;
        /** The note that comes now. */
        private int next;

        /**
         * @param instrument how it sounds
         * @param noteMs     time until each note starts to die away
         * @param notes      frequencies of the notes, in order; see {@link Note#hz}
         */
        Tune(Instrument instrument, int noteMs, double... notes) {
            this.instrument = instrument;
            this.noteMs = noteMs;
            this.notes = notes;
        }

        void playNext(Sound sound) {
            sound.play(instrument, notes[next], noteMs);
            next = (next + 1) % notes.length;
        }

        /** Goes back to the first note. */
        void rewind() {
            next = 0;
        }
    }
}
