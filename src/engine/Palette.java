package engine;

import java.util.Arrays;

/**
 * Named colours of the world, each one bound to a fixed index. They are the familiar
 * named colours (red, lime, dark goldenrod...), written here as packed RGB so that the engine carries
 * no dependency on the graphics toolkit: the rules and the picture share this table, and only the
 * renderer needs JavaFX. The bytes of each entry are the same ones the named JavaFX colours give, except
 * DARKBROWN, which JavaFX does not have.
 */
public enum Palette {
    /** Index 0: what an empty grid shows. */
    BACKGROUND(0, 0x000000),
    RED(1, 0xFF0000),
    BLUE(2, 0x0000FF),
    LIME(3, 0x00FF00),
    YELLOW(4, 0xFFFF00),
    WHITE(5, 0xFFFFFF),
    BLACK(6, 0x000000),
    ORANGE(7, 0xFFA500),
    SADDLEBROWN(8, 0x8B4513),
    DARKRED(9, 0x8B0000),
    LIGHTCORAL(10, 0xF08080),
    DARKGREEN(11, 0x006400),
    LIGHTGREEN(12, 0x90EE90),
    DARKBLUE(13, 0x00008B),
    LIGHTSKYBLUE(14, 0x87CEFA),
    DARKORANGE(15, 0xFF8C00),
    DARKGOLDENROD(16, 0xB8860B),
    LIGHTYELLOW(17, 0xFFFFE0),
    TAN(18, 0xD2B48C),
    PURPLE(19, 0x800080),
    PLUM(20, 0xDDA0DD),
    PINK(21, 0xFFC0CB),
    MAGENTA(22, 0xFF00FF),
    SLATEBLUE(23, 0x6A5ACD),
    DARKGRAY(24, 0xA9A9A9),
    DARKBROWN(25, 0x3B2414);

    /** Palette entries addressed by their index; unnamed indices point to the background. */
    private static final Palette[] BY_INDEX = new Palette[256];

    static {
        Arrays.fill(BY_INDEX, BACKGROUND);
        for (Palette color : values()) {
            BY_INDEX[color.index] = color;
        }
    }

    /** Index of the colour: 0, 1, 2... */
    private final int index;
    /** The colour as BGRA bytes. */
    private final byte[] bytes;

    Palette(int index, int rgb) {
        this.index = index;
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

    /** Index of the colour: 0, 1, 2... */
    public int getIndex() {
        return index;
    }

    /** The four BGRA bytes of the colour. */
    public byte[] getBytes() {
        return bytes;
    }
}