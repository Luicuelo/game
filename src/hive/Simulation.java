package hive;

import java.util.List;

import engine.CellGrid;
import engine.Counter;
import engine.GameOver;
import engine.Ground;
import engine.Ground.Tile;
import engine.Keyboard;
import engine.Keyboard.Key;
import engine.Material;
import engine.Palette;
import engine.Rules;
import engine.Sound;

import hive.Entities.Ball;
import hive.Entities.Comb;
import hive.Entities.Leaf;

/**
 * The rules of this example: a ball takes a hive apart, comb by comb, and a leaf floating on a pond keeps it
 * out of the water. How each thing looks, moves and sounds is in {@link Entities}.
 * The left and right arrows, or A and D, move the leaf, and SPACE throws the ball.
 */
final class Simulation implements Rules {
    private final CellGrid cells;
    private final Entities entities;
    private final Leaf leaf;
    private final Ball ball;
    private final List<Comb> combs;
    private final GameOver gameOver;
    private final Counter scoreCounter;
    private final Counter livesCounter;
    private final Keyboard keyboard;
    private int score;
    private int lives = 3;

    Simulation(CellGrid cells, Sound sound, Keyboard keyboard) {
        this.cells = cells;
        this.keyboard = keyboard;
        sound.stopAll();
        Ground.lay(cells, Drawings.GARDEN,
                new Tile(' ', Palette.DARKBLUE, Material.NONE),
                new Tile('#', Palette.SADDLEBROWN, Material.WALL),
                new Tile('~', Palette.SLATEBLUE, Material.WATER));
        scoreCounter = new Counter(cells, Palette.WHITE, 4, 20, 3);
        livesCounter = new Counter(cells, Palette.LIGHTGREEN, 1, cells.columns() - 30, 3);
        entities = new Entities(cells, sound);
        leaf = entities.leaf();
        ball = entities.ball(leaf);
        combs = entities.combs();
        gameOver = entities.gameOver();
        // The walls stop the leaf.
        leaf.onMaterial(Material.WALL, leaf::stay);
        // The ball bounces off the walls, and if it falls into the water it costs a life.
        ball.onMaterial(Material.WALL, () -> ball.bounce(Material.WALL));
        ball.onMaterial(Material.WATER, () -> {
            lives--;
            ball.setState(Ball.State.WAITING);
        });
        // The ball bounces off a comb, and breaks it.
        ball.onAhead(combs, comb -> {
            ball.bounce(comb);
            comb.setState(Comb.State.BROKEN);
            score += 10;
        });
        // The leaf sends the ball up again.
        ball.onAhead(List.of(leaf), ball::leaveFrom);
    }

    @Override
    public void step(long iterations) {
        gameOver.step(iterations);
        if (lives == 0) {
            gameOver.show();
            return;
        }
        leaf.drive(keyboard.isDown(Key.LEFT) || keyboard.isDown(Key.A),
                keyboard.isDown(Key.RIGHT) || keyboard.isDown(Key.D));
        if (keyboard.isDown(Key.SPACE)) {
            ball.setState(Ball.State.FLYING);
        }
        leaf.step(iterations);
        ball.step(iterations);
        // Without a comb left, there comes another hive.
        if (combs.stream().allMatch(comb -> comb.state() == Comb.State.BROKEN)) {
            combs.forEach(comb -> comb.setState(Comb.State.WHOLE));
            ball.setState(Ball.State.WAITING);
        }
    }

    /** Paints the whole picture into the grid: the entities and the numbers over the background. */
    @Override
    public void paint() {
        scoreCounter.paint(score);
        livesCounter.paint(lives);
        entities.paint();
        cells.paint();    // mixes the layers: all that has been stamped until now
    }
}
