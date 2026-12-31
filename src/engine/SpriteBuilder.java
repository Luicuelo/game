package engine;

import java.util.Arrays;
import java.util.Locale;

/**
 * It makes sprites from drawings made of text, one character per cell, which says how strongly the
 * cell is painted: {@code #} 100%, {@code *} 75%, {@code X} 50%, {@code x} 25%, {@code .} 15%, and a
 * space nothing. {@link #spriteOf} turns one drawing to every direction, {@link #spriteOfViews} takes
 * a drawing for each one, and {@link #text} writes words. The way of a drawing, step by step:
 * <ol>
 * <li>{@link #cellsOf} reads the text: each character becomes the intensity of one cell.
 * <li>{@link #rotate} turns the cells on a canvas SAMPLES times finer than the bitmap.
 * <li>{@link #shrink} goes back to one intensity per cell: the points of the cell vote it.
 * <li>{@link #magnify} repeats each cell to reach the size wanted.
 * </ol>
 * {@link #turn} chains the last three.
 */
public final class SpriteBuilder {
    /** Intensity of a contour cell; the fills are fractions of it. */
    private static final int SOLID = 255;
    /** Points per side of a cell on the canvas where drawings are turned: 4 by 4 in each cell. */
    private static final int SAMPLES = 4;

    /**
     * A sprite with every frame of its animation turned to a number of directions. A direction
     * without bitmaps of its own takes those of the previous one clockwise: with eight, NNE looks
     * like N; with one, the sprite looks the same whichever way it faces.
     *
     * @param frames         drawing of each frame of the animation, pointing north
     * @param colors         colour of each frame
     * @param directionCount directions with bitmaps of their own: 16, 8, 4 (N, E, S, W) or 1 (none)
     * @param scale          cells of a bitmap per cell of the drawing
     */
    public static Sprite spriteOf(String[][] frames, Palette[] colors, int directionCount, int scale) {
        if (directionCount != 16 && directionCount != 8 && directionCount != 4 && directionCount != 1) {
            throw new IllegalArgumentException("A sprite has 16, 8, 4 or 1 directions, not " + directionCount);
        }
        int[][][][] groups = new int[directionCount][frames.length][][];
        for (int d = 0; d < directionCount; d++) {
            for (int f = 0; f < frames.length; f++) {
                groups[d][f] = turn(cellsOf(frames[f]), d * 360.0 / directionCount, scale);
            }
        }
        return spriteOf(groups, colors);
    }

    /**
     * A sprite with a drawing of its own for each view, for the things that do not look the same
     * turned: a face has two eyes from the front, one in profile and none from behind. Nothing is
     * turned here; see {@link #mirrored} to make one profile from the other.
     *
     * @param views  the views to the north (from behind), east, south (from the front) and west, in
     *               this order, each one with a drawing per frame of the animation
     * @param colors colour of each frame
     * @param scale  cells of a bitmap per cell of the drawing
     */
    public static Sprite spriteOfViews(String[][][] views, Palette[] colors, int scale) {
        if (views.length != 4) {
            throw new IllegalArgumentException("The views are four, north, east, south and west, not " + views.length);
        }
        int[][][][] groups = new int[views.length][colors.length][][];
        for (int v = 0; v < views.length; v++) {
            for (int f = 0; f < colors.length; f++) {
                groups[v][f] = magnify(cellsOf(views[v][f]), scale);
            }
        }
        return spriteOf(groups, colors);
    }

    /** A drawing with its left and its right exchanged. */
    public static String[] mirrored(String[] drawing) {
        String[] mirrored = new String[drawing.length];
        for (int row = 0; row < drawing.length; row++) {
            mirrored[row] = new StringBuilder(drawing[row]).reverse().toString();
        }
        return mirrored;
    }

    /** An explosion: all the frames of {@link CommonDrawings#EXPLOSION}, in the colour given. */
    public static Sprite explosion(Palette color, int scale) {
        return spriteOf(CommonDrawings.EXPLOSION, repeated(color, CommonDrawings.EXPLOSION.length), 1, scale);
    }

    /** The ten digits. Here the frames are not an animation: the frame is the digit. */
    public static Sprite digits(Palette color, int scale) {
        return spriteOf(CommonDrawings.DIGITS, repeated(color, CommonDrawings.DIGITS.length), 1, scale);
    }

