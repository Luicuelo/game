package game;

import java.util.EnumSet;
import java.util.Set;

import javafx.scene.input.KeyCode;

/**
 * Replaceable example: a ship walks horizontally across the closed world and
 * shows its flame while a thrust key is held. The pictures are built at start
 * by {@link SpriteBuilder}; the {@link Model} of the ship holds them, knows
 * which bitmap and where each one goes, and here only the keys and the walk are
 * decided. Above it an invader walks to the right for ever.
 */
final class Simulation {
    /** Ticks the ship waits between one step and the next. */
    private static final int TICKS_PER_MOVE = 5;
    /** Loudness of the thruster hiss while a thrust key burns. */
    private static final double THRUST_NOISE_VOLUME = 0.5;
    /** Index of the flame among the sprites of the ship model. */
    private static final int FLAME = 1;
    /**
     * Cells from the hull's anchor to the flame's anchor when facing north, in cells of
     * the hull's drawing: the flame hangs one hull below it.
     */
    private static final int FLAME_DISTANCE = 13;
    /**
     * Cells of a bitmap per cell of a drawing: one leaves every sprite at the size of its own
     * text drawing, two doubles them all, each in proportion to its drawing.
     */
    private static final int SCALE = 1;
    /** Kind of the invader on show: the horned one. */
    private static final int INVADER_KIND = 0;
    /** Ticks the invader waits between one step and the next. */
    private static final int INVADER_TICKS_PER_STEP = 10;
    /** Cells the invader advances in one step. */
    private static final int INVADER_STEP = 4 * SCALE;

    private final Sprite hull;
    private final Sprite flame;
    private final Model ship;
    private final Model invader;
    private final Sound sound;
    private final Set<KeyCode> keys = EnumSet.noneOf(KeyCode.class);
    /** Ticks since the last step of the invader. */
    private int invaderTicks;
    private int mouseColumn;
    private int mouseRow;
    private boolean mouseKnown;
    /** Credit towards the next step; thrusting earns it twice as fast. */
    private int moveCredit;

    Simulation(Sound sound) {
        this.sound = sound;
        hull = SpriteBuilder.hull(SCALE);
        flame = SpriteBuilder.flame(SCALE);
        ship = new Model(
                new Sprite[] {hull, flame},
                new int[][] {{0, 0}, {0, FLAME_DISTANCE * SCALE}});
        ship.face(Direction.E);
        invader = new Model(
                new Sprite[] {SpriteBuilder.invader(INVADER_KIND, SCALE)},
                new int[][] {{0, 0}});
    }

    void initialize(CellGrid cells) {
        cells.fill(Palette.BACKGROUND.getIndex());
        sound.stopNoise();
        ship.place(0, cells.rows() / 2);
        invader.place(0, cells.rows() / 6);
    }

    void step(CellGrid cells, long iterations) {
        stepInvader(cells);
        // The hiss is a state re-asserted every tick, so releasing the key, a
        // pause or a reset resynchronise it without extra events.
        boolean thrusting = thrusting();
        ship.show(FLAME, thrusting);
        // The ship follows the mouse: it aims at it and turns one eighth per tick.
        if (mouseKnown) {
            ship.aimAt(mouseColumn, mouseRow);
        }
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
        Direction direction = ship.direction();
        if (ship.move(direction.dx(), direction.dy(), cells)) {
            sound.play("drop.wav");    // the ship crossed an edge of the closed world
        }
    }

    /**
     * The invader advances to the right and changes frame at every step; past the right edge it
     * comes back in on the left.
     */
    private void stepInvader(CellGrid cells) {
        invaderTicks++;
        if (invaderTicks < INVADER_TICKS_PER_STEP) {
            return;
        }
        invaderTicks = 0;
        invader.move(INVADER_STEP, 0, cells);
        invader.step();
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

    /** Paints the models over the background the grid has just painted. */
    void paint(CellGrid cells) {
        invader.paint(cells);
        ship.paint(cells);
    }
}