package engine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * An entity of the world: some pieces, each one a sprite at a position relative to the entity's
 * anchor, and one heading shared by all of them. The sprites are fixed pictures that several
 * entities can share; everything that changes is kept here: the anchor, the heading and the speed,
 * and in each {@link Piece}, whether it is seen. The heading and the speed it wants to reach are in
 * its {@link EntityPilot}.
 *
 * <p>Each thing of a game extends this class, adds its pieces with
 * {@link #addPiece} and names them with an enum of its own. The methods about one piece take its
 * name. Its states are another enum of its own, added with {@link #addStates}.
 *
 * <p>One tick ({@link #step}) is shared with the pilot: the entity first checks the time of its
 * state, then asks the pilot to turn it, to move it and to bring its speed closer to the one it
 * wants. While moving, the pilot calls back {@link #advanceOneCell}, {@link #lookAhead},
 * {@link #onSquareMoveStarted} and {@link #onSquareMoveHalfway}. At the end the entity checks its rules of
 * {@link #onCollision} and {@link #onNear}. The file is ordered by what the methods do: state,
 * pieces, position and movement, rules, geometry, and painting, which goes with {@link Piece}.
 */
public class Entity {
    /** The name of a piece: each entity has an enum with its own. It is empty: it only keeps pieces and states apart. */
    public interface PieceName {
    }

    /** The name of a state: each entity has an enum with its own. */
    public interface StateName {
    }

    // Identity: the world where it lives, and what it is made of.

    /** The world where the entity lives: it moves over it, collides in it and is painted on it. */
    public final CellGrid cells;
    /** What the entity is made of, the main piece first. */
    private final List<Piece> pieces = new ArrayList<>();

    // Position: where its anchor is, and what the last move found.

    /** Anchor of the entity in the grid. It can lie between two cells: it is painted in the nearest. */
    private double column;
    private double row;
    /** Whether the last move took the entity to an edge of the world, any of the four. */
    private boolean crossedEdge;
    /** Whether what it has ahead has ended its move: see {@link #stay}. */
    private boolean stays;

    // Movement: the heading and the speed it has now. The ones it wants are in its pilot.

    /**
     * Where the entity goes, in degrees clockwise from north. It is painted facing the closest of
     * the sixteen directions; see {@link #direction}.
     */
    double heading;
    /** Ticks between one move and the next at the normal speed. */
    private final int baseTicksPerMove;
    /** The same at the current speed: the fewer, the faster, down to 1. */
    int ticksPerMove;
    /** Cells the anchor advances in one move. */
    int cellsPerMove;
    /** Takes the heading and the speed, little by little, to the ones the entity wants. */
    public final EntityPilot pilot;

    // State: the ones it has, the one it is in, since which iteration, and how long each one lasts.

    /** The states it can be in, the initial one first. */
    private List<StateName> states = List.of();
    /** The state it is in now, and the iteration it went into it. */
    private StateName state;
    private long stateStart;
    /** The iteration of the last step: the time the states are measured by. */
    private long now;
    /** The states that end by themselves: see {@link #setDuration}. The others last until told otherwise. */
    private final Map<StateName, Timing> timings = new HashMap<>();

    // Hit zone: with one, the entity collides by a square around its anchor instead of by the cells it paints.

    /** Half the side of its hit zone, in cells, or -1 without one: then it collides by the cells it paints. */
    private int hitRadius = -1;

    // Rules: what to do when it has something ahead or touches others. Each one is checked in the
    // order it was added, and is defined next to the method that adds it: onMaterial, onAhead,
    // onCollision and onNear.

    /** What to do when it has a material ahead: one rule for each {@link #onMaterial}. */
    private final List<MaterialRule> materialRules = new ArrayList<>();
    /** What to do when it has others ahead: one rule for each {@link #onAhead}. */
    private final List<AheadRule<?>> aheadRules = new ArrayList<>();
    /** What to do when it touches others or has them near: one rule for each {@link #onCollision} or {@link #onNear}. */
    private final List<CollisionRule<?>> collisionRules = new ArrayList<>();

    /**
     * @param cells          the world where it lives
     * @param ticksPerMove   ticks between one move and the next at the normal speed
     * @param cellsPerMove   cells it advances in one move
     * @param ticksPerTurn   ticks between one turn and the next: the higher, the heavier it feels
     * @param degreesPerTurn degrees it turns at most in one turn: the fewer, the wider its curves
     */
    public Entity(CellGrid cells, int ticksPerMove, int cellsPerMove, int ticksPerTurn, double degreesPerTurn) {
        this.cells = cells;
        baseTicksPerMove = ticksPerMove;
        this.ticksPerMove = ticksPerMove;
        this.cellsPerMove = cellsPerMove;
        pilot = new EntityPilot(this, ticksPerTurn, degreesPerTurn);
    }

    /** An entity that turns from one of the sixteen directions to the next. */
    public Entity(CellGrid cells, int ticksPerMove, int cellsPerMove, int ticksPerTurn) {
        this(cells, ticksPerMove, cellsPerMove, ticksPerTurn, Direction.DEGREES_APART);
    }

    /** The same, and it can turn on every tick. */
    public Entity(CellGrid cells, int ticksPerMove, int cellsPerMove) {
        this(cells, ticksPerMove, cellsPerMove, 1);
    }

    // State: adding them, how long each one lasts, changing it, and since when it is in it.

    /** Ticks that a state lasts, and the one the entity goes into when they are over. */
    private record Timing(int ticks, StateName next) {
    }

    /**
     * Adds the states of the entity, all at once: {@code addStates(State.values())}. It goes into the first
     * one, the initial one, so this comes after the pieces and whatever else {@link #onStateEntered} needs. All of them
     * last until {@link #setState} changes them, unless {@link #setDuration} says otherwise.
     */
    public void addStates(StateName... names) {
        states = List.of(names);
        setState(names[0]);
    }

    /**
     * From now on, a state of the entity ends by itself.
     *
     * @param name  value of the enum of the entity that names the state
     * @param ticks ticks it lasts
     * @param next  state the entity goes into when they are over
     */
    public void setDuration(StateName name, int ticks, StateName next) {
        checkState(name);
        checkState(next);
        timings.put(name, new Timing(ticks, next));
    }

    private void checkState(StateName name) {
        if (!states.contains(name)) {
            throw new IllegalArgumentException("The entity has no state " + name + ": see addStates");
        }
    }

    /**
     * Changes the state of the entity: it leaves the one it is in, enters the new one, and the
     * time of the new one starts at the iteration of the last step.
     */
    public void setState(StateName next) {
        checkState(next);
        if (state == next) {
            return;
        }
        if (state != null) {
            onStateExited(state);
        }
        state = next;
        stateStart = now;
        onStateEntered(next);
    }

    /** What the entity does on entering a state: the parts it shows, its speed, its sounds. */
    protected void onStateEntered(StateName state) {
    }

    /** What the entity does on leaving a state. */
    protected void onStateExited(StateName state) {
    }

    /** The state the entity is in now. */
    public StateName state() {
        return state;
    }

    /** Ticks since the entity went into its state. */
    public long stateTicks() {
        return now - stateStart;
    }

    // Pieces: adding them, naming them, showing them.

    /**
     * Adds a piece to the entity. The first one is the main one, which gives it its size.
     *
     * @param name       value of the enum of the entity that names the piece
     * @param sprite     its picture
     * @param x          cells from the anchor to its centre, to the right, with the entity facing north
     * @param y          the same, down
     * @param frameTicks ticks that each frame of its animation is seen
     */
    public void addPiece(PieceName name, Sprite sprite, int x, int y, int frameTicks) {
        pieces.add(new Piece(name, sprite, x, y, frameTicks, true));
    }

    /**
     * Adds a piece that keeps its place on the screen whichever way the entity faces: the legs of
     * something seen from the side are always under it. Its picture still faces like the entity.
     *
     * @param x cells from the anchor to its centre, to the right of the screen
     * @param y the same, down
     */
    public void addFixedPiece(PieceName name, Sprite sprite, int x, int y, int frameTicks) {
        pieces.add(new Piece(name, sprite, x, y, frameTicks, false));
    }

    /** Adds a piece that is a still picture, with only one frame. */
    public void addPiece(PieceName name, Sprite sprite, int x, int y) {
        addPiece(name, sprite, x, y, 1);
    }

    private Piece piece(PieceName name) {
        for (Piece piece : pieces) {
            if (piece.name == name) {
                return piece;
            }
        }
        throw new IllegalArgumentException("The entity has no piece " + name);
    }

    /**
     * Shows these pieces of the entity and hides all the others. The animation of a piece starts when
     * it appears: one that was already seen goes on with its own.
     */
    public void showOnly(PieceName... names) {
        List<Piece> chosen = Arrays.stream(names).map(this::piece).toList();
        for (Piece piece : pieces) {
            piece.show(chosen.contains(piece));
        }
    }

    /** The frame that a piece shows now, counted from 0. */
    public int frame(PieceName name) {
        return piece(name).frame();
    }

    /** Ticks that the whole animation of a piece lasts, all its frames once: for a state that lasts as long, see {@link #setDuration}. */
    public int animationTicks(PieceName name) {
        return piece(name).animationTicks();
    }

    /** Makes one piece of the entity collide or not. All of them do unless told otherwise. */
    public void setSolid(PieceName name, boolean solid) {
        piece(name).solid = solid;
    }

    // Position: placing it, moving it, and where it is.

    /** Moves the anchor of the entity to the given cell. */
    public void place(int column, int row) {
        this.column = column;
        this.row = row;
    }

    /** Column of the anchor. */
    public double column() {
        return column;
    }

    /** Row of the anchor. */
    public double row() {
        return row;
    }

    /** Changes the cells it advances in one move. With zero it stands still, but its frames go on. */
    public void setCellsPerMove(int distance) {
        cellsPerMove = distance;
    }

    // Movement: one tick, and each step of the move.

    /**
     * One tick of the entity: it turns, moves and changes speed, each thing when it is time for
     * it. Before each cell it moves, it looks at the materials and the entities ahead. At the end it looks for collisions, even if it has not moved: the others may
     * have come to it.
     *
     * <p>At the start it checks the time of its state: if the state lasts and its ticks are over,
     * it goes into the next one. The {@link EntityPilot} turns it, moves it and changes its speed.
     * When the entity slows down its lead loses one cell, and the one that the anchor advances
     * makes up for it: the picture never goes backwards.
     *
     * @param iterations ticks taken so far
     * @return whether it was time to move, even if something ahead has stopped it
     */
    public boolean step(long iterations) {
        now = iterations;
        Timing timing = timings.get(state);
        if (timing != null && stateTicks() >= timing.ticks) {
            setState(timing.next);
        }
        pilot.turn(iterations);
        boolean moves = iterations % ticksPerMove == 0;
        if (moves) {
            prepareMove();
            pilot.move();
            pilot.changeSpeed();
        }
        checkCollisions();
        return moves;
    }

    /** Forgets what happened in the last move. Even if it stands still, it comes inside if it was placed over an edge. */
    private void prepareMove() {
        stays = false;
        crossedEdge = false;
        goTo(column, row);
    }

    /** Moves the anchor one cell along the heading. */
    void advanceOneCell() {
        goTo(column + columnStep(heading), row + rowStep(heading));
    }

    /**
     * Applies the rules of the materials and the entities it has ahead. Any of them can end the move.
     *
     * @return whether it can go on
     */
    boolean lookAhead() {
        checkMaterials();
        checkAhead();
        return !stays;
    }

    /** What an entity that goes by squares does when it starts the move to the centre of the next one: a sound, a step. */
    protected void onSquareMoveStarted() {
    }

    /** What it does halfway to the next centre: another step. */
    protected void onSquareMoveHalfway() {
    }

    /** Takes the anchor to a position. Past a joined edge of the world it comes back in on the opposite one; at any other it stops. */
    private void goTo(double nextColumn, double nextRow) {
        column = insideColumn(nextColumn);
        row = insideRow(nextRow);
        crossedEdge |= column != nextColumn || row != nextRow;
    }

    /** Columns it advances for each cell it moves at an angle. The longer of its two axes advances one, so on a diagonal both do. */
    private static double columnStep(double degrees) {
        return thousandths(Math.sin(Math.toRadians(degrees)) / longerAxis(degrees));
    }

    /** The same with the rows, down. */
    private static double rowStep(double degrees) {
        return thousandths(-Math.cos(Math.toRadians(degrees)) / longerAxis(degrees));
    }

    private static double longerAxis(double degrees) {
        double radians = Math.toRadians(degrees);
        return Math.max(Math.abs(Math.sin(radians)), Math.abs(Math.cos(radians)));
    }

    /** Rounds to thousandths, so that straight and on a diagonal it advances whole cells. */
    private static double thousandths(double value) {
        return Math.round(value * 1000) / 1000.0;
    }

    /** The column in the world for a position that may be past a side: round the world, or against the wall. */
    private double insideColumn(double position) {
        return cells.joinsSides() ? goRound(position, cells.columns()) : keepInside(position, cells.columns());
    }

    /** The same with the row, past the top or the bottom. */
    private double insideRow(double position) {
        return cells.joinsTopAndBottom() ? goRound(position, cells.rows()) : keepInside(position, cells.rows());
    }

    /** Past one edge, it comes back in on the opposite one. */
    private static double goRound(double position, int size) {
        if (position < 0) {
            return position + size;
        }
        return position < size ? position : position - size;
    }

    /** The closest position between two walls that leaves its margin to both. */
    private double keepInside(double position, int size) {
        return Math.max(wallMargin(), Math.min(position, size - 1 - wallMargin()));
    }

    /** Cells from its anchor to a wall when the wall stops it: half its width, so that it is seen whole. */
    public int wallMargin() {
        return radius();
    }

    public boolean hasCrossedEdge() {
        return crossedEdge;
    }

    /** Half the width of the main piece. */
    public int radius() {
        return pieces.get(0).sprite.getWidth(0) / 2;
    }

    // Heading: turning at once, and which of the sixteen directions it faces.

    /** Turns the entity at once, and it wants to stay like that. */
    public void face(Direction direction) {
        heading = direction.degrees();
        pilot.keepHeading();
    }

    /** The one of the sixteen directions closest to the heading: the one its pictures face. */
    public Direction direction() {
        return Direction.closestTo(heading);
    }

    // Rules: materials and entities ahead.

    /** Which material to look for, and what to do before entering it. */
    private record MaterialRule(Material material, Runnable action) {
    }

    /**
     * From now on, before the entity moves to a cell where it would touch a material, it does something:
     * {@link #stay}, {@link #bounce}, explode... If the action does not end the move, the entity goes in.
     * The rules are checked in the order they are added.
     */
    public void onMaterial(Material material, Runnable action) {
        materialRules.add(new MaterialRule(material, action));
    }

    private void checkMaterials() {
        for (MaterialRule rule : materialRules) {
            if (wouldTouch(rule.material, columnStep(heading), rowStep(heading))) {
                rule.action.run();
            }
        }
    }

    /** Which entities to look for, and what to do before touching each one. */
    private record AheadRule<T extends Entity>(List<T> others, Consumer<T> action) {
        void check(Entity entity) {
            for (T other : others) {
                if (other != entity && entity.wouldTouch(other, columnStep(entity.heading), rowStep(entity.heading))) {
                    action.accept(other);
                }
            }
        }
    }

    /**
     * From now on, before the entity moves to a cell where it would touch any of the others, it does
     * something: with {@link #stay} it does not go through them. For what happens once they touch, there is
     * {@link #onCollision}.
     *
     * @param action what to do; it receives the entity that is ahead
     */
    public <T extends Entity> void onAhead(List<T> others, Consumer<T> action) {
        aheadRules.add(new AheadRule<>(others, action));
    }

    private void checkAhead() {
        for (AheadRule<?> rule : aheadRules) {
            rule.check(this);
        }
    }

    // What a rule can do before a move: stop it, or bounce.

    /** Ends the move here: the entity does not enter what it has ahead. It is for the rules of {@link #onMaterial} and {@link #onAhead}. */
    public void stay() {
        stays = true;
    }

    /**
     * Ends the move here, and the entity turns at once as a ball does against a material: one at a side
     * sends it back to the other side, and one above or below, down or up.
     */
    public void bounce(Material material) {
        bounce(wouldTouch(material, columnStep(heading), 0), wouldTouch(material, 0, rowStep(heading)));
    }

    /** The same against another entity. It is for the rules of {@link #onAhead}. */
    public void bounce(Entity other) {
        bounce(wouldTouch(other, columnStep(heading), 0), wouldTouch(other, 0, rowStep(heading)));
    }

    private void bounce(boolean beside, boolean aboveOrBelow) {
        if (beside == aboveOrBelow) {
            heading += 180;    // into a corner, or against the tip of one: it goes back the way it came
        } else {
            heading = beside ? -heading : 180 - heading;
        }
        pilot.keepHeading();
        stay();
    }

    // Geometry: what it would touch or does touch, and its hit zone.

    /** Whether it would touch another entity a step away: a cell, or a whole square if it goes by squares. The entity does not move. */
    private boolean wouldTouch(Entity other, double columnStep, double rowStep) {
        double oldColumn = column;
        double oldRow = row;
        column = insideColumn(column + columnStep * pilot.squareSide());
        row = insideRow(row + rowStep * pilot.squareSide());
        try {
            return touches(other);
        } finally {
            column = oldColumn;
            row = oldRow;
        }
    }

    /** Whether the entity would touch a material if it moved one step in a direction, whichever way it goes: a cell, or a whole square if it goes by squares. */
    public boolean hasMaterial(Direction direction, Material material) {
        return wouldTouch(material, columnStep(direction.degrees()), rowStep(direction.degrees()));
    }

    /**
     * Whether it would touch a material a step away. What counts is a square around its anchor, which is the
     * same whichever way it faces, so turning never puts it into a wall: its hit zone, or the size of
     * its main piece if it has none.
     */
    private boolean wouldTouch(Material material, double columnStep, double rowStep) {
        int reach = hitRadius >= 0 ? hitRadius : radius();
        int middleColumn = (int) Math.round(column + columnStep * pilot.squareSide());
        int middleRow = (int) Math.round(row + rowStep * pilot.squareSide());
        for (int y = middleRow - reach; y <= middleRow + reach; y++) {
            for (int x = middleColumn - reach; x <= middleColumn + reach; x++) {
                if (cells.materialAt(x, y) == material) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Whether this entity and the other paint the same cell, or reach the hit zone of the one that has
     * it. The rectangles go first: they are quick to compare and leave very few pieces to look at
     * cell by cell.
     */
    private boolean touches(Entity other) {
        if (hitRadius >= 0) {
            return other.reaches(this);
        }
        if (other.hitRadius >= 0) {
            return reaches(other);
        }
        for (Piece mine : pieces) {
            for (Piece theirs : other.pieces) {
                if (mine.collides() && theirs.collides() && mine.overlap(theirs) && mine.touches(theirs)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Whether this entity, with its zone or its cells, reaches the hit zone of another. */
    private boolean reaches(Entity zoned) {
        if (!collides() || !zoned.collides()) {
            return false;
        }
        int zoneColumn = (int) Math.round(zoned.column);
        int zoneRow = (int) Math.round(zoned.row);
        if (hitRadius >= 0) {
            int reach = hitRadius + zoned.hitRadius;
            return Math.abs(cells.columnOffset((int) Math.round(column), zoneColumn)) <= reach
                    && Math.abs(cells.rowOffset((int) Math.round(row), zoneRow)) <= reach;
        }
        return pieces.stream().anyMatch(piece -> piece.collides()
                && piece.paintsIn(zoneColumn, zoneRow, zoned.hitRadius));
    }

    /** Whether any of its pieces collides now. */
    private boolean collides() {
        return pieces.stream().anyMatch(Piece::collides);
    }

    /**
     * Gives the entity a hit zone: from now on it does not collide by the cells it paints, but by a
     * square around its anchor. A small one forgives the brushes: only what goes well into the
     * entity touches it. While no piece of the entity collides, neither does its zone. It is also
     * what touches the materials: see {@link #onMaterial}.
     *
     * @param radius cells from the anchor to each side of the square
     */
    public void setHitRadius(int radius) {
        if (radius < 0) {
            throw new IllegalArgumentException("The radius of a hit zone cannot be negative");
        }
        hitRadius = radius;
    }

    /**
     * Whether the entity, placed in a cell, would be painted over any of the others as they are
     * seen now, solid or not. It serves to look for a free place; the entity does not move.
     */
    public boolean wouldCover(int column, int row, List<? extends Entity> others) {
        double oldColumn = this.column;
        double oldRow = this.row;
        place(column, row);
        try {
            for (Entity other : others) {
                if (other != this && covers(other)) {
                    return true;
                }
            }
            return false;
        } finally {
            this.column = oldColumn;
            this.row = oldRow;
        }
    }

    private boolean covers(Entity other) {
        for (Piece mine : pieces) {
            for (Piece theirs : other.pieces) {
                if (mine.shown && theirs.shown && mine.overlap(theirs) && mine.touches(theirs)) {
                    return true;
                }
            }
        }
        return false;
    }

    // Rules: touching and nearing others, checked at the end of every step.

    /**
     * Which entities to look for, how close they must be to count, and what to do with each one that does.
     * A distance of zero counts what it touches; more than zero, what it touches or has its anchor
     * nearer than that many cells.
     */
    private record CollisionRule<T extends Entity>(List<T> others, int distance, Consumer<T> action) {
        void check(Entity entity) {
            for (T other : others) {
                if (other != entity && entity.isNear(other, distance)) {
                    action.accept(other);
                }
            }
        }
    }

    /**
     * From now on, at the end of every step, the entity looks whether it touches any of the others,
     * and does something with each one that it touches. Each call adds a rule to the ones it had.
     *
     * @param action what to do; it receives the entity that has been touched
     */
    public <T extends Entity> void onCollision(List<T> others, Consumer<T> action) {
        collisionRules.add(new CollisionRule<>(others, 0, action));
    }

    /**
     * One rule for a whole list: what to do when any of them touches any of the others.
     *
     * @param action what to do; it receives the two that touch, first the one of the first list
     */
    public static <A extends Entity, B extends Entity> void onCollision(List<A> ones, List<B> others,
            BiConsumer<A, B> action) {
        for (A one : ones) {
            one.onCollision(others, other -> action.accept(one, other));
        }
    }

    /**
     * The same, with each one that is closer than some cells, even if it does not touch it. The rules
     * are checked in the order they are added.
     */
    public <T extends Entity> void onNear(List<T> others, int distance, Consumer<T> action) {
        collisionRules.add(new CollisionRule<>(others, distance, action));
    }

    private void checkCollisions() {
        for (CollisionRule<?> rule : collisionRules) {
            rule.check(this);
        }
    }

    /**
     * Whether the other is near: touching it, or, with a distance, its anchor closer than that many
     * cells. What is not seen in the other is never near. The entity itself need not be seen: it
     * may wait hidden.
     */
    private boolean isNear(Entity other, int distance) {
        if (touches(other)) {
            return true;
        }
        return distance > 0
                && other.collides()
                && Math.hypot(
                        cells.columnOffset((int) Math.round(column), (int) Math.round(other.column)),
                        cells.rowOffset((int) Math.round(row), (int) Math.round(other.row))) < distance;
    }

    // Painting: where it is seen, and which bitmap of each piece is stamped.

    /** Paints every piece that is shown. Painting changes nothing in the entity. */
    public void paint() {
        for (Piece piece : pieces) {
            piece.paint();
        }
    }

    /**
     * Cells the entity is painted ahead of its anchor, to give a feeling of speed: 1 at the normal
     * speed, one more for each tick that its moves have come closer, and none if it goes slower.
     */
    private int lead() {
        return Math.max(0, baseTicksPerMove + 1 - ticksPerMove);
    }

    /** Column where the entity is seen: its anchor plus the lead, without leaving the world. */
    public int paintedColumn() {
        return (int) insideColumn(columnAhead(0));
    }

    /** Row where the entity is seen: its anchor plus the lead, without leaving the world. */
    public int paintedRow() {
        return (int) insideRow(rowAhead(0));
    }

    /** Column of the point some cells in front of the place where the entity is seen. */
    public int columnAhead(int distance) {
        return (int) Math.round(column) + along(direction().dx(), lead() + distance);
    }

    /** Row of the point some cells in front of the place where the entity is seen. */
    public int rowAhead(int distance) {
        return (int) Math.round(row) + along(direction().dy(), lead() + distance);
    }

    /**
     * The part of a distance that goes along one axis: all of it when facing straight, and less the
     * more the direction leans to the other axis.
     *
     * @param axis how much the direction advances along the axis, from -1 to 1
     */
    private int along(double axis, int distance) {
        return (int) Math.round(axis * distance);
    }

    /**
     * One piece of the entity: a sprite in its place, and how it is now. It sees the direction and the
     * position of its entity, so it goes wherever the entity goes.
     */
    private final class Piece {
        /** The value of the enum of the entity that names it. */
        private final PieceName name;
        private final Sprite sprite;
        /**
         * Position relative to the anchor in each of the sixteen directions, north first:
         * [direction]{x, y}. They are worked out once, so painting never repeats the trigonometry.
         * Those of a fixed piece are all the same.
         */
        private final int[][] positions = new int[Direction.values().length][2];
        private boolean shown = true;
        /** The iteration when it appeared: its animation is measured from it. */
        private long shownSince;
        /** Whether it collides, while it is shown. */
        private boolean solid = true;
        /** Ticks that each frame of its animation is seen. */
        private final int frameTicks;

        Piece(PieceName name, Sprite sprite, int x, int y, int frameTicks, boolean turns) {
            this.name = name;
            this.sprite = sprite;
            this.frameTicks = frameTicks;
            for (int d = 0; d < positions.length; d++) {
                double radians = turns ? Math.toRadians(d * 360.0 / positions.length) : 0;
                double cos = Math.cos(radians);
                double sin = Math.sin(radians);
                positions[d][0] = (int) Math.round(x * cos - y * sin);
                positions[d][1] = (int) Math.round(x * sin + y * cos);
            }
        }

        /** Shows it or hides it. */
        void show(boolean show) {
            if (show && !shown) {
                shownSince = now;
            }
            shown = show;
        }

        /**
         * The frame it shows now. Its animation starts when the piece appears, whatever states the entity
         * goes through, and after the last frame it goes back to the first, unless it is hidden by then.
         */
        private int frame() {
            return (int) ((now - shownSince) / frameTicks % sprite.frameCount());
        }

        /** Ticks that all its frames last, once. */
        private int animationTicks() {
            return sprite.frameCount() * frameTicks;
        }

        void paint() {
            if (shown) {
                cells.stamp(sprite, bitmap(), left(), top(), CellGrid.MAX_INTENSITY);
            }
        }

        /** Bitmap it shows now. */
        private int bitmap() {
            return sprite.bitmapOf(direction(), frame());
        }

        private int width() {
            return sprite.getWidth(bitmap());
        }

        private int height() {
            return sprite.getHeight(bitmap());
        }

        /** Column where its bitmap starts, so that its centre falls in its place. */
        private int left() {
            return paintedColumn() + positions[direction().ordinal()][0] - width() / 2;
        }

        /** Row where its bitmap starts, so that its centre falls in its place. */
        private int top() {
            return paintedRow() + positions[direction().ordinal()][1] - height() / 2;
        }

        /** A hidden piece never collides. */
        boolean collides() {
            return shown && solid;
        }

        /** Whether its rectangle overlaps that of a piece of another entity. */
        boolean overlap(Piece other) {
            int dx = cells.columnOffset(left(), other.left());
            int dy = cells.rowOffset(top(), other.top());
            return dx < width() && dx + other.width() > 0 && dy < height() && dy + other.height() > 0;
        }

        /** Whether both paint the same cell. It looks only at the cells that both rectangles share. */
        boolean touches(Piece other) {
            int dx = cells.columnOffset(left(), other.left());
            int dy = cells.rowOffset(top(), other.top());
            int right = Math.min(width(), dx + other.width());
            int bottom = Math.min(height(), dy + other.height());
            for (int y = Math.max(0, dy); y < bottom; y++) {
                for (int x = Math.max(0, dx); x < right; x++) {
                    if (isPainted(x, y) && other.isPainted(x - dx, y - dy)) {
                        return true;
                    }
                }
            }
            return false;
        }

        /** Whether it paints any cell of the square around a cell of the world. */
        boolean paintsIn(int column, int row, int radius) {
            int dx = cells.columnOffset(left(), column);
            int dy = cells.rowOffset(top(), row);
            int right = Math.min(width() - 1, dx + radius);
            int bottom = Math.min(height() - 1, dy + radius);
            for (int y = Math.max(0, dy - radius); y <= bottom; y++) {
                for (int x = Math.max(0, dx - radius); x <= right; x++) {
                    if (isPainted(x, y)) {
                        return true;
                    }
                }
            }
            return false;
        }

        /** Whether it paints a cell of its rectangle, counted from the corner. */
        private boolean isPainted(int x, int y) {
            return sprite.getIntensity(bitmap(), x, y) > 0;
        }
    }
}
