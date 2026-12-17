package game;

import java.util.EnumMap;
import java.util.Map;

/**
 * A picture the world can draw: one or more frames, each frame a grid of intensities that says
 * which cells the picture covers and how strongly.
 *
 * <p>Its only state is which frame of the animation is current: where it is, which way it faces
 * and how faded it is belong to whoever uses it. A still picture is shared by every entity that
 * looks the same; an animation gets one instance per entity so that each one advances its own
 * frame.
 */
final class Sprite {

    /**
     * Frames as {@code frames[frame][x][y]}. Every value is the intensity of one cell from
     * 0 (the picture leaves it alone) to 255 (the cell is painted with the whole colour).
     */
    private final int[][][] frames;

    /** Colour each frame paints, in BGRA, chosen when the sprite was built. */
    private final byte[][] colors;

    /** Frame painted for each direction: all of them the first frame until told otherwise. */
    private final Map<Direction, Integer> framesForDirection = new EnumMap<>(Direction.class);

    /** Frames each direction has: one for a still picture, more for an animation. */
    private final int framesPerDirection;

    /** Frame of the animation painted among the ones of its direction, moving circularly. */
    private int currentFrame;

    /**
     * @param frames intensities of the picture, indexed frame, x, y
     * @param colors colour of each frame, in BGRA, one entry per frame
     */
    Sprite(int[][][] frames, byte[][] colors) {
        this.frames = frames;
        this.colors = colors;
        this.framesPerDirection = Math.max(1, frames.length / Direction.values().length);
        for (Direction direction : Direction.values()) {
            framesForDirection.put(direction, 0);
        }
    }

    /** Moves the animation to its next frame, going back to the first after the last one. */
    void nextFrame() {
        currentFrame = (currentFrame + 1) % framesPerDirection;
    }

    /** Associates the first frame of a direction; {@link #frameOf} answers it from then on. */
    void setFrameForDirection(Direction direction, int frame) {
        framesForDirection.put(direction, frame);
    }

    /** Frame that paints the given direction, with the current frame of the animation. */
    int frameOf(Direction direction) {
        return framesForDirection.get(direction) + currentFrame;
    }

    int getWidth(int frame) {
        return frames[frame].length;
    }

    int getHeight(int frame) {
        return frames[frame][0].length;
    }

    /** Colour this frame paints, in BGRA, as chosen when the sprite was built. */
    byte[] colorOf(int frame) {
        return colors[frame];
    }

    /** Intensity of one cell of one frame, between 0 and 255, as the picture was drawn. */
    int getIntensity(int frame, int cellX, int cellY) {
        return frames[frame][cellX][cellY];
    }
}