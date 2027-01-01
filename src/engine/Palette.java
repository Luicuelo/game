package engine;

import java.util.Arrays;

/**
 * Named colours of the world, each one at the index of its place in the enum. They are the familiar
 * named colours (red, lime, dark goldenrod...), written here as packed RGB so that the engine carries
 * no dependency on the graphics toolkit: the rules and the picture share this table, and only the
 * renderer needs JavaFX. The bytes of each entry are the same ones the named JavaFX colours give, except
 * DARKBROWN, which JavaFX does not have.
 */
public enum Palette {
    /** Index 0: what an empty grid shows. */
    BACKGROUND(0x000000),
    RED(0xFF0000),
    BLUE(0x0000FF),
    LIME(0x00FF00),
    YELLOW(0xFFFF00),
    WHITE(0xFFFFFF),
    BLACK(0x000000),
    ORANGE(0xFFA500),
    SADDLEBROWN(0x8B4513),
    DARKRED(0x8B0000),
    LIGHTCORAL(0xF08080),
    DARKGREEN(0x006400),
    LIGHTGREEN(0x90EE90),
    DARKBLUE(0x00008B),
    LIGHTSKYBLUE(0x87CEFA),
    DARKORANGE(0xFF8C00),
    DARKGOLDENROD(0xB8860B),
    LIGHTYELLOW(0xFFFFE0),
    TAN(0xD2B48C),
    PURPLE(0x800080),
    PLUM(0xDDA0DD),
    PINK(0xFFC0CB),
    MAGENTA(0xFF00FF),
    SLATEBLUE(0x6A5ACD),
    DARKGRAY(0xA9A9A9),
    DARKBROWN(0x3B2414);

    /**
     * Colours addressed by their index, which is their place in the enum. The array is kept because an
     * index is a byte, from 0 to 255, and most values name no colour: they answer BACKGROUND without a
     * bounds check. {@code values()} would also work, but it copies the whole array on every call, and
     * this is asked for each cell of each picture.
     */
    private static final Palette[] BY_INDEX = new Palette[256];

    static {
        Arrays.fill(BY_INDEX, BACKGROUND);
        for (Palette color : values()) {
            BY_INDEX[color.ordinal()] = color;
        }
    }

    /** The colour as BGRA bytes. */
    private final byte[] bytes;

    Palette(int rgb) {
        this.bytes = new byte[CellGrid.BYTES_PER_COLOR];
        bytes[0] = (byte) (rgb & 0xFF);          // blue
        bytes[1] = (byte) ((rgb >> 8) & 0xFF);   // green
        bytes[2] = (byte) ((rgb >> 16) & 0xFF);  // red
        bytes[3] = (byte) 0xFF;                  // the alpha is always opaque
    }

    /** The colour an index names; indices without a name give the background. */
    public static Palette of(int index) {
        return BY_INDEX[index & 0xFF];
    }

    /** Index of the colour: its place in the enum, 0, 1, 2... */
    public int getIndex() {
        return ordinal();
    }

    /** The four BGRA bytes of the colour. */
    public byte[] getBytes() {
        return bytes;
    }
}