    /**
     * A text in one line, with a frame for each size, so that it can grow; with one size, it is still.
     *
     * @param text  letters from A to Z, digits and spaces; small letters are painted as capitals
     * @param sizes cells of the bitmap per cell of the drawing, in each frame
     */
    public static Sprite text(String text, Palette color, int... sizes) {
        int[][] cells = cellsOf(drawingOf(text));
        int[][][][] groups = new int[1][sizes.length][][];
        for (int f = 0; f < sizes.length; f++) {
            groups[0][f] = magnify(cells, sizes[f]);
        }
        return spriteOf(groups, repeated(color, sizes.length));
    }

    /** The characters of a text side by side, with an empty column between them. */
    private static String[] drawingOf(String text) {
        String[] rows = new String[CommonDrawings.LETTERS[0].length];
        for (int row = 0; row < rows.length; row++) {
            StringBuilder line = new StringBuilder();
            for (char character : text.toUpperCase(Locale.ROOT).toCharArray()) {
                if (!line.isEmpty()) {
                    line.append(' ');
                }
                line.append(rowOf(character, row));
            }
            rows[row] = line.toString();
        }
        return rows;
    }

    private static String rowOf(char character, int row) {
        if (character >= 'A' && character <= 'Z') {
            return CommonDrawings.LETTERS[character - 'A'][row];
        }
        if (character >= '0' && character <= '9') {
            return CommonDrawings.DIGITS[character - '0'][row];
        }
        if (character == ' ') {
            return "     ";
        }
        throw new IllegalArgumentException("There is no drawing for the character " + character);
    }

    private static Palette[] repeated(Palette color, int frames) {
        Palette[] colors = new Palette[frames];
        Arrays.fill(colors, color);
        return colors;
    }

    /**
     * The sprite of some bitmaps in groups, one group per direction, clockwise from north, with a
     * bitmap per frame.
     */
    private static Sprite spriteOf(int[][][][] groups, Palette[] colors) {
        int frames = colors.length;
        int[][][] bitmaps = new int[groups.length * frames][][];
        // The frames go together, in order, and the whole group is repeated for each direction.
        // With two frames, A and B, and eight directions:
        //   bitmap     0    1    2    3    4    5   ...
        //   frame      A    B    A    B    A    B   ...
        //   direction  N    N    NE   NE   E    E   ...
        for (int d = 0; d < groups.length; d++) {
            System.arraycopy(groups[d], 0, bitmaps, d * frames, frames);
        }
        Sprite sprite = new Sprite(bitmaps, colors);
        Direction[] all = Direction.values();
        for (int i = 0; i < all.length; i++) {
            sprite.setFirstBitmapForDirection(all[i], i * groups.length / all.length * frames);
        }
        return sprite;
    }

