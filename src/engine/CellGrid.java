package engine;

/**
 * The picture of the world, one colour per cell, made from layers of palette indices: the
 * background, and the sprites stamped over it. It knows nothing of the pixels of the screen.
 *
 * <p>{@link #stamp} writes sprites into the stamped layer, one palette index and one intensity
 * per cell; {@link #paint} then mixes the background and that layer into the picture, cell by
 * cell, each cell taking the colour of the background mixed towards the colour of the sprite by
 * its intensity, and leaves the stamped layer empty for the next picture.
 *
 * <p>Each cell also has a {@link Material}, which is not seen: it is there for the entities, that look at
 * what they have ahead.
 *
 * <p>Which edges are joined is chosen when the world is made: see {@link Wrap}. The bitmap of a sprite that
 * lies over a joined edge is painted on both sides; what falls past any other edge is not painted.
 */
public final class CellGrid {
    /** The edges of the world that are joined: what leaves by one comes back in by the opposite one. */
    public enum Wrap {
        /** None: the four edges are walls. */
        NONE,
        /** East and west, right with left; the top and the bottom are walls. */
        EW,
        /** All: right with left, and top with bottom. */
        ALL
    }

    /** Highest intensity a cell is painted with. */
    public static final int MAX_INTENSITY = 255;
    /** Bytes of a colour: blue, green, red and alpha. */
    public static final int BYTES_PER_COLOR = 4;

    private final int rows;
    private final int columns;
    private final Wrap wrap;

    // background + cells × intensities ──paint()──▶ picture ──WorldRenderer.show()──▶ canvas
    /**
     * Colour of each cell, row after row, once the layers are mixed: the final result the grid hands
     * to {@link WorldRenderer}. It is already in the format of the canvas (BGRA, one opaque colour of
     * {@link #BYTES_PER_COLOR} bytes per cell), so the renderer dumps it straight onto it.
     */
    private final byte[] picture;
    /** Palette index of each cell of the background. */
    private final byte[][] background;
    /** Index of the {@link Material} of each cell. */
    private final byte[][] materials;
    /** Palette index of the sprite stamped on each cell, until the next paint. */
    private final byte[][] cells;
    /** Share of the stamped colour mixed over the background, from 0 (none) to 255. */
    private final byte[][] intensities;
    /** Colour of the cell being written, kept to paint cells without allocating. */
    private final byte[] colorBuffer = new byte[BYTES_PER_COLOR];

    /**
     * @param rows    rows of cells
     * @param columns columns of cells
     * @param wrap    which of its edges are joined
     */
    public CellGrid(int rows, int columns, Wrap wrap) {
        if (rows <= 0 || columns <= 0) {
            throw new IllegalArgumentException("The world needs at least one cell");
        }
        if ((long) rows * columns > Integer.MAX_VALUE / BYTES_PER_COLOR) {
            throw new IllegalArgumentException("The world is too large: its picture does not fit in one array");
        }
        this.rows = rows;
        this.columns = columns;
        this.wrap = wrap;
        background = new byte[rows][columns];
        materials = new byte[rows][columns];
        cells = new byte[rows][columns];
        intensities = new byte[rows][columns];
        picture = new byte[rows * columns * BYTES_PER_COLOR];
    }

    // The grid and its picture.

    public int rows() {
        return rows;
    }

    public int columns() {
        return columns;
    }

    /** The colours to show, one per cell, row after row, as the last call to {@link #paint} left them. */
    public byte[] picture() {
        return picture;
    }

    // Background and materials: what the world is made of.

    /** Writes a palette index in the background: past a joined edge comes the opposite one, and past any other, nothing. */
    public void setBackground(int cellX, int cellY, int value) {
        int column = wrapColumn(cellX);
        int row = wrapRow(cellY);
        if (hasCell(column, row)) {
            background[row][column] = (byte) value;
        }
    }

    /** Changes the material of a cell: past a joined edge comes the opposite one, and past any other, nothing. */
    public void setMaterial(int cellX, int cellY, Material material) {
        int column = wrapColumn(cellX);
        int row = wrapRow(cellY);
        if (hasCell(column, row)) {
            materials[row][column] = (byte) material.getIndex();
        }
    }

    /**
     * The material of a cell: past a joined edge comes the opposite one, and a cell outside the world, past
     * any other edge, is WALL.
     */
    public Material materialAt(int cellX, int cellY) {
        int column = wrapColumn(cellX);
        int row = wrapRow(cellY);
        return hasCell(column, row) ? Material.of(materials[row][column]) : Material.WALL;
    }

    /**
     * Moves the whole background, with its materials: what leaves the world is lost, and what comes from outside is empty.
     * It goes over the cells from the side they move to, so that each one is copied before another
     * is written on it.
     */
    public void scrollBackground(int columnsRight, int rowsDown) {
        for (int i = 0; i < rows; i++) {
            int y = rowsDown > 0 ? rows - 1 - i : i;
            for (int j = 0; j < columns; j++) {
                int x = columnsRight > 0 ? columns - 1 - j : j;
                boolean comesFromWorld = hasCell(x - columnsRight, y - rowsDown);
                background[y][x] = comesFromWorld ? background[y - rowsDown][x - columnsRight] : 0;
                materials[y][x] = comesFromWorld ? materials[y - rowsDown][x - columnsRight] : 0;
            }
        }
    }

    // The picture: mixing the layers, and stamping sprites and single cells into them.

