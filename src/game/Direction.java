package game;

/** The eight directions of the grid, clockwise from north. */
enum Direction {
    N(0, -1), NE(1, -1), E(1, 0), SE(1, 1), S(0, 1), SW(-1, 1), W(-1, 0), NW(-1, -1);

    /** The eight directions once, so that a turn never copies the array. */
    private static final Direction[] ALL = values();

    /** Cells one step along this direction moves, the horizontal one first. */
    private final int dx;
    private final int dy;

    Direction(int dx, int dy) {
        this.dx = dx;
        this.dy = dy;
    }

    /** The direction that points the other way. */
    Direction opposite() {
        return ALL[(ordinal() + ALL.length / 2) % ALL.length];
    }

    /** The direction one turn clockwise from this one. */
    Direction rotate() {
        return ALL[(ordinal() + 1) % ALL.length];
    }

    /** The direction one turn anticlockwise from this one. */
    Direction antiRotate() {
        return ALL[(ordinal() + ALL.length - 1) % ALL.length];
    }

    /** Cells one step along this direction moves, the horizontal one. */
    int dx() {
        return dx;
    }

    /** Cells one step along this direction moves, the vertical one. */
    int dy() {
        return dy;
    }
}