    /** Intensities of the marks of a text drawing, in a square grid of its own size. */
    private static int[][] cellsOf(String[] rows) {
        int height = rows.length;
        int width = rows[0].length();
        for (String row : rows) {
            if (row.length() != width) {
                throw new IllegalArgumentException(
                        "Every row of a drawing must be " + width + " cells long");
            }
        }
        int side = sideOf(rows);
        int[][] cells = new int[side][side];
        int left = (side - width) / 2;
        int top = (side - height) / 2;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                cells[left + x][top + y] = intensityOf(rows[y].charAt(x));
            }
        }
        return cells;
    }

    /** Side of the square grid that holds a text drawing: the longest side of the drawing. */
    private static int sideOf(String[] rows) {
        return Math.max(rows[0].length(), rows.length);
    }

    /** Intensity a mark stands for; any other character leaves the cell alone. */
    private static int intensityOf(char mark) {
        int percent = switch (mark) {
            case '#' -> 100;
            case '*' -> 75;
            case 'X' -> 50;
            case 'x' -> 25;
            case '.' -> 15;
            default -> 0;
        };
        return (int) Math.round(SOLID * percent / 100.0);
    }

    /**
     * Turns a drawing by any angle, in three steps: it is turned on a canvas finer than the
     * bitmap, the canvas is shrunk to one value per cell, and the cells are magnified.
     *
     * @param drawing square grid of intensities, indexed x, y
     * @param degrees turn in degrees, clockwise on screen
     * @param scale   times each cell is repeated across and down in the final bitmap
     */
    private static int[][] turn(int[][] drawing, double degrees, int scale) {
        if (scale <= 0) {
            throw new IllegalArgumentException("The scale of a bitmap must be positive");
        }
        int[][] canvas = rotate(drawing, sideOfTurned(drawing.length, degrees), degrees);
        return magnify(shrink(canvas), scale);
    }

    /**
     * Side of the square that holds another square once turned: a tilted square needs more
     * room, up to 1.41 times its side at 45 degrees. It is always odd, so that there is a cell
     * right in the centre to turn about.
     */
    private static int sideOfTurned(int side, double degrees) {
        double radians = Math.toRadians(degrees);
        double span = side * (Math.abs(Math.cos(radians)) + Math.abs(Math.sin(radians)));
        int cells = (int) Math.ceil(span - 1e-9);    // forgives the rounding error of the sines
        return cells % 2 == 0 ? cells + 1 : cells;
    }

    /**
     * The drawing turned about the centre of a canvas with SAMPLES by SAMPLES points per cell.
     *
     * <p>It works backwards: instead of moving each cell of the drawing to its new place, which
     * would leave gaps, it visits every point of the canvas, undoes the turn, and looks at which
     * cell of the drawing was there. Every point gets its answer, so no gap is possible.
     *
     * @param cells side of the canvas, in cells
     */
    private static int[][] rotate(int[][] drawing, int cells, double degrees) {
        int side = cells * SAMPLES;
        int[][] canvas = new int[side][side];
        double cos = Math.cos(Math.toRadians(degrees));
        double sin = Math.sin(Math.toRadians(degrees));
        double centre = side / 2.0;
        int margin = (cells - drawing.length) / 2;    // empty cells around the drawing
        for (int y = 0; y < side; y++) {
            for (int x = 0; x < side; x++) {
                // From the centre of the canvas to the middle of this point.
                double dx = x + 0.5 - centre;
                double dy = y + 0.5 - centre;
                // The same point before the turn.
                double sourceX = centre + dx * cos + dy * sin;
                double sourceY = centre - dx * sin + dy * cos;
                // The cell of the drawing it falls in.
                int cellX = (int) Math.floor(sourceX / SAMPLES) - margin;
                int cellY = (int) Math.floor(sourceY / SAMPLES) - margin;
                if (cellX >= 0 && cellX < drawing.length && cellY >= 0 && cellY < drawing.length) {
                    canvas[x][y] = drawing[cellX][cellY];
                }
            }
        }
        return canvas;
    }

    /** The canvas reduced to one intensity per cell, which the points of the cell vote. */
    private static int[][] shrink(int[][] canvas) {
        int cells = canvas.length / SAMPLES;
        int[][] bitmap = new int[cells][cells];
        for (int cellY = 0; cellY < cells; cellY++) {
            for (int cellX = 0; cellX < cells; cellX++) {
                int[] counts = new int[SOLID + 1];    // points of the cell with each intensity
                for (int y = 0; y < SAMPLES; y++) {
                    for (int x = 0; x < SAMPLES; x++) {
                        counts[canvas[cellX * SAMPLES + x][cellY * SAMPLES + y]]++;
                    }
                }
                bitmap[cellX][cellY] = vote(counts);
            }
        }
        return bitmap;
    }

    /**
     * Intensity of a cell, from how many of its points have each intensity. Two rounds:
     * <ol>
     * <li>Background or drawing: when more than half of the points are empty the cell is
     * background, and keeps only a faint trace of the drawing that softens the edge.
     * <li>Which intensity of the drawing: the one with the most points wins, and the points of
     * the contour count twice, or else the fill would open gaps in it.
     * </ol>
     */
    private static int vote(int[] counts) {
        int points = SAMPLES * SAMPLES;
        int drawn = points - counts[0];
        if (counts[0] > drawn) {
            return (int) Math.round(SOLID / 2.0 * drawn / points);
        }
        int winner = SOLID;
        int most = counts[SOLID] * 2;
        for (int intensity = SOLID - 1; intensity > 0; intensity--) {
            if (counts[intensity] > most) {
                most = counts[intensity];
                winner = intensity;
            }
        }
        return winner;
    }

    /** The bitmap with every cell repeated scale times across and down. */
    private static int[][] magnify(int[][] bitmap, int scale) {
        int side = bitmap.length * scale;
        int[][] big = new int[side][side];
        for (int y = 0; y < side; y++) {
            for (int x = 0; x < side; x++) {
                big[x][y] = bitmap[x / scale][y / scale];
            }
        }
        return big;
    }
}
