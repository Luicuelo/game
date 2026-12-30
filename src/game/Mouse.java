package game;

/** Where the mouse is right now, in cells, and whether a button is held down. */
final class Mouse {
    private int column;
    private int row;
    /** Whether it has moved over the world yet: until then nobody knows where it is. */
    private boolean known;
    private boolean down;

    /** The mouse has just moved to a cell. */
    void moveTo(int column, int row) {
        this.column = column;
        this.row = row;
        known = true;
    }

    /** A button has just been pressed. */
    void press() {
        down = true;
    }

    /** A button has just been released. */
    void release() {
        down = false;
    }

    int column() {
        return column;
    }

    int row() {
        return row;
    }

    boolean isKnown() {
        return known;
    }

    /** Whether a button is held down right now. */
    boolean isDown() {
        return down;
    }

    /** Forgets where it was and its buttons: the world starts over. */
    void clear() {
        known = false;
        down = false;
    }
}
