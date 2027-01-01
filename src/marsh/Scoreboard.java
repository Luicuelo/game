package marsh;

import engine.CellGrid;
import engine.Counter;

import marsh.Entities.Tank;

/** The score of one tank, in its colour, painted over the wall above the marsh. */
final class Scoreboard {
    private final Tank tank;
    private final Counter counter;

    /** @param left column of the first digit */
    Scoreboard(CellGrid cells, Tank tank, int left) {
        this.tank = tank;
        counter = new Counter(cells, tank.color, 2, left, 3);
    }

    void paint() {
        counter.paint(tank.score);
    }
}
