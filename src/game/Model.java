package game;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A model of the world: n sprites, each at a position relative to the model's anchor, and one
 * direction shared by all of them. The sprites are fixed pictures that several models can share;
 * everything that changes is kept here: the anchor, the direction, the speed, and which frame each
 * sprite shows.
 *
 * <p>The relative positions are given for a model facing north; turning the model turns the
 * bitmap and the relative position of every sprite. The turned positions of the eight directions
 * are worked out once, when the model is built, so painting never repeats the trigonometry.
 */
final class Model {
    private final Sprite[] sprites;
    /** Position of each sprite relative to the anchor, per direction: [direction][sprite]{x, y}. */
    private final int[][][] positions;
    /** Whether each sprite is painted. */
    private final boolean[] shown;
    /** Whether each sprite collides, while it is shown. */
    private final boolean[] solid;
    /** Current frame of the animation of each sprite. */
    private final int[] currentFrames;
    /** Anchor of the model in the grid. */
    private int column;
    private int row;
    private Direction direction = Direction.N;
    /** Direction the model wants to face; {@link #step} takes it there. */
    private Direction targetDirection = Direction.N;
    /** Ticks between one move and the next at the normal speed, the slowest one. */
    private final int baseTicksPerMove;
    /** The same at the current speed: the fewer, the faster, down to 1. */
    private int ticksPerMove;
    /** Ticks between moves that the model wants to reach; {@link #step} takes it there. */
    private int targetTicksPerMove;
    /** Whether the speed may change at the next move. */
    private boolean speedChangeDue;
    /** Ticks it takes to turn one eighth or to change speed: the higher, the heavier it feels. */
    private final int inertia;
    /** Cells the anchor advances in one move. */
    private final int cellsPerMove;

    /**
     * @param sprites      sprites of the model
     * @param positions    one relative position {@code {x, y}} per sprite, facing north
     * @param ticksPerMove ticks between one move and the next at the normal speed
     * @param cellsPerMove cells it advances in one move
     * @param inertia      ticks it takes to turn one eighth or to change speed
     */
    Model(Sprite[] sprites, int[][] positions, int ticksPerMove, int cellsPerMove,
            int inertia) {
        if (sprites.length != positions.length) {
            throw new IllegalArgumentException("There must be one position per sprite");
        }
        this.sprites = sprites;
        this.positions = turnedPositions(positions);
        shown = new boolean[sprites.length];
        Arrays.fill(shown, true);
        solid = new boolean[sprites.length];
        Arrays.fill(solid, true);
        currentFrames = new int[sprites.length];
        baseTicksPerMove = ticksPerMove;
        this.ticksPerMove = ticksPerMove;
        targetTicksPerMove = ticksPerMove;
        this.cellsPerMove = cellsPerMove;
        this.inertia = inertia;
    }

    /** The relative positions turned to each of the eight directions, north first. */
    private static int[][][] turnedPositions(int[][] north) {
        Direction[] directions = Direction.values();
        int[][][] turned = new int[directions.length][north.length][2];
        for (int d = 0; d < directions.length; d++) {
            double radians = Math.toRadians(d * 360.0 / directions.length);
            double cos = Math.cos(radians);
            double sin = Math.sin(radians);
            for (int i = 0; i < north.length; i++) {
                turned[d][i][0] = (int) Math.round(north[i][0] * cos - north[i][1] * sin);
                turned[d][i][1] = (int) Math.round(north[i][0] * sin + north[i][1] * cos);
            }
        }
        return turned;
    }

    /** Moves the anchor of the model to the given cell. */
    void place(int column, int row) {
        this.column = column;
        this.row = row;
    }

    /** Sets the speed the model wants to reach: the fewer ticks between moves, the faster. */
    void setTargetTicksPerMove(int ticks) {
        targetTicksPerMove = ticks;
    }

