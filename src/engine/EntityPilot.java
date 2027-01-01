package engine;

import engine.Ground.Square;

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

    /** Cells of the side of the squares it goes by. With one, every cell is a square: the entity moves freely. */
    private int squareSide = 1;
    /** Cells it has advanced since it left the centre of a square: 0 in the centre. */
    private int cellsFromCentre;
    /** The way to take in the next centre, and in the ones after it until told otherwise, or {@code null} to wait there. */
    private Direction nextWay;
    /** The square it has left last, or the one where it began. */
    private Square lastSquare;
    /** The way it set out from it, even if it has turned since, waiting at a wall. */
    private Direction lastWay;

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

    /**
     * From now on the entity goes from square to square, as a piece of chess, but without jumping: it is seen all
     * along the way. Once it leaves the centre of a square nothing stops it until the next one, and only there
     * does it take another way, the one given by {@link #go} or {@link #goTo}. The place where it is now is a
     * centre, and so the others are too: no one has to know where the squares are.
     *
     * @param side cells from one centre to the next
     */
    public void moveBySquares(int side) {
        squareSide = side;
        cellsFromCentre = 0;
        nextWay = null;
        lastSquare = squareHere();
        lastWay = entity.direction();
    }

    /**
     * The way to take in the next centre: north, east, south or west. Until it gets there it can be changed, and
     * the last one counts. From then on it goes straight, square after square, until it is told another one or
     * to {@link #stop}.
     */
    public void go(Direction way) {
        nextWay = way;
    }

    /** It stops in the next centre, never halfway, and waits there until it is told a way. */
    public void stop() {
        nextWay = null;
    }

    /** In the next centre, to go to a square next to it, or to wait if it is already there. */
    public void goTo(Square square) {
        if (square.equals(squareHere())) {
            stop();
        } else {
            go(Direction.closestTo(degreesTowards(square.column(), square.row())));
        }
    }

    /** The square it has left last: the one where whoever follows it has to go. Until it moves, the one where it is. */
    public Square lastSquare() {
        return lastSquare;
    }

    /** The way it set out last: whoever follows it comes from behind. Until it moves, the way it faces. */
    public Direction lastWay() {
        return lastWay;
    }

    /** Cells of a step: what the entity looks ahead before it sets out. */
    int squareSide() {
        return squareSide;
    }

    /**
     * Moves the entity all the cells of one move, one by one, so that it never jumps over a thin wall nor over a
     * centre. Between two centres there is nothing to decide: straight on. In a centre it may turn, and what it
     * has left goes the new way; or wait there, and the move ends. Moving freely, every cell is a centre.
     */
    void move() {
        for (int cell = 0; cell < entity.cellsPerMove; cell++) {
            boolean isInCentre = cellsFromCentre == 0;
            if (isInCentre && !startSquare()) {
                return;
            }
            entity.advanceOneCell();
            cellsFromCentre = (cellsFromCentre + 1) % squareSide;
            if (cellsFromCentre == squareSide / 2) {
                entity.halfSquareMove();
            }
        }
    }

    /**
     * In a centre, turns the entity to the way it has to take and sets out for the next one, if nothing ahead stops it.
     *
     * @return whether it sets out
     */
    private boolean startSquare() {
        if (!takeNextWay() || !entity.lookAhead()) {
            return false;
        }
        lastSquare = squareHere();
        lastWay = entity.direction();
        entity.startSquareMove();
        return true;
    }

    /** Turns the entity to the way it was told. Moving freely it has none to wait for: its heading says where. */
    private boolean takeNextWay() {
        if (squareSide == 1) {
            return true;
        }
        if (nextWay == null) {
            return false;
        }
        entity.face(nextWay);
        return true;
    }

    private Square squareHere() {
        return new Square((int) entity.column(), (int) entity.row());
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
