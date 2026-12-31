package marsh;

import java.util.List;

import engine.CellGrid;
import engine.Ground;
import engine.Ground.Tile;
import engine.Keyboard;
import engine.Keyboard.Key;
import engine.Material;
import engine.Palette;
import engine.Rules;
import engine.Sound;

import marsh.Entities.Shell;
import marsh.Entities.Tank;

/**
 * The rules of this example: two tanks fight in a marsh with ruins and ponds. Here it is decided what
 * happens when things meet; how they look, move and sound is in {@link Entities}.
 * The left tank is driven with A, D and W and fires with SPACE; the right one, with the arrows and CONTROL.
 */
final class Simulation implements Rules {
    private final CellGrid cells;
    private final Entities entities;
    private final Tank left;
    private final Tank right;
    private final List<Tank> tanks;
    private final List<Scoreboard> scoreboards;
    private final Keyboard keyboard;

    Simulation(CellGrid cells, Sound sound, Keyboard keyboard) {
        this.cells = cells;
        this.keyboard = keyboard;
        sound.stopAll();
        Ground.lay(cells, Drawings.MARSH,
                new Tile(' ', Palette.DARKGREEN, Material.NONE),
                new Tile('#', Palette.SADDLEBROWN, Material.WALL),
                new Tile('~', Palette.SLATEBLUE, Material.WATER));
        entities = new Entities(cells, sound);
        tanks = entities.tanks();
        left = tanks.get(0);
        right = tanks.get(1);
        scoreboards = List.of(
                new Scoreboard(cells, left, cells.columns() / 4),
                new Scoreboard(cells, right, cells.columns() * 3 / 4));
        setRules(left, right);
        setRules(right, left);
    }

    /** What happens to a tank and to its shell. They are the same for both tanks. */
    private void setRules(Tank tank, Tank enemy) {
        Shell shell = tank.shell;
        // Walls stop the tank, and water slows it down. On the shore it touches both the grass and the water:
        // the rules go in order, so the last one, the water, wins.
        tank.onMaterial(Material.WALL, tank::stay);
        tank.onMaterial(Material.NONE, tank::goNormal);
        tank.onMaterial(Material.WATER, tank::goSlow);
        // The tanks do not go through each other.
        tank.onAhead(List.of(enemy), ahead -> tank.stay());
        // The shell bounces off the walls. It has no rule for water, so it flies over it.
        shell.onMaterial(Material.WALL, () -> shell.bounce(Material.WALL));
        // The shell reaches the enemy: it explodes, and the tank scores.
        shell.onCollision(List.of(enemy), hit -> {
            shell.setState(Shell.State.READY);
            hit.setState(Tank.State.EXPLODING);
            tank.score++;
        });
    }

    @Override
    public void step(long iterations) {
        drive(left, Key.A, Key.D, Key.W, Key.SPACE);
        drive(right, Key.LEFT, Key.RIGHT, Key.UP, Key.CONTROL);
        for (Tank tank : tanks) {
            tank.step(iterations);
            tank.shell.step(iterations);
        }
        // Once an explosion has been seen, both start again.
        if (left.state() == Tank.State.GONE || right.state() == Tank.State.GONE) {
            tanks.forEach(Tank::startRound);
        }
    }

    /** A tank does what its keys say, while it is whole. */
    private void drive(Tank tank, Key turnLeft, Key turnRight, Key forward, Key fire) {
        if (!tank.isWhole()) {
            return;
        }
        if (keyboard.isDown(turnRight)) {
            tank.pilot.turnRight();
        } else if (keyboard.isDown(turnLeft)) {
            tank.pilot.turnLeft();
        }
        tank.drive(keyboard.isDown(forward));
        if (keyboard.isDown(fire)) {
            tank.fire();
        }
    }

    /** Paints the whole picture into the grid: the entities and the scores over the background. */
    @Override
    public void paint() {
        entities.paint();
        scoreboards.forEach(Scoreboard::paint);
        cells.paint();    // mixes the layers: all that has been stamped until now
    }
}