    /**
     * One tick of the model: it turns, moves, changes frame and changes speed, each thing when it
     * is time for it.
     *
     * <p>The speed only changes at a move. When the model slows down its lead loses one cell, and
     * the one that the anchor advances makes up for it: the picture never goes backwards.
     *
     * @param iterations ticks taken so far
     * @return whether the model has moved
     */
    boolean step(CellGrid cells, long iterations) {
        if (iterations % inertia == 0) {
            turn();
            speedChangeDue = true;
        }
        if (iterations % ticksPerMove != 0) {
            return false;
        }
        move(direction.dx() * cellsPerMove, direction.dy() * cellsPerMove, cells);
        animate();
        if (speedChangeDue) {
            ticksPerMove += Integer.signum(targetTicksPerMove - ticksPerMove);
            speedChangeDue = false;
        }
        return true;
    }

    /** Moves the anchor over the closed world: past one edge it comes back in on the opposite one. */
    private void move(int dx, int dy, CellGrid cells) {
        column = Math.floorMod(column + dx, cells.columns());
        row = Math.floorMod(row + dy, cells.rows());
    }

    /** Turns the model at once, so every sprite takes the bitmap and offset of the new direction. */
    void face(Direction direction) {
        this.direction = direction;
        targetDirection = direction;
    }

    /** The direction the model faces now. */
    Direction direction() {
        return direction;
    }

    /**
     * The direction that best fits the line from the anchor to the given cell: the one
     * with the fewest degrees of difference. The anchor itself fits every direction
     * equally, so it keeps the current one.
     */
    Direction directionTowards(int x, int y) {
        int dx = x - column;
        int dy = y - row;
        if (dx == 0 && dy == 0) {
            return direction;
        }
        // Angle clockwise from north, in steps of one eighth of a turn.
        double steps = Math.atan2(dx, -dy) / (Math.PI / 4);
        int index = (int) Math.round(steps);
        Direction[] directions = Direction.values();
        return directions[Math.floorMod(index, directions.length)];
    }

    /** Cells from the anchor to the given cell, in a straight line. */
    double distanceTo(int x, int y) {
        return Math.hypot(x - column, y - row);
    }

    /**
     * Sets the direction the model wants to face: towards the given cell. When the cell is under
     * the model it goes straight on; otherwise it would turn for ever about it.
     */
    void aimAt(int x, int y) {
        int radius = sprites[0].getWidth(0) / 2;
        targetDirection = distanceTo(x, y) > radius ? directionTowards(x, y) : direction;
    }

    /** Turns one eighth towards the direction it wants to face, the short way round. */
    private void turn() {
        int diff = Math.floorMod(targetDirection.ordinal() - direction.ordinal(),
                Direction.values().length);
        if (diff == 0) {
            return;
        }
        direction = diff <= Direction.values().length / 2
                ? direction.rotate() : direction.antiRotate();
    }

    /** Shows or hides one sprite of the model. */
    void show(int sprite, boolean shown) {
        this.shown[sprite] = shown;
    }

    /** Makes one sprite of the model collide or not. All of them do unless told otherwise. */
    void setSolid(int sprite, boolean solid) {
        this.solid[sprite] = solid;
    }

    /** Moves every sprite to its next frame, going back to the first after the last one. */
    private void animate() {
        for (int i = 0; i < sprites.length; i++) {
            currentFrames[i] = (currentFrames[i] + 1) % sprites[i].frameCount();
        }
    }

    /**
     * Cells the model is painted ahead of its anchor, to give a feeling of speed: 1 at the normal
     * speed, and one more for each tick that its moves have come closer.
     */
    private int lead() {
        return baseTicksPerMove + 1 - ticksPerMove;
    }

    /** Column where the model is seen: its anchor plus the lead. */
    int paintedColumn() {
        return column + leadAlong(direction.dx());
    }

    /** Row where the model is seen: its anchor plus the lead. */
    int paintedRow() {
        return row + leadAlong(direction.dy());
    }

    /**
     * The part of the lead that goes along one axis: all of it when facing straight, and the
     * lead by the cosine of 45 degrees on a diagonal, where it is shared between both axes.
     *
     * @param axis how much the direction moves along the axis: -1, 0 or 1
     */
    private int leadAlong(int axis) {
        return (int) Math.round(axis * lead() / Math.hypot(direction.dx(), direction.dy()));
    }

