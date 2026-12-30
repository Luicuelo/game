package game;

import java.util.EnumSet;
import java.util.Set;

/**
 * The keys held down right now. The shell translates its toolkit's keys into {@link Key}, so
 * the rules never see the toolkit.
 */
final class Keyboard {
    /** The keys the game knows. */
    enum Key { W, A, D, UP, LEFT, RIGHT, SPACE }

    private final Set<Key> pressed = EnumSet.noneOf(Key.class);

    /** A key has just been pressed. */
    void press(Key key) {
        pressed.add(key);
    }

    /** A key has just been released. */
    void release(Key key) {
        pressed.remove(key);
    }

    /** Whether the key is held down right now. */
    boolean isDown(Key key) {
        return pressed.contains(key);
    }

    /** Forgets every key: the world starts over with none held. */
    void clear() {
        pressed.clear();
    }
}
