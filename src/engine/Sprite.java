package engine;

import java.util.EnumMap;
import java.util.Map;

/**
 * A picture the world can draw, made of frames and stored as bitmaps. A frame is one still of
 * its animation, as in a film. A bitmap is one stored grid of intensities, which says which
 * cells the picture covers and how strongly: a frame already turned to one direction.
 *
 * <p>The bitmaps of a direction are stored together, one per frame and in order, so the next
 * frame is always the next bitmap. Every direction has the same number of frames. A picture
 * that looks the same whichever way it faces marks no direction: all its bitmaps are frames.
 * A bitmap has no colour of its own: each frame has one, the same in every direction.
 *
 * <p>It never changes once built, so all the entities that look the same share one sprite. Where
 * it is, which way it faces and which frame it shows belong to the {@link Entity}.
 */
public final class Sprite {

    /**
     * Bitmaps as {@code bitmaps[bitmap][x][y]}. Every value is the intensity of one cell from
     * 0 (the picture leaves it alone) to 255 (the cell is painted with the whole colour).
     */
    private final int[][][] bitmaps;

    /** Colour of each frame of the animation, so there are as many frames as colours. */
    private final Palette[] colors;

    /** First bitmap of each direction: bitmap 0 for all of them until told otherwise. */
    private final Map<Direction, Integer> firstBitmapForDirection = new EnumMap<>(Direction.class);

    /**
     * @param bitmaps intensities of the picture, indexed bitmap, x, y
     * @param colors  colour of each frame
     */
    public Sprite(int[][][] bitmaps, Palette[] colors) {
        this.bitmaps = bitmaps;
        this.colors = colors;
        for (Direction direction : Direction.values()) {
            firstBitmapForDirection.put(direction, 0);
        }
    }

    /** Frames of the animation: one for a still picture. */
    public int frameCount() {
        return colors.length;
    }

    /** Marks the first bitmap of a direction; {@link #bitmapOf} counts from it from then on. */
    public void setFirstBitmapForDirection(Direction direction, int bitmap) {
        firstBitmapForDirection.put(direction, bitmap);
    }

    /** Bitmap that paints a frame of the animation in the given direction. */
    public int bitmapOf(Direction direction, int frame) {
        return firstBitmapForDirection.get(direction) + frame;
    }

    public int getWidth(int bitmap) {
        return bitmaps[bitmap].length;
    }

    public int getHeight(int bitmap) {
        return bitmaps[bitmap][0].length;
    }

    /**
     * Colour of a bitmap: that of its frame, which is the position of the bitmap in the group of
     * its direction, counted from the first.
     */
    public Palette colorOf(int bitmap) {
        return colors[bitmap % colors.length];
    }

    /** Intensity of one cell of one bitmap, between 0 and 255, as the picture was drawn. */
    public int getIntensity(int bitmap, int cellX, int cellY) {
        return bitmaps[bitmap][cellX][cellY];
    }
}
