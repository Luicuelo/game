package game;

import java.util.List;

import game.Entities.Bullet;
import game.Entities.Ship;
import game.Entities.Target;
import game.Keyboard.Key;

/**
 * The rules of the game, to be replaced when building another one. This example is the smallest that
 * uses every part: a ship flies and fires at some targets, which explode and appear somewhere else.
 * What the player does becomes what the ship wants, and here it is decided what happens when things
 * touch. How each thing looks, moves and sounds is in its own class: {@link Ship}, {@link Bullet} and
 * {@link Target}. W or UP thrusts, the mouse steers, and its button or SPACE fires.
 */
final class Simulation {
    private final CellGrid cells;
    private final Entities entities;
    private final Ship ship;
    private final List<Target> targets;
    private final Keyboard keyboard;
    private final Mouse mouse;

    Simulation(CellGrid cells, Sound sound, Keyboard keyboard, Mouse mouse) {
        this.cells = cells;
        this.keyboard = keyboard;
        this.mouse = mouse;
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

    void step(long iterations) {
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

    /** Where the ship looks. */
    Direction shipDirection() {
        return ship.direction();
    }

    /**
     * A cell very far from the ship in a direction, past the edge of the world: going to it is going that way.
     *
     * @return the column and the row, in that order
     */
    int[] farCell(Direction direction) {
        int distance = cells.columns() + cells.rows();
        return new int[] {(int) Math.round(ship.column() + direction.dx() * distance),
                (int) Math.round(ship.row() + direction.dy() * distance)};
    }

    /** Paints the whole picture into the grid: the entities over the background, and the images on top. */
    void paint() {
        entities.paint();
        cells.paint();    // mixes the layers: all that has been stamped until now
        paintImages();
    }

    /** The place to stamp images, over the picture already mixed: they have colours of their own. This game has none. */
    private void paintImages() {
    }
}
