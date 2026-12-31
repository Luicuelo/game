package engine;

import java.net.URL;

import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;

/**
 * Loads images from the classpath and derives new ones from them: mirrors, quarter turns and
 * copies of a region.
 *
 * <p>A file that cannot be loaded answers {@code null} instead of throwing, so a missing image
 * never stops the game. The operations are plain loops over the pixels: they return a new image and
 * leave the source untouched.
 */
public final class Images {

    private Images() {
        // Static procedures only.
    }

    /**
     * Loads an image from the classpath.
     *
     * @param path absolute path inside the classpath, extension included
     * @return the image, or {@code null} when it cannot be loaded
     */
    public static Image load(String path) {
        try {
            URL resource = Images.class.getResource(path);
            if (resource != null) {
                return new Image(resource.toExternalForm());
            }
            System.err.println("Warning: image not found on the classpath: " + path);
        } catch (RuntimeException e) {
            System.err.println("Warning: could not load image " + path + ": " + e.getMessage());
        }
        return null;
    }

    /**
     * Mirrors an image across the vertical axis, so left and right are swapped:
     * the pixel at {@code (x, y)} ends up at {@code (width - 1 - x, y)}.
     *
     * @param source image to mirror
     * @return a new image, same size, mirrored left to right
     */
    public static Image mirrorHorizontally(Image source) {
        int width = (int) source.getWidth();
        int height = (int) source.getHeight();
        PixelReader reader = source.getPixelReader();
        WritableImage mirrored = new WritableImage(width, height);
        PixelWriter writer = mirrored.getPixelWriter();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                writer.setArgb(width - 1 - x, y, reader.getArgb(x, y));
            }
        }
        return mirrored;
    }

    /**
     * Mirrors an image across the horizontal axis, so top and bottom are
     * swapped: the pixel at {@code (x, y)} ends up at
     * {@code (x, height - 1 - y)}.
     *
     * @param source image to mirror
     * @return a new image, same size, mirrored top to bottom
     */
    public static Image mirrorVertically(Image source) {
        int width = (int) source.getWidth();
        int height = (int) source.getHeight();
        PixelReader reader = source.getPixelReader();
        WritableImage mirrored = new WritableImage(width, height);
        PixelWriter writer = mirrored.getPixelWriter();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                writer.setArgb(x, height - 1 - y, reader.getArgb(x, y));
            }
        }
        return mirrored;
    }

    /**
     * Rotates an image clockwise by a whole number of quarter turns.
     *
     * <p>A quarter turn moves the pixel at {@code (x, y)} to
     * {@code (height - 1 - y, x)}, so width and height are exchanged; a half
     * turn and a three quarter turn are reached by repeating the step, which
     * keeps a single rotation routine to trust.</p>
     *
     * @param source       image to rotate
     * @param quarterTurns number of quarter turns clockwise; any integer works,
     *                     negative values turn counter-clockwise
     * @return a new image; the source itself when the turn is a multiple of four
     */
    public static Image rotateClockwise(Image source, int quarterTurns) {
        int turns = Math.floorMod(quarterTurns, 4);
        Image rotated = source;
        for (int i = 0; i < turns; i++) {
            rotated = rotateQuarterTurn(rotated);
        }
        return rotated;
    }

    /**
     * Copies a square region of an image into a new image.
     *
     * @param source source pixels
     * @param startX column of the left edge of the region
     * @param startY row of the top edge of the region
     * @param size   side of the square, in pixels
     * @return a new image holding the region
     * @throws IllegalArgumentException if the size is not positive
     */
    public static WritableImage copyRegion(PixelReader source, int startX, int startY, int size) {
        if (size <= 0) {
            throw new IllegalArgumentException("Region size must be positive, got " + size);
        }
        WritableImage region = new WritableImage(size, size);
        PixelWriter writer = region.getPixelWriter();
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                writer.setArgb(x, y, source.getArgb(startX + x, startY + y));
            }
        }
        return region;
    }

    private static Image rotateQuarterTurn(Image source) {
        int width = (int) source.getWidth();
        int height = (int) source.getHeight();
        PixelReader reader = source.getPixelReader();
        WritableImage rotated = new WritableImage(height, width);
        PixelWriter writer = rotated.getPixelWriter();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                writer.setArgb(height - 1 - y, x, reader.getArgb(x, y));
            }
        }
        return rotated;
    }

    /**
     * A picture loaded as a JavaFX image that stamps itself onto a {@link CellGrid}, one pixel per
     * cell. Keeping it outside the grid leaves the grid free of any dependency on the toolkit.
     */
    public static final class CellImage {
        private final Image image;

        /** @param image picture to stamp, read pixel by pixel */
        public CellImage(Image image) {
            this.image = image;
        }

        /**
         * Writes the image over the cells its pixels cover, one pixel per cell, with the same edges
         * as {@link CellGrid#stamp}. A fully transparent pixel leaves the cell alone; a
         * semi-transparent one mixes its colour into the colour already painted, by its alpha; an
         * opaque one replaces it. It goes after {@link CellGrid#paint}, which would erase it.
         *
         * @param cells the grid to stamp on
         * @param left  column of the grid where the first column of the image falls
         * @param top   row of the grid where the first row of the image falls
         */
        public void stamp(CellGrid cells, int left, int top) {
            PixelReader reader = image.getPixelReader();
            int imageWidth = (int) image.getWidth();
            int imageHeight = (int) image.getHeight();
            byte[] color = new byte[CellGrid.BYTES_PER_COLOR];
            for (int row = 0; row < imageHeight; row++) {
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
                    cells.stampPixel(left + column, top + row, color, alpha);
                }
            }
        }
    }
}
