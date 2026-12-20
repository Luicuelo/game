package game;

import java.util.Arrays;

/**
 * A model of the world: n sprites, each at a position relative to the model's anchor, and one
 * direction shared by all of them. The sprites are fixed pictures that several models can share;
 * everything that changes is kept here: the anchor, the direction, and which frame each sprite
 * shows.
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
    /** Current frame of the animation of each sprite. */
    private final int[] currentFrames;
    /** Anchor of the model in the grid. */
    private int column;
    private int row;
    private Direction direction = Direction.N;
    /** Direction the model wants to face; it turns one eighth towards it per step. */
    private Direction targetDirection = Direction.N;

    /**
     * @param sprites   sprites of the model
     * @param positions one relative position {@code {x, y}} per sprite, facing north
     */
    Model(Sprite[] sprites, int[][] positions) {
        if (sprites.length != positions.length) {
            throw new IllegalArgumentException("There must be one position per sprite");
        }
        this.sprites = sprites;
        this.positions = turnedPositions(positions);
        shown = new boolean[sprites.length];
        Arrays.fill(shown, true);
        currentFrames = new int[sprites.length];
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

    /**
     * Moves the anchor over the closed world: past one edge it comes back in on the opposite one.
     *
     * @param dx cells to the right, negative to the left
     * @param dy cells down, negative up
     * @return whether the anchor crossed an edge
     */
    boolean move(int dx, int dy, CellGrid cells) {
        int nextColumn = column + dx;
        int nextRow = row + dy;
        column = Math.floorMod(nextColumn, cells.columns());
        row = Math.floorMod(nextRow, cells.rows());
        return column != nextColumn || row != nextRow;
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

    /** Sets the direction the model wants to face: towards the given cell. */
    void aimAt(int x, int y) {
        targetDirection = directionTowards(x, y);
    }

    /** Turns one eighth towards the target direction, the short way round. */
    private void turnTowardsTarget() {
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

    /**
     * One step of the model: it turns one eighth towards the direction it wants to face, and
     * every sprite moves to its next frame, going back to the first after the last one.
     */
    void step() {
        turnTowardsTarget();
        for (int i = 0; i < sprites.length; i++) {
            currentFrames[i] = (currentFrames[i] + 1) % sprites[i].frameCount();
        }
    }

    /**
     * Paints the model: every shown sprite in its current frame and the model's direction,
     * centred on its relative position turned with the model. Painting changes nothing in the
     * model.
     */
    void paint(CellGrid cells) {
        int[][] offsets = positions[direction.ordinal()];
        for (int i = 0; i < sprites.length; i++) {
            if (!shown[i]) {
                continue;
            }
            Sprite sprite = sprites[i];
            int frame = currentFrames[i];
            int bitmap = sprite.bitmapOf(direction, frame);
            cells.stamp(sprite, bitmap, column + offsets[i][0] - sprite.getWidth(bitmap) / 2,
                    row + offsets[i][1] - sprite.getHeight(bitmap) / 2,
                    sprite.colorOf(frame), CellGrid.MAX_INTENSITY);
        }
    }
}
