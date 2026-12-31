package snake;

import engine.CellGrid;
import engine.Direction;
import engine.Palette;
import engine.Sprite;
import engine.SpriteBuilder;

/**
 * What the player needs to know, painted over the board: the score on the left and the lives in the
 * middle. It uses sprites without an {@link Entity}, because nothing here moves, turns or collides:
 * they are stamped straight onto the grid.
 */
final class Scoreboard {
    /** Cells from the edges of the world. */
    private static final int MARGIN = 4;
    /** Cells from one life to the next. */
    private static final int LIFE_WIDTH = 16;

    private final CellGrid cells;
    private final Sprite digits = SpriteBuilder.digits(Palette.WHITE, 2);
    /** The head itself, at the size of its drawing. */
    private final Sprite life = Sprites.head(1);

    Scoreboard(CellGrid cells) {
        this.cells = cells;
    }

    void paint(int score, int lives) {
        paintNumber(score);
        int livesLeft = (cells.columns() - lives * LIFE_WIDTH) / 2;
        for (int i = 0; i < lives; i++) {
            stamp(life, life.bitmapOf(Direction.S, 0), livesLeft + i * LIFE_WIDTH);    // looking at the player
        }
    }

    /** From the last digit to the first: the remainder of dividing by ten is the last one. */
    private void paintNumber(int number) {
        int rest = number;
        for (int i = 3; i >= 0; i--) {    // four digits, with zeros on the left
            stamp(digits, digits.bitmapOf(Direction.N, rest % 10), MARGIN + i * 12);
            rest /= 10;
        }
    }

    private void stamp(Sprite sprite, int bitmap, int left) {
        cells.stamp(sprite, bitmap, left, MARGIN, CellGrid.MAX_INTENSITY);
    }
}
