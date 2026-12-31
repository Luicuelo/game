package engine;

/**
 * Points, lines, rectangles and circles over the background of a {@link CellGrid}, in palette indices.
 * This game does not use them: they are here for the next one.
 */
public final class Shapes {
    private Shapes() {
    }

    /** Paints one cell with the given palette index. */
    public static void drawPoint(CellGrid cells, int cellX, int cellY, int value) {
        requirePaletteValue(value);
        cells.setBackground(cellX, cellY, value);
    }

    /**
     * Traces a line between two cells with Bresenham's algorithm, with the
     * edges of {@link CellGrid}.
     */
    public static void drawLine(CellGrid cells, int x0, int y0, int x1, int y1, int value) {
        requirePaletteValue(value);
        int dx = Math.abs(x1 - x0);
        int dy = Math.abs(y1 - y0);
        int stepX = (x0 < x1) ? 1 : -1;
        int stepY = (y0 < y1) ? 1 : -1;
        int error = dx - dy;

        int x = x0;
        int y = y0;
        while (true) {
            cells.setBackground(x, y, value);
            if (x == x1 && y == y1) {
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

    /**
     * Draws the outline of a rectangle.
     *
     * @param rectWidth  width in cells, greater than zero
     * @param rectHeight height in cells, greater than zero
     */
    public static void drawRect(CellGrid cells, int cellX, int cellY, int rectWidth, int rectHeight, int value) {
        requirePositiveExtent(rectWidth, "Width");
        requirePositiveExtent(rectHeight, "Height");
        int right = cellX + rectWidth - 1;
        int bottom = cellY + rectHeight - 1;
        drawLine(cells, cellX, cellY, right, cellY, value);
        drawLine(cells, cellX, cellY, cellX, bottom, value);
        drawLine(cells, cellX, bottom, right, bottom, value);
        drawLine(cells, right, cellY, right, bottom, value);
    }

    /** Fills a whole rectangle. */
    public static void fillRect(CellGrid cells, int cellX, int cellY, int rectWidth, int rectHeight, int value) {
        requirePaletteValue(value);
        requirePositiveExtent(rectWidth, "Width");
        requirePositiveExtent(rectHeight, "Height");
        int right = cellX + rectWidth - 1;
        for (int row = cellY; row < cellY + rectHeight; row++) {
            fillSpan(cells, cellX, right, row, value);
        }
    }

    /** Draws the outline of a circle with the midpoint algorithm. */
    public static void drawCircle(CellGrid cells, int centerX, int centerY, int radius, int value) {
        requirePaletteValue(value);
        requireRadius(radius);
        int x = radius;
        int y = 0;
        int error = 1 - radius;
        while (x >= y) {
            cells.setBackground(centerX + x, centerY + y, value);
            cells.setBackground(centerX + y, centerY + x, value);
            cells.setBackground(centerX - y, centerY + x, value);
            cells.setBackground(centerX - x, centerY + y, value);
            cells.setBackground(centerX - x, centerY - y, value);
            cells.setBackground(centerX - y, centerY - x, value);
            cells.setBackground(centerX + y, centerY - x, value);
            cells.setBackground(centerX + x, centerY - y, value);

            y++;
            if (error < 0) {
                error += 2 * y + 1;
            } else {
                x--;
                error += 2 * (y - x) + 1;
            }
        }
    }

    /** Fills a circle with horizontal spans. */
    public static void fillCircle(CellGrid cells, int centerX, int centerY, int radius, int value) {
        requirePaletteValue(value);
        requireRadius(radius);
        int x = radius;
        int y = 0;
        int error = 1 - radius;
        while (x >= y) {
            fillSpan(cells, centerX - x, centerX + x, centerY + y, value);
            fillSpan(cells, centerX - x, centerX + x, centerY - y, value);
            fillSpan(cells, centerX - y, centerX + y, centerY + x, value);
            fillSpan(cells, centerX - y, centerX + y, centerY - x, value);

            y++;
            if (error < 0) {
                error += 2 * y + 1;
            } else {
                x--;
                error += 2 * (y - x) + 1;
            }
        }
    }

    /** Fills one row between two columns, with the edges of {@link CellGrid}. */
    private static void fillSpan(CellGrid cells, int startX, int endX, int cellY, int value) {
        for (int column = startX; column <= endX; column++) {
            cells.setBackground(column, cellY, value);
        }
    }

    private static void requirePaletteValue(int value) {
        if (value < 0 || value > 0xFF) {
            throw new IllegalArgumentException("Palette index must be between 0 and 255");
        }
    }

    private static void requirePositiveExtent(int extent, String name) {
        if (extent <= 0) {
            throw new IllegalArgumentException(name + " must be greater than zero");
        }
    }

    private static void requireRadius(int radius) {
        if (radius < 0) {
            throw new IllegalArgumentException("Radius cannot be negative");
        }
    }
}
