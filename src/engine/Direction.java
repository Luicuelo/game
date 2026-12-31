package engine;

/**
 * The sixteen directions, clockwise from north: the four of the compass, the four diagonals, and the
 * eight in between. One in two is one of the eight main ones.
 */
public enum Direction {
    N, NNE, NE, ENE, E, ESE, SE, SSE, S, SSW, SW, WSW, W, WNW, NW, NNW;

    /** All of them once, so that a turn never copies the array. */
    private static final Direction[] ALL = values();

    /** Degrees from one direction to the next: 22.5. */
    public static final double DEGREES_APART = 360.0 / ALL.length;

    /** Its angle, clockwise from north. */
    public double degrees() {
        return ordinal() * DEGREES_APART;
    }

    /** Of the sixteen directions, the closest to an angle, in degrees clockwise from north. */
    public static Direction closestTo(double degrees) {
        return ALL[Math.floorMod((int) Math.round(degrees / DEGREES_APART), ALL.length)];
    }

    /** The direction that points the other way. */
    public Direction opposite() {
        return ALL[(ordinal() + ALL.length / 2) % ALL.length];
    }

    /** The direction one turn clockwise from this one. */
    public Direction rotate() {
        return ALL[(ordinal() + 1) % ALL.length];
    }

    /** The direction one turn anticlockwise from this one. */
    public Direction antiRotate() {
        return ALL[(ordinal() + ALL.length - 1) % ALL.length];
    }

    /** What it advances to the right for each cell of distance: 1 to the east, 0 to the north. */
    public double dx() {
        return Math.sin(Math.toRadians(degrees()));
    }

    /** What it advances down for each cell of distance: 1 to the south, 0 to the east. */
    public double dy() {
        return -Math.cos(Math.toRadians(degrees()));
    }
}
