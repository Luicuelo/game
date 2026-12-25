package game;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import javafx.scene.input.KeyCode;

import game.Sound.Instrument;
import game.Sound.Note;
import game.Sound.Tune;

/**
 * Replaceable example: a ship walks horizontally across the closed world and
 * shows its flame while a thrust key is held. The pictures are built at start
 * by {@link SpriteBuilder}; the {@link Model} of the ship holds them, knows
 * which bitmap and where each one goes, and here only the keys and the walk are
 * decided. Above it an invader walks to the right for ever, until the ship runs into it.
 */
final class Simulation {
    /**
     * Cells of a bitmap per cell of a drawing: one leaves every sprite at the size of its own
     * text drawing, two doubles them all, each in proportion to its drawing.
     */
    private static final int SCALE = 2;
    /** Ticks between one move of the ship and the next with the thruster off. */
    private static final int TICKS_PER_MOVE = 5;
    /** The same with the thruster on, once it has reached its full speed. */
    private static final int TICKS_PER_MOVE_THRUSTING = 1;
    /** Ticks the ship takes to turn one eighth or to change speed: the higher, the heavier. */
    private static final int INERTIA = 6;
    /** Pitch of the hiss of the thruster: the higher, the sharper. */
    private static final double ENGINE_HZ = 1500;
    /** Index of the flame among the sprites of the ship model. */
    private static final int FLAME = 1;
    /**
     * Cells from the hull's anchor to the flame's anchor when facing north, in cells of
     * the hull's drawing: the flame hangs one hull below it.
     */
    private static final int FLAME_DISTANCE = 13;
    /** Kind of the invader on show: the horned one. */
    private static final int INVADER_KIND = 0;
    /** Ticks between one move of the invader and the next. */
    private static final int INVADER_TICKS_PER_MOVE = 10;
    /** Cells the invader advances in one move. */
    private static final int INVADER_CELLS_PER_MOVE = 4 * SCALE;
    /** Length of each note of the march: four frames of the arcade machine. */
    private static final int MARCH_NOTE_MS = 67;
    /** Pitch and length of the explosion: a low noise that dies away by itself. */
    private static final double EXPLOSION_HZ = 600;
    private static final int EXPLOSION_MS = 750;

    private final Sprite hull;
    private final Sprite flame;
    private final Model ship;
    private final Model invader;
    /** Every model that can collide. */
    private final List<Model> models;
    /** Whether the ship was already touching something in the previous tick. */
    private boolean crashed;
    private final Sound sound;
    private final Set<KeyCode> keys = EnumSet.noneOf(KeyCode.class);
    /**
     * The march of the invaders, one note per step. The notes are those of the 1978 arcade
     * machine, which was a little out of tune, put in tune and one octave lower.
     */
    private final Tune march = new Tune(Instrument.MARCH, MARCH_NOTE_MS,
            Note.D.hz(1), Note.C.hz(1), Note.B.hz(0), Note.A_SHARP.hz(0));
    private int mouseColumn;
    private int mouseRow;
    private boolean mouseKnown;

    Simulation(Sound sound) {
        this.sound = sound;
        hull = SpriteBuilder.hull(SCALE);
        flame = SpriteBuilder.flame(SCALE);
        ship = new Model(
                new Sprite[] {hull, flame},
                new int[][] {{0, 0}, {0, FLAME_DISTANCE * SCALE}},
                TICKS_PER_MOVE, 1, INERTIA);
        ship.face(Direction.E);
        ship.setSolid(FLAME, false);
        invader = new Model(
                new Sprite[] {SpriteBuilder.invader(INVADER_KIND, SCALE)},
                new int[][] {{0, 0}},
                INVADER_TICKS_PER_MOVE, INVADER_CELLS_PER_MOVE, 1);
        invader.face(Direction.E);
        models = List.of(ship, invader);
    }

    void initialize(CellGrid cells) {
        cells.fill(Palette.BACKGROUND.getIndex());
        sound.stopAll();
        ship.place(0, cells.rows() / 2);
        placeInvader(cells);
        crashed = false;
    }

    private void placeInvader(CellGrid cells) {
        invader.place(0, cells.rows() / 6);
    }

    void step(CellGrid cells, long iterations) {
        stepInvader(cells, iterations);
        stepShip(cells, iterations);
        checkCrash(cells);
    }

    /**
     * When the ship runs into the invader there is an explosion and the invader starts again on
     * the left. A crash lasts while they touch, so only its first tick counts.
     */
    private void checkCrash(CellGrid cells) {
        boolean touching = ship.collisions(models, cells).contains(invader);
        if (touching && !crashed) {
            sound.play(Instrument.EXPLOSION, EXPLOSION_HZ, EXPLOSION_MS);
            placeInvader(cells);
        }
        crashed = touching;
    }

    /** What the player does becomes what the ship wants; the ship gets there at its own pace. */
    private void stepShip(CellGrid cells, long iterations) {
        boolean thrusting = thrusting();
        ship.show(FLAME, thrusting);
        ship.setTargetTicksPerMove(thrusting ? TICKS_PER_MOVE_THRUSTING : TICKS_PER_MOVE);
        if (mouseKnown) {
            ship.aimAt(mouseColumn, mouseRow);
        }
        ship.step(cells, iterations);
        soundEngine(thrusting);
    }

    /**
     * The hiss is a state re-asserted every tick, so releasing the key, a pause or a reset
     * resynchronise it without extra events.
     */
    private void soundEngine(boolean thrusting) {
        if (thrusting) {
            sound.start(Instrument.ENGINE, ENGINE_HZ);
        } else {
            sound.stop(Instrument.ENGINE);
        }
    }

    /** Every time the invader moves, it sounds. */
    private void stepInvader(CellGrid cells, long iterations) {
        if (invader.step(cells, iterations)) {
            march.playNext(sound);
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

    /** Paints the models over the background the grid has just painted. */
    void paint(CellGrid cells) {
        invader.paint(cells);
        ship.paint(cells);
    }
}