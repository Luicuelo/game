package snake;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import engine.CellGrid;
import engine.Direction;
import engine.GameOver;
import engine.Ground;
import engine.Ground.Square;
import engine.GroundBuilder;
import engine.GroundBuilder.Tile;
import engine.Keyboard;
import engine.Material;
import engine.Palette;
import engine.Simulation;
import engine.Sound;

import snake.Entities.Apple;
import snake.Entities.Body;
import snake.Entities.Head;
import snake.Entities.SnakePart;

/**
 * The rules of this example. How each thing looks, moves and sounds is in its own class, in {@link Entities}.
 *
 * <p>A caterpillar crawls from square to square and grows with each
 * apple it eats. If it bites itself it loses a life. The arrows or WASD turn it.
 */
final class SnakeSimulation extends Simulation {
    private final Ground ground;
    private final Entities entities;
    private final Sound sound;
    private final Keyboard keyboard;
    private final Random random = new Random();
    private final Head head;
    private final Apple apple;
    /** The segments, from the one behind the head to the tail. */
    private final List<Body> bodies;
    private final Scoreboard scoreboard;
    private final GameOver gameOver;
    private int score;
    private int lives = 3;

    SnakeSimulation(CellGrid cells, Sound sound, Keyboard keyboard) {
        super(cells, sound);
        this.sound = sound;
        this.keyboard = keyboard;
        scoreboard = new Scoreboard(cells);
        ground = GroundBuilder.lay(cells, Drawings.FIELD,
                new Tile('#', Palette.DARKBROWN, Material.WALL),
                new Tile(' ', Palette.BACKGROUND, Material.NONE));
        entities = new Entities(cells, ground, sound);
        head = entities.head();
        bodies = entities.bodies();
        apple = entities.apple();
        gameOver = entities.gameOver();
        placeApple();
        // Walls stop the head, and the others wait behind it.
        // To make them deadly, uncomment the second rule: the head stops, and the snake explodes.
        head.onMaterial(Material.WALL, head::stay);
        // head.onMaterial(Material.WALL, this::loseLife);
        // The head reaches the apple: the snake grows behind the tail, the score goes up, and the apple goes somewhere else.
        head.onCollision(List.of(apple), eaten -> {
            SnakePart tail = bodies.isEmpty() ? head : bodies.get(bodies.size() - 1);
            bodies.add(entities.body(tail));
            score += 10;
            placeApple();
        });
        // The head bites a segment.
        head.onCollision(bodies, body -> loseLife());
    }

    /** The whole snake explodes, and it costs a life. */
    private void loseLife() {
        lives--;
        head.setState(SnakePart.State.EXPLODING);
        bodies.forEach(body -> body.setState(SnakePart.State.EXPLODING));
    }

    @Override
    public void step(long iterations) {
        gameOver.step(iterations);
        if (isOver()) {
            sound.stopAll();
            gameOver.show();
            return;
        }
        head.steer(directionOf(keyboard.lastPressed()));
        head.step(iterations);
        for (Body body : bodies) {    // from the head to the tail: each one sees the one in front leave
            body.step(iterations);
        }
        // When the explosion ends the head starts again, alone, if there are lives left.
        if (head.state() == SnakePart.State.GONE) {
            bodies.clear();
            if (lives > 0) {
                head.startLife();
            }
        }
    }

    /** The game ends with the last life, once the explosion of the snake has been seen. */
    private boolean isOver() {
        return head.state() == SnakePart.State.GONE;
    }

    /** Takes the apple to any square that the snake leaves free. If there is none, it is hidden. */
    private void placeApple() {
        List<SnakePart> snake = new ArrayList<>(bodies);
        snake.add(head);
        List<Square> free = ground.squaresOf(Material.NONE).stream()
                .filter(square -> !apple.wouldCover(square.column(), square.row(), snake)).toList();
        if (free.isEmpty()) {
            apple.showOnly();    // nothing
            return;
        }
        Square square = free.get(random.nextInt(free.size()));
        apple.place(square.column(), square.row());
    }

    /** The direction a key asks for; no key at all, or one that is not a direction, asks for none. */
    private static Direction directionOf(Keyboard.Key key) {
        if (key == null) {
            return null;
        }
        return switch (key) {
            case UP, W -> Direction.N;
            case RIGHT, D -> Direction.E;
            case DOWN, S -> Direction.S;
            case LEFT, A -> Direction.W;
            case SPACE, CONTROL -> null;
        };
    }

    /** The entities, and the scoreboard over them. */
    @Override
    protected void paintLayers() {
        entities.paint();
        scoreboard.paint(score, lives);
    }
}
