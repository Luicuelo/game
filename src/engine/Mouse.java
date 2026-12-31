package engine;

/** Where the mouse is right now, in cells, and whether a button is held down. */
public final class Mouse {
    private int column;
    private int row;
    /** Whether it has moved over the world yet: until then nobody knows where it is. */
    private boolean known;
    private boolean down;

    /** The mouse has just moved to a cell. */
    public void moveTo(int column, int row) {
        this.column = column;
        this.row = row;
        known = true;
    }

    /** A button has just been pressed. */
    public void press() {
        down = true;
    }

    /** A button has just been released. */
    public void release() {
        down = false;
    }

    public int column() {
        return column;
    }

    public int row() {
        return row;
    }

    public boolean isKnown() {
        return known;
    }

    /** Whether a button is held down right now. */
    public boolean isDown() {
        return down;
    }

    /** Forgets where it was and its buttons: the world starts over. */
    public void clear() {
        known = false;
        down = false;
    }
}
