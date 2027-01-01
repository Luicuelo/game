package engine;

import java.util.ArrayList;
import java.util.List;

/**
 * The ground of a world as {@link GroundBuilder} has laid it: where its squares are, one for each character of
 * the drawing. What they are made of is in the {@link CellGrid}.
 */
public final class Ground {
    /** The centre of a square, in cells of the world. */
    public record Square(int column, int row) {
    }

    private final CellGrid cells;
    /** The cell of the corner of the first square. */
    private final int left;
    private final int top;
    private final int squareSide;
    private final int squaresAcross;
    private final int squaresDown;

    Ground(CellGrid cells, int left, int top, int squareSide, int squaresAcross, int squaresDown) {
        this.cells = cells;
        this.left = left;
        this.top = top;
        this.squareSide = squareSide;
        this.squaresAcross = squaresAcross;
        this.squaresDown = squaresDown;
    }

    /** Cells of the side of a square, for {@link EntityPilot#moveBySquares}. */
    public int squareSide() {
        return squareSide;
    }

    /** The square of a character of the drawing, counting from 0. */
    public Square square(int across, int down) {
        return new Square(left + across * squareSide + squareSide / 2, top + down * squareSide + squareSide / 2);
    }

    /** All the squares made of a material, row after row. */
    public List<Square> squaresOf(Material material) {
        List<Square> squares = new ArrayList<>();
        for (int down = 0; down < squaresDown; down++) {
            for (int across = 0; across < squaresAcross; across++) {
                Square square = square(across, down);
                if (cells.materialAt(square.column(), square.row()) == material) {
                    squares.add(square);
                }
            }
        }
        return squares;
    }
}
