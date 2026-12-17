package game;

import java.util.Arrays;

import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;

/**
 * The picture of the world: a framebuffer of BGRA pixels, one block of {@code cellSize} by
 * {@code cellSize} pixels per cell, over a background layer of palette indices.
 *
 * <p>{@link #paint} writes the colour of every background cell into the framebuffer;
 * {@link #stamp} then draws sprites on top, each cell taking the colour already painted mixed
 * towards the colour of the sprite by the intensity of its frame. The colour of a cell is
 * worked out once, from the layers to the pixels, which is what the canvas shows.
 *
 * <p>The world is closed: right joins left and bottom joins top, so the frame of a sprite that
 * lies over an edge is painted on both sides.
 */
final class CellGrid {
    /** Highest intensity a cell is painted with. */
    static final int MAX_INTENSITY = 255;
    /** Bytes per pixel of the framebuffer: one BGRA entry, as the canvas wants them. */
    static final int BYTES_PER_PIXEL = 4;

    private final int width;
    private final int height;
    private final int cellSize;
    /** Pixels of the picture, one BGRA entry each, as the canvas wants them. */
    private final byte[] frameBuffer;
    /** Palette index of each cell of the background. */
    private final byte[][] background;
    /** Colour of the cell being written, kept to paint cells without allocating. */
    private final byte[] colorBuffer = new byte[BYTES_PER_PIXEL];

    /**
     * @param width    width of the picture in pixels
     * @param height   height of the picture in pixels
     * @param cellSize side of one cell in pixels
     */
    CellGrid(int width, int height, int cellSize) {
        if (width <= 0 || height <= 0 || cellSize <= 0
                || (long) width * height > Integer.MAX_VALUE / BYTES_PER_PIXEL) {
            throw new IllegalArgumentException("The picture needs a positive size and cell size");
        }
        this.width = width;
        this.height = height;
        this.cellSize = cellSize;
        // Rounding up includes the partial cells at the edges.
        int columns = 1 + (width - 1) / cellSize;
        int rows = 1 + (height - 1) / cellSize;
        background = new byte[rows][columns];
        frameBuffer = new byte[width * height * BYTES_PER_PIXEL];
    }

    int rows() {
        return background.length;
    }

    int columns() {
        return background[0].length;
    }

    /** The pixels to show, already painted by the last call to {@link #paint}. */
    byte[] frameBuffer() {
        return frameBuffer;
    }

    /** Palette index of one cell. */
    int index(int cellX, int cellY) {
        return background[cellY][cellX] & 0xFF;
    }

    /** Writes a palette index, wrapping over the edges of the closed world. */
    void set(int cellX, int cellY, int value) {
        background[wrap(cellY, rows())][wrap(cellX, columns())] = (byte) value;
    }

    /** Refills the whole background with one index. */
    void fill(int value) {
        for (byte[] row : background) {
            Arrays.fill(row, (byte) value);
        }
    }

    /**
     * Paints the background layer into the framebuffer, one cell at a time: the colour of the
     * cell is worked out once and written into every pixel row of its block. Sprites are
     * stamped on top afterwards, before the picture is shown.
     */
    void paint() {
        for (int cellY = 0; cellY < rows(); cellY++) {
            for (int cellX = 0; cellX < columns(); cellX++) {
                writeBlock(cellX, cellY, Palette.MATRIX[background[cellY][cellX] & 0xFF]);
            }
        }
    }

    /**
     * Writes one frame of a sprite in the colour chosen for that frame when the
     * sprite was built, with the whole intensity.
     *
     * @param sprite picture to stamp
     * @param frame  frame of the sprite to paint
     * @param left   column of the grid where the first column of the frame falls
     * @param top    row of the grid where the first row of the frame falls
     * @param fade   share of the intensity kept, from 0 (invisible) to {@link #MAX_INTENSITY}
     */
    void stamp(Sprite sprite, int frame, int left, int top, int fade) {
        stamp(sprite, frame, left, top, sprite.colorOf(frame), fade);
    }

    /**
     * Writes the colour and the intensity of one frame of a sprite over the cells its square
     * covers, over the edges of the closed world as well: the part of a frame that falls past
     * the right edge is painted on the left one, and the part past the bottom edge on the top
     * one, so a sprite ends up whole however close to an edge it lies.
     *
     * @param sprite picture to stamp
     * @param frame  frame of the sprite to paint
     * @param left   column of the grid where the first column of the frame falls
     * @param top    row of the grid where the first row of the frame falls
     * @param color  colour the sprite paints, in BGRA
     * @param fade   share of the intensity kept, from 0 (invisible) to {@link #MAX_INTENSITY}
     */
    void stamp(Sprite sprite, int frame, int left, int top, byte[] color, int fade) {
        for (int row = 0; row < sprite.getHeight(frame); row++) {
            int cellY = wrap(top + row, rows());
            for (int column = 0; column < sprite.getWidth(frame); column++) {
                int intensity = sprite.getIntensity(frame, column, row) * fade / MAX_INTENSITY;
                if (intensity == 0) {
                    continue;
                }
                int cellX = wrap(left + column, columns());
                writeBlock(cellX, cellY, fadeTowards(cellX, cellY, color, intensity));
            }
        }
    }

