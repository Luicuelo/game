package engine;

/**
 * Points, lines, rectangles and circles on the ground of a world: each cell takes a colour in the background of the
 * {@link CellGrid} and a material, so what is seen is what is there. For a ground drawn as text, see {@link GroundBuilder}.
 */
public final class Shapes {
    private Shapes() {
    }

    /** Gives one cell its colour and its material. */
    public static void drawPoint(CellGrid cells, int cellX, int cellY, Palette color, Material material) {
        cells.setBackground(cellX, cellY, color.getIndex());
        cells.setMaterial(cellX, cellY, material);
    }

    /**
     * Traces a line between two cells with Bresenham's algorithm, with the
     * edges of {@link CellGrid}.
     */
    public static void drawLine(CellGrid cells, int x0, int y0, int x1, int y1, Palette color, Material material) {
        int dx = Math.abs(x1 - x0);
        int dy = Math.abs(y1 - y0);
        int stepX = (x0 < x1) ? 1 : -1;
        int stepY = (y0 < y1) ? 1 : -1;
        int error = dx - dy;

        int x = x0;
        int y = y0;
        while (true) {
            drawPoint(cells, x, y, color, material);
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
    public static void drawRect(CellGrid cells, int cellX, int cellY, int rectWidth, int rectHeight, Palette color, Material material) {
        requirePositiveExtent(rectWidth, "Width");
        requirePositiveExtent(rectHeight, "Height");
        int right = cellX + rectWidth - 1;
        int bottom = cellY + rectHeight - 1;
        drawLine(cells, cellX, cellY, right, cellY, color, material);
        drawLine(cells, cellX, cellY, cellX, bottom, color, material);
        drawLine(cells, cellX, bottom, right, bottom, color, material);
        drawLine(cells, right, cellY, right, bottom, color, material);
    }

    /** Fills a whole rectangle. */
    public static void fillRect(CellGrid cells, int cellX, int cellY, int rectWidth, int rectHeight, Palette color, Material material) {
        requirePositiveExtent(rectWidth, "Width");
        requirePositiveExtent(rectHeight, "Height");
        int right = cellX + rectWidth - 1;
        for (int row = cellY; row < cellY + rectHeight; row++) {
            fillSpan(cells, cellX, right, row, color, material);
        }
    }

    /** Draws the outline of a circle with the midpoint algorithm. */
    public static void drawCircle(CellGrid cells, int centerX, int centerY, int radius, Palette color, Material material) {
        requireRadius(radius);
        int x = radius;
        int y = 0;
        int error = 1 - radius;
        while (x >= y) {
            drawPoint(cells, centerX + x, centerY + y, color, material);
            drawPoint(cells, centerX + y, centerY + x, color, material);
            drawPoint(cells, centerX - y, centerY + x, color, material);
            drawPoint(cells, centerX - x, centerY + y, color, material);
            drawPoint(cells, centerX - x, centerY - y, color, material);
            drawPoint(cells, centerX - y, centerY - x, color, material);
            drawPoint(cells, centerX + y, centerY - x, color, material);
            drawPoint(cells, centerX + x, centerY - y, color, material);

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
    public static void fillCircle(CellGrid cells, int centerX, int centerY, int radius, Palette color, Material material) {
        requireRadius(radius);
        int x = radius;
        int y = 0;
        int error = 1 - radius;
        while (x >= y) {
            fillSpan(cells, centerX - x, centerX + x, centerY + y, color, material);
            fillSpan(cells, centerX - x, centerX + x, centerY - y, color, material);
            fillSpan(cells, centerX - y, centerX + y, centerY + x, color, material);
            fillSpan(cells, centerX - y, centerX + y, centerY - x, color, material);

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
    private static void fillSpan(CellGrid cells, int startX, int endX, int cellY, Palette color, Material material) {
        for (int column = startX; column <= endX; column++) {
            drawPoint(cells, column, cellY, color, material);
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
