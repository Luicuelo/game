package game;

import java.util.Arrays;

/**
 * A model of the world: n sprites, each at a position relative to the model's anchor, and one
 * direction shared by all of them. The relative positions are given for a model facing north;* turning the model turns the frame and the relative position of every sprite. The turned
 * positions of the eight directions are worked out once, when the model is built, so painting
 * never repeats the trigonometry.
 */
final class Model {
    private final Sprite[] sprites;
    /** Position of each sprite relative to the anchor, per direction: [direction][sprite]{x, y}. */
    private final int[][][] positions;
    /** Whether each sprite is painted. */
    private final boolean[] shown;
    /** Anchor of the model in the grid. */
    private int column;
    private int row;
    private Direction direction = Direction.N;
    /** Direction the model wants to face; it turns one step towards it per painting. */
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

    /** Turns the model at once, so every sprite takes the frame and offset of the new direction. */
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

    /** Turns one step towards the target direction, the short way round. */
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

    /** Advances the animation of every sprite by one tick. */
    void step() {
        for (Sprite sprite : sprites) {
            sprite.nextFrame();
        }
    }

    /**
     * Paints the model: every shown sprite in the frame for the model's direction, centred on
     * its relative position turned with the model.
     */
    void paint(CellGrid cells) {
        turnTowardsTarget();
        int[][] offsets = positions[direction.ordinal()];
        for (int i = 0; i < sprites.length; i++) {
            if (!shown[i]) {
                continue;
            }
            Sprite sprite = sprites[i];
            int frame = sprite.frameOf(direction);
            cells.stamp(sprite, frame, column + offsets[i][0] - sprite.getWidth(frame) / 2,
                    row + offsets[i][1] - sprite.getHeight(frame) / 2, CellGrid.MAX_INTENSITY);
        }
    }
}
