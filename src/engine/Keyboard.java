package engine;

import java.util.EnumSet;
import java.util.Set;

/**
 * The keys held down right now. The shell translates its toolkit's keys into {@link Key}, so
 * the rules never see the toolkit.
 */
public final class Keyboard {
    /** The keys the game knows. */
    public enum Key { W, A, S, D, UP, DOWN, LEFT, RIGHT, SPACE, CONTROL }

    private final Set<Key> pressed = EnumSet.noneOf(Key.class);
    /** The key pressed last: the one the rules obey until another is pressed. */
    private Key last;

    /**
     * A key has just been pressed. The shell repeats the event while the key is held down; only
     * the first one counts, so that holding a key never overwrites the one pressed after it.
     */
    public void press(Key key) {
        if (pressed.add(key)) {
            last = key;
        }
    }

    /** A key has just been released. */
    public void release(Key key) {
        pressed.remove(key);
    }

    /** Whether the key is held down right now. */
    public boolean isDown(Key key) {
        return pressed.contains(key);
    }

    /** The key pressed last, or {@code null} before the first press. */
    public Key lastPressed() {
        return last;
    }

    /** Forgets every key: the world starts over with none held. */
    public void clear() {
        pressed.clear();
        last = null;
    }
}
