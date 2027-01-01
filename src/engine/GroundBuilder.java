package engine;

/**
 * Lays the ground of a world from a drawing made of text, as {@link SpriteBuilder} does with the
 * sprites. Here each character is a square of several cells, and says two things of them: their colour
 * in the background and their material. Both come from the same drawing, so what is seen is what is there.
 */
public final class GroundBuilder {
    /** What a character of the drawing stands for. */
    public record Tile(char mark, Palette color, Material material) {
    }

    private GroundBuilder() {
    }

    /**
     * Lays a drawing over the world, as large as it fits whole: the side of the square that each character
     * stands for comes from the size of the world. If some cells are left over, the drawing goes in the
     * middle and they are its border.
     *
     * @param drawing rows of characters, all of the same length
     * @param border  what there is around the drawing; its character can be in the drawing too
     * @param tiles   what each of the other characters means
     * @return where the squares are, for the games that need them
     */
    public static Ground lay(CellGrid cells, String[] drawing, Tile border, Tile... tiles) {
        int scale = Math.min(cells.columns() / drawing[0].length(), cells.rows() / drawing.length);
        if (scale == 0) {
            throw new IllegalArgumentException("The ground has " + drawing[0].length() + " x " + drawing.length
                    + " characters, and the world only " + cells.columns() + " x " + cells.rows() + " cells");
        }
        int width = drawing[0].length() * scale;
        int height = drawing.length * scale;
        int left = (cells.columns() - width) / 2;
        int top = (cells.rows() - height) / 2;
        for (String line : drawing) {
            if (line.length() != drawing[0].length()) {
                throw new IllegalArgumentException(
                        "Every row of the ground must be " + drawing[0].length() + " characters long");
            }
        }
        for (int row = 0; row < cells.rows(); row++) {
            for (int column = 0; column < cells.columns(); column++) {
                lay(cells, column, row, border);    // the drawing goes over it
            }
        }
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                char mark = drawing[y / scale].charAt(x / scale);
                lay(cells, left + x, top + y, mark == border.mark ? border : tileOf(mark, tiles));
            }
        }
        return new Ground(cells, left, top, scale, drawing[0].length(), drawing.length);
    }

    private static void lay(CellGrid cells, int column, int row, Tile tile) {
        cells.setBackground(column, row, tile.color.getIndex());
        cells.setMaterial(column, row, tile.material);
    }

    private static Tile tileOf(char mark, Tile[] tiles) {
        for (Tile tile : tiles) {
            if (tile.mark == mark) {
                return tile;
            }
        }
        throw new IllegalArgumentException("The ground has no tile for the character '" + mark + "'");
    }
}