    /**
     * Mixes the layers into the picture, one cell at a time: the colour of the cell is the
     * background, mixed towards the colour stamped over it by its intensity. The stamped layer is
     * left empty for the next picture.
     */
    public void paint() {
        for (int cellY = 0; cellY < rows(); cellY++) {
            for (int cellX = 0; cellX < columns(); cellX++) {
                byte[] backgroundColor = Palette.of(background[cellY][cellX]).getBytes();
                int intensity = intensities[cellY][cellX] & 0xFF;
                byte[] color = intensity == 0
                        ? backgroundColor
                        : mix(backgroundColor, 0, Palette.of(cells[cellY][cellX]).getBytes(), intensity);
                setPicture(cellX, cellY, color);
                intensities[cellY][cellX] = 0;
            }
        }
    }

    /**
     * Writes the colour and the intensity of one bitmap of a sprite into the stamped layer, over
     * the cells its square covers. The part of a bitmap that falls past a joined edge is stamped
     * on the opposite one; the part past any other edge is not stamped.
     * Where a cell already holds a stronger point, it keeps its colour and takes the
     * intensity halfway between both; a point as strong as the one there or stronger replaces it.
     *
     * @param sprite picture to stamp
     * @param bitmap bitmap of the sprite to paint; its frame gives the colour
     * @param left   column of the grid where the first column of the bitmap falls
     * @param top    row of the grid where the first row of the bitmap falls
     * @param fade   share of the intensity kept, from 0 (invisible) to {@link #MAX_INTENSITY}
     */
    public void stamp(Sprite sprite, int bitmap, int left, int top, int fade) {
        Palette color = sprite.colorOf(bitmap);
        for (int row = 0; row < sprite.getHeight(bitmap); row++) {
            int cellY = wrapRow(top + row);
            for (int column = 0; column < sprite.getWidth(bitmap); column++) {
                int cellX = wrapColumn(left + column);
                int intensity = sprite.getIntensity(bitmap, column, row) * fade / MAX_INTENSITY;
                if (intensity > 0 && hasCell(cellX, cellY)) {
                    int current = intensities[cellY][cellX] & 0xFF;
                    if (intensity >= current) {
                        cells[cellY][cellX] = (byte) color.getIndex();
                        intensities[cellY][cellX] = (byte) intensity;
                    } else {
                        intensities[cellY][cellX] = (byte) ((current + intensity) / 2);
                    }
                }
            }
        }
    }

    /**
     * Paints one colour over one cell of the picture, mixed by the intensity: 0 leaves the cell alone
     * and {@link #MAX_INTENSITY} covers it. It goes after {@link #paint}, which would erase it.
     * Past a joined edge comes the opposite one, and past any other, nothing.
     */
    public void stampPixel(int cellX, int cellY, byte[] color, int intensity) {
        int column = wrapColumn(cellX);
        int row = wrapRow(cellY);
        if (hasCell(column, row)) {
            setPicture(column, row, mix(picture, position(column, row), color, intensity));
        }
    }

    // The edges of the world: joined or walls, and how far one cell is from another.

    /** Whether a cell is in the world, without going round it. */
    public boolean hasCell(int column, int row) {
        return column >= 0 && column < columns() && row >= 0 && row < rows();
    }

    /** Whether right joins left. */
    public boolean joinsSides() {
        return wrap != Wrap.NONE;
    }

    /** Whether the top joins the bottom. */
    public boolean joinsTopAndBottom() {
        return wrap == Wrap.ALL;
    }

    /** If the sides are joined, the column past the last is the first, and the one before the first is the last. */
    public int wrapColumn(int column) {
        return joinsSides() ? Math.floorMod(column, columns()) : column;
    }

    /** The same with the rows, if the top and the bottom are joined. */
    public int wrapRow(int row) {
        return joinsTopAndBottom() ? Math.floorMod(row, rows()) : row;
    }

    /** How many columns to move to go from one to another, negative to the left: from 0 to 2, two. It goes by the shorter way round if the sides are joined. */
    public int columnOffset(int from, int to) {
        return joinsSides() ? shortWay(from, to, columns()) : to - from;
    }

    /** The same with the rows, negative upwards: the shorter way round if the top and the bottom are joined. */
    public int rowOffset(int from, int to) {
        return joinsTopAndBottom() ? shortWay(from, to, rows()) : to - from;
    }

    /** Cells from one place to another by the shorter way round: the first and the last are next to each other. */
    private static int shortWay(int from, int to, int size) {
        return Math.floorMod(to - from + size / 2, size) - size / 2;
    }

    // Colours: how far one colour goes towards another.

    /**
     * {@code colorFrom + (colorToMix - colorFrom) * intensity / MAX_INTENSITY}: how far the cell
     * travels from the colour it has to the colour being painted over it. The array returned is
     * reused by the next call, so neither the palette nor the picture is ever written to.
     *
     * @param colorFrom  the colour already painted, in BGRA
     * @param offset     first byte of {@code colorFrom} to read
     * @param colorToMix the colour being painted over it, in BGRA
     * @param intensity  part of the distance covered, between 0 and {@link #MAX_INTENSITY}
     */
    private byte[] mix(byte[] colorFrom, int offset, byte[] colorToMix, int intensity) {
        for (int channel = 0; channel < 3; channel++) {
            int from = colorFrom[offset + channel] & 0xFF;
            int distance = (colorToMix[channel] & 0xFF) - from;
            colorBuffer[channel] = (byte) (from + distance * intensity / MAX_INTENSITY);
        }
        colorBuffer[3] = (byte) 0xFF;    // the alpha is always opaque, nothing is transparent
        return colorBuffer;
    }

    /** Writes the colour of one cell in the picture. */
    private void setPicture(int cellX, int cellY, byte[] color) {
        System.arraycopy(color, 0, picture, position(cellX, cellY), BYTES_PER_COLOR);
    }

    /** Where the colour of a cell starts in the picture. */
    private int position(int cellX, int cellY) {
        return (cellY * columns + cellX) * BYTES_PER_COLOR;
    }
}