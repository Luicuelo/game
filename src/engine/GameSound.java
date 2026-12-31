package engine;

import java.util.HashMap;
import java.util.Map;

import javafx.scene.media.AudioClip;

/**
 * The sound of the game: clips from files through JavaFX, and instruments played
 * by the {@link Synthesizer}. The rules only see the {@link Sound} interface.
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
    public void play(Instrument instrument, double hz, int durationMs) {
        synth.play(instrument, hz, durationMs);
    }

    @Override
    public void slide(Instrument instrument, double fromHz, double toHz, int durationMs) {
        synth.slide(instrument, fromHz, toHz, durationMs);
    }

    @Override
    public void start(Instrument instrument, double hz) {
        synth.start(instrument, hz);
    }

    @Override
    public void stop(Instrument instrument) {
        synth.stop(instrument);
    }

    @Override
    public void stopAll() {
        synth.stopAll();
    }

    @Override
    public void shutdown() {
        synth.shutdown();
    }

    /**
     * The bridge between the game and the JavaFX audio toolkit: clips loaded once
     * from {@code /engine/sounds/} and cached by file name. A clip that cannot be
     * loaded is simply silent, so a machine without audio, or a missing file, never
     * stops the game.
     */
    private static final class JavaFxSound {

        /** Clips already asked for, by file name; a null entry marks one that failed to load. */
        private final Map<String, AudioClip> clips = new HashMap<>();

        void play(String name) {
            play(name, 1.0);
        }

        void play(String name, double volume) {
            if (!clips.containsKey(name)) {
                clips.put(name, load(name));
            }
            AudioClip clip = clips.get(name);
            if (clip == null) {
                return;
            }
            try {
                clip.play(volume);
            } catch (Throwable t) {
                // JavaFX audio may not be available in all environments
            }
        }

        private static AudioClip load(String name) {
            try {
                var url = JavaFxSound.class.getResource("/engine/sounds/" + name);
                return url == null ? null : new AudioClip(url.toString());
            } catch (Throwable t) {
                System.out.println("Sound not available: " + name + " - " + t);
                return null;
            }
        }
    }
}
