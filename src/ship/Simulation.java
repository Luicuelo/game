package ship;

import java.util.List;
import java.util.function.BooleanSupplier;

import engine.CellGrid;
import engine.Direction;
import engine.Entity;
import engine.Keyboard;
import engine.Keyboard.Key;
import engine.Mouse;
import engine.Rules;
import engine.Sound;

import ship.Entities.Bullet;
import ship.Entities.Ship;
import ship.Entities.Target;

/**
 * The rules of this example: a ship flies and fires at some targets, which explode and appear somewhere else.
 * What the player does becomes what the ship wants, and here it is decided what happens when things
 * touch. How each thing looks, moves and sounds is in its own class: {@link Ship}, {@link Bullet} and
 * {@link Target}. W or UP thrusts, the mouse steers, or A and D or the arrows in keyboard mode, and the
 * mouse button or SPACE fires.
 */
final class Simulation implements Rules {
    private final CellGrid cells;
    private final Entities entities;
    private final Ship ship;
    private final List<Target> targets;
    private final Keyboard keyboard;
    private final Mouse mouse;
    /** Whether the player turns the ship with the keys instead of the mouse. */
    private final BooleanSupplier keyboardMode;
    /** In keyboard mode, where the keys want the ship to look, and the first tick when they can turn it again. */
    private Direction keyboardAim;
    private long nextTurnTick;

    Simulation(CellGrid cells, Sound sound, Keyboard keyboard, Mouse mouse, BooleanSupplier keyboardMode) {
        this.cells = cells;
        this.keyboard = keyboard;
        this.mouse = mouse;
        this.keyboardMode = keyboardMode;
        sound.stopAll();
        entities = new Entities(cells, sound);
        ship = entities.ship();
        targets = entities.targets(5);
        // A bullet reaches a target: the bullet is over, and the target explodes.
        Entity.onCollision(targets, ship.bullets, (target, bullet) -> {
            bullet.setState(Bullet.State.READY);
            target.setState(Target.State.EXPLODING);
        });
        // The ship runs into a target: only the target explodes.
        ship.onCollision(targets, target -> target.setState(Target.State.EXPLODING));
    }

    @Override
    public void step(long iterations) {
        if (keyboardMode.getAsBoolean()) {
            moveMouseWithKeys(iterations);
        } else {
            keyboardAim = null;
        }
        ship.thrust(keyboard.isDown(Key.UP) || keyboard.isDown(Key.W));
        if (mouse.isKnown()) {
            ship.aimAt(mouse.column(), mouse.row());
        }
        ship.step(iterations);
        for (Target target : targets) {
            target.step(iterations);
        }
        fire(iterations);
    }

    /** While the player fires, a bullet leaves towards the mouse each time the ship can. */
    private void fire(long iterations) {
        boolean firing = mouse.isDown() || keyboard.isDown(Key.SPACE);
        if (firing && ship.canFire(iterations)) {
            Bullet bullet = ship.fire(iterations);
            if (mouse.isKnown()) {
                bullet.pilot.aimAt(mouse.column(), mouse.row());
                bullet.pilot.turnAtOnce();
            }
        }
    }

    /**
     * The keyboard mode: D or RIGHT, and A or LEFT, move the mouse round the ship, one direction every five
     * ticks while held. The mouse is always far ahead of where the ship has to look.
     */
    private void moveMouseWithKeys(long iterations) {
        if (keyboardAim == null) {
            keyboardAim = ship.direction();    // the mode has just begun: it goes on as it is
        }
        boolean right = keyboard.isDown(Key.D) || keyboard.isDown(Key.RIGHT);
        boolean left = keyboard.isDown(Key.A) || keyboard.isDown(Key.LEFT);
        if ((right || left) && iterations >= nextTurnTick) {
            keyboardAim = right ? keyboardAim.rotate() : keyboardAim.antiRotate();
            nextTurnTick = iterations + 5;
        }
        // A cell past the edge of the world: going to it is going that way.
        int distance = cells.columns() + cells.rows();
        mouse.moveTo((int) Math.round(ship.column() + keyboardAim.dx() * distance),
                (int) Math.round(ship.row() + keyboardAim.dy() * distance));
    }

    /** Paints the whole picture into the grid: the entities over the background, and the images on top. */
    @Override
    public void paint() {
        entities.paint();
        cells.paint();    // mixes the layers: all that has been stamped until now
        paintImages();
    }

    /** The place to stamp images, over the picture already mixed: they have colours of their own. This game has none. */
    private void paintImages() {
    }
}
