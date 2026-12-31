package snake;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import engine.Board;
import engine.CellGrid;
import engine.Direction;
import engine.GameOver;
import engine.Keyboard;
import engine.Rules;
import engine.Sound;

import snake.Entities.Apple;
import snake.Entities.Body;
import snake.Entities.Head;
import snake.Entities.SnakePart;

/**
 * The rules of this example. How each thing looks, moves and sounds is in its own class, in {@link Entities}.
 *
 * <p>A caterpillar crawls over a {@link Board} and grows with each
 * apple it eats. If it bites itself it loses a life. The arrows or WASD turn it.
 */
final class Simulation implements Rules {
    private final CellGrid cells;
    private final Entities entities;
    private final Sound sound;
    private final Keyboard keyboard;
    private final Board board;
    private final Random random = new Random();
    private final Head head;
    private final Apple apple;
    /** The segments, from the one behind the head to the tail. */
    private final List<Body> bodies;
    private final Scoreboard scoreboard;
    private final GameOver gameOver;
    private int score;
    private int lives = 3;

    Simulation(CellGrid cells, Sound sound, Keyboard keyboard) {
        this.cells = cells;
        this.sound = sound;
        this.keyboard = keyboard;
        sound.stopAll();
        scoreboard = new Scoreboard(cells);
        board = new Board(cells, Entities.SQUARE, 7, 20);    // the scoreboard goes above
        entities = new Entities(cells, board, sound);
        head = entities.head();
        bodies = entities.bodies();
        apple = entities.apple();
        gameOver = entities.gameOver();
        placeApple();
        // The head reaches the apple: the snake grows behind the tail, the score goes up, and the apple goes somewhere else.
        head.onCollision(List.of(apple), eaten -> {
            SnakePart tail = bodies.isEmpty() ? head : bodies.get(bodies.size() - 1);
            bodies.add(entities.body(tail));
            score += 10;
            placeApple();
        });
        // The head bites a segment: the whole snake explodes, and it costs a life.
        head.onCollision(bodies, body -> {
            lives--;
            head.setState(SnakePart.State.EXPLODING);
            bodies.forEach(each -> each.setState(SnakePart.State.EXPLODING));
        });
    }

    @Override
    public void step(long iterations) {
        gameOver.step(iterations);
        if (isOver()) {
            sound.stopAll();
            gameOver.show();
            return;
        }
        if (head.state() == SnakePart.State.EXPLODING) {
            explode(iterations);
            return;
        }
        head.steer(directionOf(keyboard.lastPressed()));
        if (board.isCentered(head)) {
            leaveCentre();
        }
        head.step(iterations);
        for (Body body : bodies) {
            body.step(iterations);
        }
    }

    /** One tick of the explosion. When it ends the head starts again, alone, if there are lives left. */
    private void explode(long iterations) {
        head.step(iterations);
        for (Body body : bodies) {
            body.step(iterations);
        }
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

    /**
     * The whole snake is in the centres of its squares: each segment sets out to the one in front, all
     * together, or all wait if the head has a wall in front.
     */
    private void leaveCentre() {
        if (!board.hasSquareAhead(head)) {
            head.halt();
            bodies.forEach(Body::halt);
            return;
        }
        SnakePart leader = head;
        for (Body body : bodies) {
            body.follow(leader);
            leader = body;
        }
        head.walk();
    }

    /** Takes the apple to any square that the snake leaves free. If there is none, it is hidden. */
    private void placeApple() {
        List<SnakePart> snake = new ArrayList<>(bodies);
        snake.add(head);
        List<Board.Center> free = board.centers().stream()
                .filter(center -> !apple.wouldCover(center.column(), center.row(), snake)).toList();
        if (free.isEmpty()) {
            apple.showOnly();    // nothing
            return;
        }
        Board.Center center = free.get(random.nextInt(free.size()));
        apple.place(center.column(), center.row());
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

    /** Paints the whole picture into the grid: the entities and the scoreboard over the background, and the images on top. */
    @Override
    public void paint() {
        entities.paint();
        scoreboard.paint(score, lives);
        cells.paint();    // mixes the layers: all that has been stamped until now
        paintImages();
    }

    /** The place to stamp images, over the picture already mixed: they have colours of their own. This game has none. */
    private void paintImages() {
    }
}
