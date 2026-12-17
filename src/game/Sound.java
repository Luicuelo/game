package game;

/**
 * The sound of the game, as an interface so that the rules do not depend on
 * any audio toolkit. Which clip is played, at what volume, and whether anything
 * is played at all, is the business of the implementation ({@link GameSound},
 * chosen by the shell that starts the game).
 */
interface Sound {

    /** Plays the named clip at full volume. */
    void play(String name);

    /** Plays the named clip at the given volume, between 0 and 1. */
    void play(String name, double volume);

    /**
     * Plays a short synthesized tone.
     *
     * @param pitch normalized pitch in {@code [0, 1]}: {@code 0} is the lowest
     *              tone, {@code 1} the highest
     */
    void playTone(double pitch);

    /**
     * Plays a burst of white noise, decaying to silence: explosions, hits, wind.
     *
     * @param durationMs length of the burst in milliseconds, capped at one second
     * @param volume     loudness, between 0 and 1
     */
    void playNoise(int durationMs, double volume);

    /**
     * Starts a sustained white-noise hiss, like TV static, that lasts until
     * {@link #stopNoise()}: thrusters, wind, fire. While it sounds, queued tones
     * wait their turn on the synthesizer.
     *
     * @param volume loudness, between 0 and 1
     */
    void startNoise(double volume);

    /** Ends the sustained hiss with a short decay; a no-op when none is sounding. */
    void stopNoise();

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
        public void playTone(double pitch) {
        }

        @Override
        public void playNoise(int durationMs, double volume) {
        }

        @Override
        public void startNoise(double volume) {
        }

        @Override
        public void stopNoise() {
        }

        @Override
        public void shutdown() {
        }
    };
}