package snake;

import engine.CellGrid;
import engine.Counter;
import engine.Direction;
import engine.Palette;
import engine.Sprite;

/**
 * What the player needs to know, painted above the field: the score on the left and the lives in the
 * middle. It uses sprites without an {@link Entity}, because nothing here moves, turns or collides:
 * they are stamped straight onto the grid.
 */
final class Scoreboard {
    /** Cells from the edges of the world. */
    private static final int MARGIN = 4;
    /** Cells from one life to the next. */
    private static final int LIFE_WIDTH = 16;

    private final CellGrid cells;
    private final Counter counter;
    /** The head itself, at the size of its drawing. */
    private final Sprite life = Sprites.head(1);

    Scoreboard(CellGrid cells) {
        this.cells = cells;
        counter = new Counter(cells, Palette.WHITE, 4, MARGIN, MARGIN);
    }

    void paint(int score, int lives) {
        counter.paint(score);
        int livesLeft = (cells.columns() - lives * LIFE_WIDTH) / 2;
        for (int i = 0; i < lives; i++) {
            cells.stamp(life, life.bitmapOf(Direction.S, 0),    // looking at the player
                    livesLeft + i * LIFE_WIDTH, MARGIN, CellGrid.MAX_INTENSITY);
        }
    }
}
