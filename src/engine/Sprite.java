package engine;

/**
 * A picture the world can draw, made of frames and stored as bitmaps. A frame is one still of
 * its animation, as in a film. A bitmap is one stored grid of intensities, which says which
 * cells the picture covers and how strongly: a frame already turned to one direction.
 *
 * <p>The bitmaps of a direction are stored together, one per frame and in order, so the next
 * frame is always the next bitmap. Every direction has the same number of frames, and
 * {@link Directions} says how many directions there are: with one, all the bitmaps are frames.
 * A bitmap has no colour of its own: each frame has one, the same in every direction.
 *
 * <p>It never changes once built, so all the entities that look the same share one sprite. Where
 * it is, which way it faces and which frame it shows belong to the {@link Entity}.
 */
public final class Sprite {
    /** How many directions a sprite has bitmaps for, clockwise from north. */
    public enum Directions {
        /** The same whichever way it faces. */
        ONE(1),
        /** North, east, south and west. */
        FOUR(4),
        /** Those four and the diagonals. */
        EIGHT(8),
        /** All those of {@link Direction}. */
        SIXTEEN(16);

        final int count;

        Directions(int count) {
            this.count = count;
        }
    }

    /**
     * Bitmaps as {@code bitmaps[bitmap][x][y]}. Every value is the intensity of one cell from
     * 0 (the picture leaves it alone) to 255 (the cell is painted with the whole colour).
     */
    private final int[][][] bitmaps;

    /** Colour of each frame of the animation, so there are as many frames as colours. */
    private final Palette[] colors;

    /** The directions it has bitmaps for: they say how the bitmaps are grouped. */
    private final Directions directions;

    /**
     * @param bitmaps    intensities of the picture, indexed bitmap, x, y: all the frames of the first
     *                   direction, then all those of the next one...
     * @param directions directions the bitmaps are for
     * @param colors     colour of each frame
     */
    public Sprite(int[][][] bitmaps, Directions directions, Palette[] colors) {
        if (bitmaps.length != directions.count * colors.length) {
            throw new IllegalArgumentException(directions.count + " directions with " + colors.length
                    + " frames, one per colour, need " + directions.count * colors.length
                    + " bitmaps, not " + bitmaps.length);
        }
        this.bitmaps = bitmaps;
        this.directions = directions;
        this.colors = colors;
    }

    /** Frames of the animation: one for a still picture. */
    public int frameCount() {
        return colors.length;
    }

    /**
     * Bitmap that paints a frame of the animation in the given direction, any of the sixteen. One
     * without bitmaps of its own takes those of the previous one clockwise: with eight, NNE looks like N.
     */
    public int bitmapOf(Direction direction, int frame) {
        int group = direction.ordinal() * directions.count / Directions.SIXTEEN.count;
        return group * frameCount() + frame;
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
