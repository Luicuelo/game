package game;

import java.util.ArrayList;
import java.util.List;

/**
 * The factory of the sprites of the game: text outlines become frames of intensities, and
 * frames can be turned to any angle. Each picture is defined here as arrays of strings, one
 * string per row and one character per cell, and returned ready to stamp, as {@link #hull()}
 * and {@link #flame()} do; the model only decides where each sprite goes.
 */
final class SpriteBuilder {
    /** Intensity written where an outline covers a cell with everything it has. */
    private static final int SOLID = 255;
    /** Intensity written where an outline leaves the cell alone. */
    private static final int EMPTY = 0;

    /** Ship pointing north: solid border, fainter fill, curved bottom. */
    private static final String[] NAVE = {
            "      #      ",
            "     #*#     ",
            "    #***#    ",
            "    #***#    ",
            "   #*****#   ",
            "   #*****#   ",
            "  #*******#  ",
            "  #*******#  ",
            " #*********# ",
            " #**#####**# ",
            " ##       ## ",
            "##         ##",
            "             "
    };

    /** Flame pointing north: a W of fire hanging below the ship. */
    private static final String[] FLAME_N = {
            "         ",
            "         ",
            "#       #",
            "#**   **#",
            "#*  #  *#",
            " # # # # ",
            "  #   #  ",
            "         ",
            "         "
    };

    /** Hot core of the flame, pointing north: an open V. */
    private static final String[] CORE_N = {
            "     ",
            "#   #",
            " # # ",
            "  #  ",
            "     "
    };

    /**
     * The hull of the ship: one frame per direction, white in every one of them,
     * so stamping a frame needs no colour argument.
     *
     * @return a sprite with one frame per direction
     */
    static Sprite hull() {
        Direction[] directions = Direction.values();
        int[][][] frames = new int[directions.length][][];
        byte[][] colors = new byte[frames.length][];
        int[][] outline = mask(NAVE);
        for (int d = 0; d < directions.length; d++) {
            frames[d] = rotate(outline, d * 360 / directions.length);
            colors[d] = Palette.WHITE.getBytes();
        }
        Sprite hull = new Sprite(frames, colors);
        for (int d = 0; d < directions.length; d++) {
            hull.setFrameForDirection(directions[d], d);
        }
        return hull;
    }

    /**
     * The flame of the thruster: two phases of every direction, one red flame and
     * one yellow hot core, each with its own colour. Both are open curves, so they
     * turn with {@link #turnCurve}, which keeps their arms separate at every angle.
     *
     * @return a sprite with two frames per direction, coloured per frame
     */
    static Sprite flame() {
        Direction[] directions = Direction.values();
        int phases = 2;
        int[][][] frames = new int[directions.length * phases][][];
        byte[][] colors = new byte[frames.length][];
        int[][] fire = mask(FLAME_N);
        int[][] core = mask(CORE_N);
        for (int d = 0; d < directions.length; d++) {
            int degrees = d * 360 / directions.length;
            int base = d * phases;
            frames[base] = turnCurve(fire, degrees);
            frames[base + 1] = turnCurve(core, degrees);
            colors[base] = Palette.RED.getBytes();
            colors[base + 1] = Palette.YELLOW.getBytes();
        }
        Sprite flame = new Sprite(frames, colors);
        for (int d = 0; d < directions.length; d++) {
            flame.setFrameForDirection(directions[d], d * phases);
        }
        return flame;
    }

    /** Turns an outline into a frame of intensities, indexed x then y. */
    static int[][] mask(String[] rows) {
        int height = rows.length;
        int width = rows[0].length();
        int[][] frame = new int[width][height];
        for (int y = 0; y < height; y++) {
            if (rows[y].length() != width) {
                throw new IllegalArgumentException(
                        "Every row of an outline must be " + width + " cells long");
            }
            for (int x = 0; x < width; x++) {
                frame[x][y] = intensityOf(rows[y].charAt(x));
            }
        }
        return frame;
    }

    /**
     * Intensity each character of an outline stands for: {@code #} is the whole colour,
     * {@code *} three quarters of it, {@code X} a half, {@code x} a quarter and {@code .} a
     * fifteen per cent, which is enough to draw a faint contour around a solid body. Any other
     * character, a space above all, leaves the cell alone.
     */
    private static int intensityOf(char mark) {
        int percent = switch (mark) {
            case '#' -> 100;
            case '*' -> 75;
            case 'X' -> 50;
            case 'x' -> 25;
            case '.' -> 15;
            default -> 0;             // any other character leaves the cell alone (EMPTY)
        };
        return (int) Math.round(SOLID * percent / 100.0);
    }

