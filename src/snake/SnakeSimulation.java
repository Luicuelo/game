package snake;

import java.util.ArrayList;
import java.util.List;

import engine.CellGrid;
import engine.Direction;
import engine.EntityPilot.Square;
import engine.GameOver;
import engine.Keyboard;
import engine.Material;
import engine.Simulation;
import engine.Sound;

import snake.Entities.Apple;
import snake.Entities.Body;
import snake.Entities.Head;
import snake.Entities.SnakePart;
import snake.Entities.Tail;

/**
 * The rules of this example. How each thing looks, moves and sounds is in its own class, in {@link Entities}.
 *
 * <p>A caterpillar crawls from square to square and grows with each
 * apple it eats. If it bites itself it loses a life. The arrows or WASD turn it.
 */
final class SnakeSimulation extends Simulation {
    private final Field field;
    private final Entities entities;
    private final Sound sound;
    private final Keyboard keyboard;
    private final Head head;
    private final Apple apple;
    /** The segments between the head and the tail, from the one behind the head on. */
    private final List<Body> bodies;
    private final Tail tail;
    private final Scoreboard scoreboard;
    private final GameOver gameOver;
    private int score;
    private int lives = 3;

    SnakeSimulation(CellGrid cells, Sound sound, Keyboard keyboard) {
        super(cells, sound);
        this.sound = sound;
        this.keyboard = keyboard;
        scoreboard = new Scoreboard(cells);
        field = new Field(cells, Entities.SQUARE_SIDE);
        entities = new Entities(cells, field, sound);
        head = entities.head();
        bodies = entities.bodies();
        tail = entities.tail(head);
        apple = entities.apple();
        gameOver = entities.gameOver();
        placeApple();
        // Walls stop the head, and the others wait behind it.
        // To make them deadly, uncomment the second rule: the head stops, and the snake explodes.
        head.onMaterial(Material.WALL, head::stay);
        // head.onMaterial(Material.WALL, this::loseLife);
        // The head reaches the apple: the snake grows in front of the tail, the score goes up, and the apple goes somewhere else.
        head.onCollision(List.of(apple), eaten -> {
            SnakePart last = bodies.isEmpty() ? head : bodies.get(bodies.size() - 1);
            Body body = entities.body(last);
            bodies.add(body);
            tail.follow(body);
            score += 10;
            placeApple();
        });
        // The head bites a segment, or the tail.
        head.onCollision(bodies, body -> loseLife());
        head.onCollision(List.of(tail), bitten -> loseLife());
    }

    /** The whole snake explodes, and it costs a life. */
    private void loseLife() {
        lives--;
        snake().forEach(part -> part.setState(SnakePart.State.EXPLODING));
    }

    /** All the parts of the snake, from the head to the tail. */
    private List<SnakePart> snake() {
        List<SnakePart> parts = new ArrayList<>();
        parts.add(head);
        parts.addAll(bodies);
        parts.add(tail);
        return parts;
    }

    @Override
    public void step(long iterations) {
        if (isOver()) {
            sound.stopAll();
            gameOver.show();
            gameOver.step(iterations);    // only the words move
            return;
        }
        head.steer(directionOf(keyboard.lastPressed()));
        entities.step(iterations);
        // When the explosion ends the head and the tail start again, alone, if there are lives left.
        if (head.state() == SnakePart.State.GONE) {
            bodies.clear();
            if (lives > 0) {
                head.startLife();
                tail.startLife(head);
            }
        }
    }

    /** The game ends with the last life, once the explosion of the snake has been seen. */
    private boolean isOver() {
        return head.state() == SnakePart.State.GONE;
    }

    /** Takes the apple to any square that the snake leaves free. If none is found, the snake fills the field, and the apple is hidden. */
    private void placeApple() {
        List<SnakePart> snake = snake();
        for (int tries = 0; tries < 1000; tries++) {
            Square square = field.randomLocation();
            if (!apple.wouldCover(square.column(), square.row(), snake)) {
                apple.place(square.column(), square.row());
                return;
            }
        }
        apple.setState(Apple.State.GONE);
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
