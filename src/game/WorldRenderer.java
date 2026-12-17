package game;

import java.nio.ByteBuffer;
import java.util.Objects;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.image.WritablePixelFormat;
import javafx.scene.input.KeyCode;

/**
 * Takes the picture the {@link CellGrid} paints and the sprites the {@link Simulation} stamps
 * and flushes them to the canvas in a single pass, so every picture shows the whole current
 * state. It also offers drawing primitives over the background layer of the grid.
 */
final class WorldRenderer {
    private static final WritablePixelFormat<ByteBuffer> PIXEL_FORMAT = PixelFormat.getByteBgraInstance();

    private final GraphicsContext graphics;
    private final int width;
    private final int height;
    private final int cellSize;
    private final WritableImage frameImage;
    private final PixelWriter pixelWriter;
    private final Sound sound;
    private CellGrid cells;
    private Simulation simulation;

    WorldRenderer(GraphicsContext graphics, int width, int height, int cellSize, Sound sound) {
        this.graphics = Objects.requireNonNull(graphics, "graphics");
        this.sound = Objects.requireNonNull(sound, "sound");
        if (width <= 0 || height <= 0 || cellSize <= 0
                || (long) width * height > Integer.MAX_VALUE / CellGrid.BYTES_PER_PIXEL) {
            throw new IllegalArgumentException("Invalid dimensions or cell size");
        }
        this.width = width;
        this.height = height;
        this.cellSize = cellSize;
        frameImage = new WritableImage(width, height);
        pixelWriter = frameImage.getPixelWriter();
        reset();
    }

    /**
     * One simulation iteration, without touching the screen.
     *
     * @param iterations ticks taken so far, passed to the model to time its behaviour
     */
    void step(long iterations) {
        simulation.step(cells, iterations);
    }

    /** One picture of the current state of the world. */
    void paint() {
        renderFrame();
    }

    /** Forwards a key press to the model, which decides what it means. */
    void keyPressed(KeyCode key) {
        simulation.keyPressed(key);
    }

    /** Forwards a key release to the model. */
    void keyReleased(KeyCode key) {
        simulation.keyReleased(key);
    }

    /** Forwards the mouse position, in canvas pixels, to the model as cells. */
    void mouseMoved(double x, double y) {
        simulation.mouseMoved((int) (x / cellSize), (int) (y / cellSize));
    }

    /** Throws the world away and starts the simulation over from the beginning. */
    void reset() {
        cells = new CellGrid(width, height, cellSize);
        simulation = new Simulation(sound);
        simulation.initialize(cells);
        renderFrame();
    }

    /** Paints one cell with the given palette index. */
    void drawPoint(int cellX, int cellY, int value) {
        requirePaletteValue(value);
        cells.set(cellX, cellY, value);
    }

    /**
     * Traces a line between two cells with Bresenham's algorithm, over the edges of the
     * closed world as well.
     */
    void drawLine(int x0, int y0, int x1, int y1, int value) {
        requirePaletteValue(value);
        int dx = Math.abs(x1 - x0);
        int dy = Math.abs(y1 - y0);
        int stepX = (x0 < x1) ? 1 : -1;
        int stepY = (y0 < y1) ? 1 : -1;
        int error = dx - dy;

        int x = x0;
        int y = y0;
        while (true) {
            cells.set(x, y, value);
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
    void drawRect(int cellX, int cellY, int rectWidth, int rectHeight, int value) {
        requirePositiveExtent(rectWidth, "Width");
        requirePositiveExtent(rectHeight, "Height");
        int right = cellX + rectWidth - 1;
        int bottom = cellY + rectHeight - 1;
        drawLine(cellX, cellY, right, cellY, value);
        drawLine(cellX, cellY, cellX, bottom, value);
        drawLine(cellX, bottom, right, bottom, value);
        drawLine(right, cellY, right, bottom, value);
    }

    /** Fills a whole rectangle. */
    void fillRect(int cellX, int cellY, int rectWidth, int rectHeight, int value) {
        requirePaletteValue(value);
        requirePositiveExtent(rectWidth, "Width");
        requirePositiveExtent(rectHeight, "Height");
        int right = cellX + rectWidth - 1;
        for (int row = cellY; row < cellY + rectHeight; row++) {
            fillSpan(cellX, right, row, value);
        }
    }

    /** Draws the outline of a circle with the midpoint algorithm. */
    void drawCircle(int centerX, int centerY, int radius, int value) {
        requirePaletteValue(value);
        requireRadius(radius);
        int x = radius;
        int y = 0;
        int error = 1 - radius;
        while (x >= y) {
            cells.set(centerX + x, centerY + y, value);
            cells.set(centerX + y, centerY + x, value);
            cells.set(centerX - y, centerY + x, value);
            cells.set(centerX - x, centerY + y, value);
            cells.set(centerX - x, centerY - y, value);
            cells.set(centerX - y, centerY - x, value);
            cells.set(centerX + y, centerY - x, value);
            cells.set(centerX + x, centerY - y, value);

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
    void fillCircle(int centerX, int centerY, int radius, int value) {
        requirePaletteValue(value);
        requireRadius(radius);
        int x = radius;
        int y = 0;
        int error = 1 - radius;
        while (x >= y) {
            fillSpan(centerX - x, centerX + x, centerY + y, value);
            fillSpan(centerX - x, centerX + x, centerY - y, value);
            fillSpan(centerX - y, centerX + y, centerY + x, value);
            fillSpan(centerX - y, centerX + y, centerY - x, value);

            y++;
            if (error < 0) {
                error += 2 * y + 1;
            } else {
                x--;
                error += 2 * (y - x) + 1;
            }
        }
    }

    /** Fills one row between two columns, over the edges of the closed world as well. */
    private void fillSpan(int startX, int endX, int cellY, int value) {
        for (int column = startX; column <= endX; column++) {
            cells.set(column, cellY, value);
        }
    }

    private void requirePaletteValue(int value) {
        if (value < 0 || value >= Palette.MATRIX.length) {
            throw new IllegalArgumentException(
                    "Palette index must be between 0 and " + (Palette.MATRIX.length - 1));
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

    private void renderFrame() {
        cells.paint();
        simulation.paint(cells);
        pixelWriter.setPixels(0, 0, width, height, PIXEL_FORMAT, cells.frameBuffer(), 0,
                width * CellGrid.BYTES_PER_PIXEL);
        present();
    }

    /** Shows the image on the canvas: it is opaque and covers it whole, so nothing needs clearing. */
    private void present() {
        graphics.drawImage(frameImage, 0, 0);
    }
}