    /**
     * Paints the model: every shown sprite in its current frame and the model's direction,
     * centred on its relative position turned with the model. The anchor is taken where the lead
     * puts it. Painting changes nothing in the model.
     */
    void paint(CellGrid cells) {
        for (int i = 0; i < sprites.length; i++) {
            if (!shown[i]) {
                continue;
            }
            cells.stamp(sprites[i], bitmap(i), left(i), top(i),
                    sprites[i].colorOf(currentFrames[i]), CellGrid.MAX_INTENSITY);
        }
    }

    /** Bitmap that one sprite shows now. */
    private int bitmap(int sprite) {
        return sprites[sprite].bitmapOf(direction, currentFrames[sprite]);
    }

    /** Column where the bitmap of one sprite starts, so that its centre falls in its place. */
    private int left(int sprite) {
        return paintedColumn() + positions[direction.ordinal()][sprite][0] - width(sprite) / 2;
    }

    /** Row where the bitmap of one sprite starts, so that its centre falls in its place. */
    private int top(int sprite) {
        return paintedRow() + positions[direction.ordinal()][sprite][1] - height(sprite) / 2;
    }

    private int width(int sprite) {
        return sprites[sprite].getWidth(bitmap(sprite));
    }

    private int height(int sprite) {
        return sprites[sprite].getHeight(bitmap(sprite));
    }

    /**
     * The models of the list that this one touches now, itself apart. The rectangles go first:
     * they are quick to compare and leave very few models to look at cell by cell.
     */
    List<Model> collisions(List<Model> models, CellGrid cells) {
        List<Model> touched = new ArrayList<>();
        for (Model other : models) {
            if (other != this && isNear(other, cells) && touches(other, cells)) {
                touched.add(other);
            }
        }
        return touched;
    }

    /** Whether the rectangle of a sprite of this model overlaps that of one of the other. */
    boolean isNear(Model other, CellGrid cells) {
        for (int i = 0; i < sprites.length; i++) {
            for (int j = 0; j < other.sprites.length; j++) {
                if (collides(i) && other.collides(j) && spritesNear(i, other, j, cells)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Whether this model and the other paint the same cell. */
    boolean touches(Model other, CellGrid cells) {
        for (int i = 0; i < sprites.length; i++) {
            for (int j = 0; j < other.sprites.length; j++) {
                if (collides(i) && other.collides(j) && spritesTouch(i, other, j, cells)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** A hidden sprite never collides. */
    private boolean collides(int sprite) {
        return shown[sprite] && solid[sprite];
    }

    private boolean spritesNear(int mine, Model other, int theirs, CellGrid cells) {
        int dx = shortWay(left(mine), other.left(theirs), cells.columns());
        int dy = shortWay(top(mine), other.top(theirs), cells.rows());
        return dx < width(mine) && dx + other.width(theirs) > 0
                && dy < height(mine) && dy + other.height(theirs) > 0;
    }

    /** Looks only at the cells that both rectangles share, counted from the corner of mine. */
    private boolean spritesTouch(int mine, Model other, int theirs, CellGrid cells) {
        int dx = shortWay(left(mine), other.left(theirs), cells.columns());
        int dy = shortWay(top(mine), other.top(theirs), cells.rows());
        int right = Math.min(width(mine), dx + other.width(theirs));
        int bottom = Math.min(height(mine), dy + other.height(theirs));
        for (int y = Math.max(0, dy); y < bottom; y++) {
            for (int x = Math.max(0, dx); x < right; x++) {
                if (sprites[mine].getIntensity(bitmap(mine), x, y) > 0
                        && other.sprites[theirs].getIntensity(other.bitmap(theirs), x - dx, y - dy) > 0) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Cells from one position to another by the shorter way round the closed world: negative to
     * the left or up. Two models on opposite edges are close to each other.
     */
    private static int shortWay(int from, int to, int size) {
        return Math.floorMod(to - from + size / 2, size) - size / 2;
    }
}
