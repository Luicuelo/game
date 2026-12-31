package marsh;

import engine.CellGrid;
import engine.Direction;
import engine.Sprite;
import engine.SpriteBuilder;

import marsh.Entities.Tank;

/** The score of one tank, in its colour, painted over the wall above the marsh. */
final class Scoreboard {
    private final CellGrid cells;
    private final Tank tank;
    /** Column of the first digit. */
    private final int left;
    private final Sprite digits;

    Scoreboard(CellGrid cells, Tank tank, int left) {
        this.cells = cells;
        this.tank = tank;
        this.left = left;
        digits = SpriteBuilder.digits(tank.color, 2);
    }

    void paint() {
        paintDigit(tank.score / 10 % 10, left);
        paintDigit(tank.score % 10, left + 12);
    }

    private void paintDigit(int digit, int column) {
        cells.stamp(digits, digits.bitmapOf(Direction.N, digit), column, 3, CellGrid.MAX_INTENSITY);
    }
}
