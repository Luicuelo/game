package engine;

import java.util.ArrayList;
import java.util.List;

/**
 * The keys held down right now. The shell translates its toolkit's keys into {@link Key}, so
 * the rules never see the toolkit.
 */
public final class Keyboard {
    /** The keys the game knows. */
    public enum Key { W, A, S, D, UP, DOWN, LEFT, RIGHT, SPACE, CONTROL }

    /** The keys held down, in the order they were pressed. */
    private final List<Key> held = new ArrayList<>();
    /** The key pressed last: the one the rules obey until another is pressed. */
    private Key last;

    /**
     * A key has just been pressed. The shell repeats the event while the key is held down; only
     * the first one counts, so that holding a key never overwrites the one pressed after it.
     */
    public void press(Key key) {
        if (!held.contains(key)) {
            held.add(key);
            last = key;
        }
    }

    /** A key has just been released. */
    public void release(Key key) {
        held.remove(key);
    }

    /** Whether the key is held down right now. */
    public boolean isDown(Key key) {
        return held.contains(key);
    }

    /** The key pressed last, even if it has been released, or {@code null} before the first press: for what goes on by itself. */
    public Key lastPressed() {
        return last;
    }

    /**
     * Of the keys held down, the one pressed last, or {@code null} if there is none: for what stops when the
     * key is released. If two are held and the last one is released, the other counts again.
     */
    public Key lastHeld() {
        return held.isEmpty() ? null : held.get(held.size() - 1);
    }

    /** Forgets every key: the world starts over with none held. */
    public void clear() {
        held.clear();
        last = null;
    }
}
