package snake;

import java.util.Random;

import engine.CellGrid;
import engine.EntityPilot.Square;
import engine.Material;
import engine.Palette;
import engine.Shapes;

/**
 * The field where the snake lives: as many whole squares as fit in the world, and a wall around them that takes
 * the cells left over. It is the one that knows where the squares are.
 */
final class Field {
    /** Cells of the wall at least. Above it is twice as thick, for the scoreboard. */
    private static final int WALL = 15;

    private final int squareSide;
    private final int squaresAcross;
    private final int squaresDown;
    /** The cell of the corner of the first square: where the wall ends. */
    private final int left;
    private final int top;
    private final Random random = new Random();

    Field(CellGrid cells, int squareSide) {
        this.squareSide = squareSide;
        squaresAcross = (cells.columns() - 2 * WALL) / squareSide;
        squaresDown = (cells.rows() - 3 * WALL) / squareSide;
        if (squaresAcross < 3 || squaresDown < 3) {
            throw new IllegalArgumentException("The world is too small for the snake");
        }
        int width = squaresAcross * squareSide;
        int height = squaresDown * squareSide;
        left = (cells.columns() - width) / 2;
        top = (cells.rows() - height) * 2 / 3;
        // Two columns from top to bottom, and two rows from side to side.
        wall(cells, 0, 0, left, cells.rows());
        wall(cells, left + width, 0, cells.columns() - left - width, cells.rows());
        wall(cells, 0, 0, cells.columns(), top);
        wall(cells, 0, top + height, cells.columns(), cells.rows() - top - height);
    }

    private static void wall(CellGrid cells, int column, int row, int width, int height) {
        Shapes.fillRect(cells, column, row, width, height, Palette.DARKBROWN, Material.WALL);
    }

    /** The square in the middle of the field. */
    Square middle() {
        return square(squaresAcross / 2, squaresDown / 2);
    }

    /** Any square of the field. */
    Square randomLocation() {
        return square(random.nextInt(squaresAcross), random.nextInt(squaresDown));
    }

    /** The centre of a square, counting from 0 from the corner of the field. */
    private Square square(int across, int down) {
        return new Square(left + across * squareSide + squareSide / 2, top + down * squareSide + squareSide / 2);
    }
}
