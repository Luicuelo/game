package game;

/**
 * The sound of the game: clips from files through JavaFX, tones and noise by
 * synthesis through the Java Sound API. Each toolkit keeps its own bridge; the
 * rules only see the {@link Sound} interface.
 */
final class GameSound implements Sound {
    private final JavaFxSound clips = new JavaFxSound();
    private final Synthesizer synth = new Synthesizer();

    @Override
    public void play(String name) {
        clips.play(name);
    }

    @Override
    public void play(String name, double volume) {
        clips.play(name, volume);
    }

    @Override
    public void playTone(double pitch) {
        synth.playTone(pitch);
    }

    @Override
    public void playNoise(int durationMs, double volume) {
        synth.playNoise(durationMs, volume);
    }

    @Override
    public void startNoise(double volume) {
        synth.startNoise(volume);
    }

    @Override
    public void stopNoise() {
        synth.stopNoise();
    }

    @Override
    public void shutdown() {
        synth.shutdown();
    }
}