    /**
     * Turns a frame clockwise by the given degrees and centres it in a square as big as its
     * longest side, so every frame of a sprite comes out with the same size.
     *
     * <p>Two passes over the frame. The first one walks it row by row and, every time a row
     * ends a run of solid cells, turns the two ends of that run and draws the segment between
     * them on the result. The second one fills every row of the result between the leftmost
     * and the rightmost cell the first pass painted: the segments alone leave thin gaps,
     * because consecutive rows of the frame land further apart than the diagonals of the grid.
     *
     * <p>The turn goes about the centre of the frame and lands centred in the square, so a
     * multiple of ninety degrees maps every cell onto one cell and comes out exact. See
     * {@link #turn} for why the cells count by their centre and not by their index.
     *
     * @param frame   outline to turn, indexed x then y
     * @param degrees turn in degrees, clockwise on screen
     * @return a square frame as big as the longest side of the one given
     */
    static int[][] rotate(int[][] frame, int degrees) {
        int width = frame.length;
        int height = frame[0].length;
        int size = Math.max(width, height);
        double radians = Math.toRadians(degrees);
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        int[][] rotated = new int[size][size];

        // Inverse mapping with supersampling: every cell of the result asks which
        // cells of the outline fall under it, instead of pushing rows of the outline
        // onto turned lines. Pushing leaves gaps and overlaps that depend on the
        // side, which is where the notched flank at 45 degrees came from; asking
        // back is symmetric by construction. A value wins a cell when it covers at
        // least a quarter of it, strongest first, so the border survives the turn.
        int samples = 8;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int[] values = new int[samples * samples];
                int count = 0;
                for (int sy = 0; sy < samples; sy++) {
                    for (int sx = 0; sx < samples; sx++) {
                        double dx = x + (sx + 0.5) / samples - size / 2.0;
                        double dy = y + (sy + 0.5) / samples - size / 2.0;
                        int sourceX = (int) Math.floor(dx * cos + dy * sin + width / 2.0);
                        int sourceY = (int) Math.floor(-dx * sin + dy * cos + height / 2.0);
                        if (sourceX >= 0 && sourceX < width && sourceY >= 0 && sourceY < height
                                && frame[sourceX][sourceY] != EMPTY) {
                            values[count++] = frame[sourceX][sourceY];
                        }
                    }
                }
                rotated[x][y] = winningValue(values, count, samples * samples);
            }
        }
        return rotated;
    }

    /** Strongest value covering at least a quarter of a cell, or empty if none does. */
    private static int winningValue(int[] values, int count, int total) {
        int best = EMPTY;
        for (int i = 0; i < count; i++) {
            if (values[i] <= best) {
                continue;
            }
            int cover = 0;
            for (int j = 0; j < count; j++) {
                if (values[j] == values[i]) {
                    cover++;
                }
            }
            if (cover * 4 >= total) {
                best = values[i];
            }
        }
        if (best == EMPTY && count * 2 >= total) {
            best = values[0];
            for (int i = 1; i < count; i++) {
                best = Math.min(best, values[i]);
            }
        }
        return best;
    }

    /**
     * Turns a thin curve clockwise by the given degrees and centres it in a square big enough to
     * hold it in every direction. Every run of a row is drawn as its own segment, and runs of
     * consecutive rows are joined by their centres: each run to the nearest run of the next row,
     * and each run back to the nearest of the previous row when that lies at most one cell away,
     * which closes the splits of a wave without bridging its separate arms. Unlike
     * {@link #rotate}, nothing is filled between the ends of a row, because the inside of a
     * curve is not a solid body.
     *
     * @param frame   curve to turn, indexed x then y
     * @param degrees turn in degrees, clockwise on screen
     * @return a square frame big enough for the turned curve
     */
    static int[][] turnCurve(int[][] frame, int degrees) {
        int width = frame.length;
        int height = frame[0].length;
        int size = (int) Math.ceil((width + height) / Math.sqrt(2));
        double radians = Math.toRadians(degrees);
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        int[][] turned = new int[size][size];
        List<Run> previous = null;
        int previousY = 0;
        for (int y = 0; y < height; y++) {
            List<Run> runs = runsOfRow(frame, y);
            if (runs.isEmpty()) {
                continue;
            }
            for (Run run : runs) {
                int[] from = turn(run.start(), y, cos, sin, width, height, size);
                int[] to = turn(run.end(), y, cos, sin, width, height, size);
                drawLine(turned, from[0], from[1], to[0], to[1], run.intensity());
            }
            if (previous != null) {
                for (Run run : previous) {
                    Run next = nearest(runs, run.mid());
                    join(turned, run.mid(), previousY, next.mid(), y, run.intensity(),
                            cos, sin, width, height, size);
                }
                for (Run run : runs) {
                    Run back = nearest(previous, run.mid());
                    if (Math.abs(run.mid() - back.mid()) <= 1) {
                        join(turned, run.mid(), y, back.mid(), previousY, run.intensity(),
                                cos, sin, width, height, size);
                    }
                }
            }
            previous = runs;
            previousY = y;
        }
        return turned;
    }

    /** One run of cells of a row that share one intensity. */
    private record Run(int start, int end, int intensity) {
        double mid() {
            return (start + end) / 2.0;
        }
    }

    /** The runs of one row, left to right; empty cells separate them. */
    private static List<Run> runsOfRow(int[][] frame, int y) {
        List<Run> runs = new ArrayList<>();
        int x = 0;
        while (x < frame.length) {
            int intensity = frame[x][y];
            if (intensity == EMPTY) {
                x++;
                continue;
            }
            int start = x;
            while (x < frame.length && frame[x][y] == intensity) {
                x++;
            }
            runs.add(new Run(start, x - 1, intensity));
        }
        return runs;
    }

    /** The run whose centre lies closest to the given point. */
    private static Run nearest(List<Run> runs, double mid) {
        Run best = runs.get(0);
        for (Run run : runs) {
            if (Math.abs(run.mid() - mid) < Math.abs(best.mid() - mid)) {
                best = run;
            }
        }
        return best;
    }

    /** Draws the segment between the centres of two runs, turned like the rest. */
    private static void join(int[][] turned, double fromX, int fromY, double toX, int toY,
            int intensity, double cos, double sin, int width, int height, int size) {
        int[] from = turn(fromX, fromY, cos, sin, width, height, size);
        int[] to = turn(toX, toY, cos, sin, width, height, size);
        drawLine(turned, from[0], from[1], to[0], to[1], intensity);
    }

    /**
     * Turns the centre of a cell of the frame about the centre of the frame and answers the
     * cell of the square it lands on.
     *
     * <p>The matrix {@code x·cos - y·sin}, {@code x·sin + y·cos} is applied to the vector that
     * goes from the centre of the frame, {@code (width/2, height/2)}, to the cell, and the
     * result is measured again from the centre of the square, {@code (size/2, size/2)}.
     * Turning about the centre of a frame that is not square would push it out of a square of
     * its longest side; measuring from the centre of the square puts it back in the middle.
     *
     * <p>A cell counts by its centre, not by its index: cell {@code i} fills the span
     * {@code [i, i+1)}, so its centre is {@code i + 0.5}, and the middle of a frame twelve
     * cells tall is 6, where no index falls. Turning the index against {@code height/2} mixes
     * an index with a geometric centre, and then the row {@code y = 0} of a 5x12 frame lands on
     * 12: one past the end of a matrix that goes from 0 to 11, so the whole row is lost. That
     * is the reason for the half cell added here, and for {@link #cell} taking it back: the
     * turn goes from point to point, and the point that comes out is rounded down to the cell
     * that contains it.
     */
    private static int[] turn(double cellX, double cellY, double cos, double sin,
            int width, int height, int size) {
        double dx = cellX + 0.5 - width / 2.0;
        double dy = cellY + 0.5 - height / 2.0;
        return new int[] {
                cell(dx * cos - dy * sin + size / 2.0),
                cell(dx * sin + dy * cos + size / 2.0)
        };
    }

    /**
     * The cell that holds a point, rounded down.
     *
     * <p>A quarter turn does not give a cosine of zero but of some 6e-17, and a point that
     * should land on the border between two cells, on 4, comes out as 3.9999999999999996: cut
     * down it falls into the cell below, and a frame whose width leaves the turn on whole
     * cells loses a row. The tolerance takes it back where it belongs.
     */
    private static int cell(double point) {
        return (int) Math.floor(point + 1e-9);
    }

    /** Whether a cell of the frame is empty, counting outside the frame as empty. */
    private static boolean isEmpty(int[][] frame, int x, int y) {
        return x < 0 || x >= frame.length || y < 0 || y >= frame[0].length
                || frame[x][y] == EMPTY;
    }

    /** Draws a straight run of cells from one cell of the frame to another. */
    private static void drawLine(int[][] frame, int fromX, int fromY, int toX, int toY,
            int intensity) {
        int dx = Math.abs(toX - fromX);
        int dy = Math.abs(toY - fromY);
        int stepX = fromX < toX ? 1 : -1;
        int stepY = fromY < toY ? 1 : -1;
        int error = dx - dy;
        int x = fromX;
        int y = fromY;
        while (true) {
            if (x >= 0 && x < frame.length && y >= 0 && y < frame[0].length) {
                frame[x][y] = Math.max(frame[x][y], intensity);
            }
            if (x == toX && y == toY) {
                return;
            }
            int twiceError = 2 * error;
            if (twiceError > -dy) {
                error -= dy;
                x += stepX;
            }
            if (twiceError < dx) {
                error += dx;
                y += stepY;
            }
        }
    }
}