package game;

/**
 * Named colours of the world, each one bound to a fixed index of the matrix. They are the familiar
 * named colours (red, lime, dark goldenrod...), written here as packed RGB so that the engine carries
 * no dependency on the graphics toolkit: the model and the picture share this table, and only the
 * renderer needs JavaFX. The bytes of each entry are the same ones the named JavaFX colours give.
 */
enum Palette {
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
    PINK(21, 0xFFC0CB);

    /** The matrix the cells index: {@link CellGrid#BYTES_PER_PIXEL} bytes per entry. */
    static final byte[][] MATRIX = new byte[256][CellGrid.BYTES_PER_PIXEL];

    static {
        for (int index = 0; index < MATRIX.length; index++) {
            MATRIX[index] = BACKGROUND.bytes;   // unnamed indices show the background colour
        }
        for (Palette color : values()) {
            MATRIX[color.index] = color.bytes;
        }
    }

    /** Index of the colour in the matrix. */
    private final int index;
    /** The colour as BGRA bytes. */
    private final byte[] bytes;

    Palette(int index, int rgb) {
        this.index = index;
        this.bytes = new byte[CellGrid.BYTES_PER_PIXEL];
        bytes[0] = (byte) (rgb & 0xFF);          // blue
        bytes[1] = (byte) ((rgb >> 8) & 0xFF);   // green
        bytes[2] = (byte) ((rgb >> 16) & 0xFF);  // red
        bytes[3] = (byte) 0xFF;                  // the alpha is always opaque
    }

    /** Index of the colour in the matrix: 0, 1, 2... */
    int getIndex() {
        return index;
    }

    /** The four BGRA bytes of the colour. */
    byte[] getBytes() {
        return bytes;
    }
}