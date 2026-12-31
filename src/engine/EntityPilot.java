package engine;

/**
 * Takes an entity to what it wants. The entity only knows how it is now; the pilot knows the heading
 * and the speed it wants, and brings the real ones closer to them, a little each time.
 *
 * <p>There are two ways of going to a cell:
 * <ul>
 * <li>Only in some directions, as the ship does in the sixteen: of them, it takes the closest to the
 * angle of the cell, and the entity moves along it.
 * <li>At any angle, as the bullets do: the entity moves along the very angle of the cell. Only its
 * picture faces the closest of the sixteen directions.
 * </ul>
 */
public final class EntityPilot {
    private final Entity entity;
    /** Ticks between one turn and the next. */
    private final int ticksPerTurn;
    /** Degrees it turns at most in one turn. */
    private final double degreesPerTurn;
    /** Degrees between the directions it can take: 45, the eight main ones, unless told otherwise. */
    private double degreesApart = 45;

    /** The heading the entity wants to have. */
    private double targetHeading;
    /** The speed it wants to have, as the ticks between its moves. */
    private int targetTicksPerMove;

    /** At first the entity wants to go on as it is. */
    EntityPilot(Entity entity, int ticksPerTurn, double degreesPerTurn) {
        this.entity = entity;
        this.ticksPerTurn = ticksPerTurn;
        this.degreesPerTurn = degreesPerTurn;
        targetHeading = entity.heading;
        targetTicksPerMove = entity.ticksPerMove;
    }

    /** Lets the entity take the sixteen directions, not only the eight main ones. */
    public void allowSixteenDirections() {
        degreesApart = Direction.DEGREES_APART;
    }

    /** Lets the entity move at any angle. */
    public void allowAnyAngle() {
        degreesApart = 0;
    }

    /** The speed to reach: the fewer ticks between moves, the faster. */
    public void setTargetTicksPerMove(int ticks) {
        targetTicksPerMove = ticks;
    }

    /** The entity wants the heading it has now: it goes straight on. */
    public void keepHeading() {
        targetHeading = entity.heading;
    }

    /** Go towards a cell. */
    public void aimAt(int x, int y) {
        double degrees = degreesTowards(x, y);
        targetHeading = degreesApart == 0 ? degrees : Math.round(degrees / degreesApart) * degreesApart;
    }

    /** Turn to the next direction clockwise, once it has finished the turn it was making. */
    public void turnRight() {
        turnBy(nextTurn());
    }

    /** Turn to the next direction anticlockwise, once it has finished the turn it was making. */
    public void turnLeft() {
        turnBy(-nextTurn());
    }

    private void turnBy(double degrees) {
        if (entity.heading == targetHeading) {
            targetHeading += degrees;
        }
    }

    /** Degrees to the next direction it can take; at any angle, what it turns at once. */
    private double nextTurn() {
        return degreesApart == 0 ? degreesPerTurn : degreesApart;
    }

    /** Gives the entity at once the heading it wants, without waiting for its turns. */
    public void turnAtOnce() {
        entity.heading = targetHeading;
    }

    /** When it is time, turns the entity towards the heading it wants, the short way round. */
    public void turn(long iterations) {
        if (iterations % ticksPerTurn == 0) {
            double degrees = shortTurn(entity.heading, targetHeading);
            entity.heading += Math.max(-degreesPerTurn, Math.min(degreesPerTurn, degrees));
        }
    }

    /** At each move, brings the speed of the entity one tick closer to the one it wants. */
    public void changeSpeed() {
        entity.ticksPerMove += Integer.signum(targetTicksPerMove - entity.ticksPerMove);
    }

    /** Angle of the line from the entity to a cell, in degrees clockwise from north. */
    private double degreesTowards(int x, int y) {
        return Math.toDegrees(Math.atan2(x - entity.column(), entity.row() - y));
    }

    /** Degrees from one heading to another the short way round: from -180 to 180. */
    private static double shortTurn(double from, double to) {
        double degrees = (to - from) % 360;
        if (degrees > 180) {
            return degrees - 360;
        }
        return degrees <= -180 ? degrees + 360 : degrees;
    }
}