    /**
     * Writes an image over the cells its pixels cover, one pixel per cell, over the
     * edges of the closed world as well. A fully transparent pixel leaves the cell
     * alone; a semi-transparent one mixes its colour into the colour already painted,
     * by its alpha; an opaque one replaces it.
     *
     * @param image picture to stamp, read pixel by pixel
     * @param left  column of the grid where the first column of the image falls
     * @param top   row of the grid where the first row of the image falls
     */
    void stampImage(Image image, int left, int top) {
        PixelReader reader = image.getPixelReader();
        int imageWidth = (int) image.getWidth();
        int imageHeight = (int) image.getHeight();
        byte[] color = new byte[BYTES_PER_PIXEL];
        for (int row = 0; row < imageHeight; row++) {
            int cellY = wrap(top + row, rows());
            for (int column = 0; column < imageWidth; column++) {
                int argb = reader.getArgb(column, row);
                int alpha = argb >>> 24;
                if (alpha == 0) {
                    continue;
                }
                color[0] = (byte) (argb & 0xFF);          // blue
                color[1] = (byte) ((argb >> 8) & 0xFF);   // green
                color[2] = (byte) ((argb >> 16) & 0xFF);  // red
                color[3] = (byte) 0xFF;
                int cellX = wrap(left + column, columns());
                if (alpha == 0xFF) {
                    writeBlock(cellX, cellY, color);
                } else {
                    int position = (cellY * width + cellX) * cellSize * BYTES_PER_PIXEL;
                    writeBlock(cellX, cellY, mix(frameBuffer, position, color, alpha));
                }
            }
        }
    }

    /**
     * Wraps a row or a column of the closed world: the one past the last is the first, and the
     * one before the first is the last.
     */
    private static int wrap(int cell, int size) {
        int wrapped = cell % size;
        return wrapped < 0 ? wrapped + size : wrapped;
    }

    /**
     * Colour of one cell of a sprite: the colour already painted for the cell plus the share
     * of the distance to the colour of the sprite that the intensity still covers.
     */
    private byte[] fadeTowards(int cellX, int cellY, byte[] color, int intensity) {
        int position = (cellY * width + cellX) * cellSize * BYTES_PER_PIXEL;
        return mix(frameBuffer, position, color, intensity);
    }

    /**
     * {@code start + (color - start) * intensity / MAX_INTENSITY}: how far the cell travels from
     * the colour it has to the colour being painted over it. The array returned is reused by the
     * next call, so neither the palette nor the picture is ever written to.
     *
     * @param start     bytes to mix from, in BGRA: the pixel already painted
     * @param offset    first byte of {@code start} to read
     * @param color     colour being painted, in BGRA
     * @param intensity part of the distance covered, between 0 and {@link #MAX_INTENSITY}
     */
    private byte[] mix(byte[] start, int offset, byte[] color, int intensity) {
        for (int channel = 0; channel < 3; channel++) {
            int from = start[offset + channel] & 0xFF;
            int distance = (color[channel] & 0xFF) - from;
            colorBuffer[channel] = (byte) (from + distance * intensity / MAX_INTENSITY);
        }
        colorBuffer[3] = (byte) 0xFF;    // the alpha is always opaque, nothing is transparent
        return colorBuffer;
    }

    /**
     * Expands one cell into the framebuffer as a solid block of its colour, clipping the block
     * at the edges of the picture. The alpha travels with the colour, so the picture remains
     * opaque.
     */
    private void writeBlock(int cellX, int cellY, byte[] color) {
        int startY = cellY * cellSize;
        int cellHeight = Math.min(cellSize, height - startY);
        int startX = cellX * cellSize;
        int blockPixels = Math.min(cellSize, width - startX) * BYTES_PER_PIXEL;
        for (int y = 0; y < cellHeight; y++) {
            int position = ((startY + y) * width + startX) * BYTES_PER_PIXEL;
            int end = position + blockPixels;
            while (position < end) {
                frameBuffer[position++] = color[0];
                frameBuffer[position++] = color[1];
                frameBuffer[position++] = color[2];
                frameBuffer[position++] = color[3];
            }
        }
    }
}