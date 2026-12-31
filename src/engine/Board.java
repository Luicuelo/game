package engine;

import java.util.ArrayList;
import java.util.List;

/**
 * A board of squares over the world, for the games whose things go from square to square: a snake, a
 * maze. Each square is some cells wide, and an entity is in it when its anchor is in the centre.
 *
 * <p>It only knows where the squares are. Who turns, stops or waits in each centre is up to the
 * rules. Its edges are always walls, even in a world whose edges are joined.
 */
public final class Board {
    /** The centre of a square, in cells of the world. */
    public record Center(int column, int row) {
    }

    private final int side;
    private final int firstColumn;
    private final int firstRow;
    private final int columns;
    private final int rows;

    /**
     * As many whole squares as fit in the world from a corner on.
     *
     * @param side cells of the side of a square; odd, so that there is a cell in the centre
     * @param left columns of the world to the left of the board
     * @param top  rows of the world above the board: the place for a scoreboard
     */
    public Board(CellGrid cells, int side, int left, int top) {
        if (side <= 0 || side % 2 == 0) {
            throw new IllegalArgumentException("The side of a square must be odd, not " + side);
        }
        this.side = side;
        firstColumn = left + side / 2;
        firstRow = top + side / 2;
        columns = (cells.columns() - left) / side;
        rows = (cells.rows() - top) / side;
        if (columns <= 0 || rows <= 0) {
            throw new IllegalArgumentException("The world is too small: not one square fits in it");
        }
    }

    /** The centre of the square in the middle of the board. */
    public Center middle() {
        return center(columns / 2, rows / 2);
    }

    /** The centres of all the squares, row after row. */
    public List<Center> centers() {
        List<Center> centers = new ArrayList<>();
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                centers.add(center(column, row));
            }
        }
        return centers;
    }

    private Center center(int column, int row) {
        return new Center(firstColumn + column * side, firstRow + row * side);
    }

    /** Whether the entity is in the centre of a square, and not on its way to another. */
    public boolean isCentered(Entity entity) {
        return (entity.column() - firstColumn) % side == 0 && (entity.row() - firstRow) % side == 0;
    }

    /** Whether there is another square in front of an entity that is in a centre and faces north, east, south or west. */
    public boolean hasSquareAhead(Entity entity) {
        double column = entity.column() + entity.direction().dx() * side;
        double row = entity.row() + entity.direction().dy() * side;
        return column > firstColumn - 1 && column < firstColumn + (columns - 1) * side + 1
                && row > firstRow - 1 && row < firstRow + (rows - 1) * side + 1;
    }
}
