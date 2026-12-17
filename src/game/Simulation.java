package game;

import java.util.EnumSet;
import java.util.Set;

import javafx.scene.input.KeyCode;

/**
 * Replaceable example: a ship walks horizontally across the closed world and
 * shows its flame while a thrust key is held. The pictures are built at start
 * by {@link SpriteBuilder}; the {@link Model} of the ship holds them, knows
 * which frame and where each one goes, and here only the keys and the walk are
 * decided.
 */
final class Simulation {
    /** Ticks the ship waits between one step and the next. */
    private static final int TICKS_PER_MOVE = 5;
    /** Loudness of the thruster hiss while a thrust key burns. */
    private static final double THRUST_NOISE_VOLUME = 0.5;
    /** Index of the flame among the sprites of the ship model. */
    private static final int FLAME = 1;

    private final Sprite hull = SpriteBuilder.hull();
    private final Sprite flame = SpriteBuilder.flame();
    private final Model ship = new Model(
            new Sprite[] {hull, flame},
            new int[][] {{0, 0}, {0, hull.getWidth(0)}});
    private final Sound sound;
    private final Set<KeyCode> keys = EnumSet.noneOf(KeyCode.class);
    private int column;
    private int row;
    private int mouseColumn;
    private int mouseRow;
    private boolean mouseKnown;
    /** Credit towards the next step; thrusting earns it twice as fast. */
    private int moveCredit;

    Simulation(Sound sound) {
        this.sound = sound;
        ship.face(Direction.E);
    }

    void initialize(CellGrid cells) {
        cells.fill(Palette.BACKGROUND.getIndex());
        sound.stopNoise();
        column = 0;
        row = cells.rows() / 2;
        ship.place(column, row);
    }

    void step(CellGrid cells, long iterations) {
        // The hiss is a state re-asserted every tick, so releasing the key, a
        // pause or a reset resynchronise it without extra events.
        boolean thrusting = thrusting();
        ship.show(FLAME, thrusting);
        ship.step();
        if (thrusting) {
            sound.startNoise(THRUST_NOISE_VOLUME);
        } else {
            sound.stopNoise();
        }
        // One credit per tick, two while thrusting: the ship advances twice as fast.
        moveCredit += thrusting ? 2 : 1;
        if (moveCredit < TICKS_PER_MOVE) {
            return;
        }
        moveCredit -= TICKS_PER_MOVE;
        // The ship advances in the direction it faces, wrapping round the closed world.
        int nextColumn = column + ship.direction().dx();
        int nextRow = row + ship.direction().dy();
        boolean wrapped = nextColumn < 0 || nextColumn >= cells.columns()
                || nextRow < 0 || nextRow >= cells.rows();
        column = Math.floorMod(nextColumn, cells.columns());
        row = Math.floorMod(nextRow, cells.rows());
        ship.place(column, row);
        if (wrapped) {
            sound.play("drop.wav");    // the ship crossed an edge of the closed world
        }
    }

    /** Keys held down right now; the shell only forwards the events. */
    void keyPressed(KeyCode key) {
        keys.add(key);
    }

    void keyReleased(KeyCode key) {
        keys.remove(key);
    }

    private boolean thrusting() {
        return keys.contains(KeyCode.UP) || keys.contains(KeyCode.W);
    }

    /** Mouse position in cells; the shell only forwards the events. */
    void mouseMoved(int column, int row) {
        mouseColumn = column;
        mouseRow = row;
        mouseKnown = true;
    }

    /**
     * Paints the model over the background the grid has just painted. Every painting
     * first aims the ship at the mouse; the model then turns one step that way.
     */
    void paint(CellGrid cells) {
        if (mouseKnown) {
            ship.aimAt(mouseColumn, mouseRow);
        }
        ship.paint(cells);
    }
}