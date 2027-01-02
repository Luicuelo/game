package snake;

import java.util.ArrayList;
import java.util.List;

import engine.CellGrid;
import engine.Direction;
import engine.Entity;
import engine.EntityPilot.Square;
import engine.GameOver;
import engine.Layers;
import engine.Palette;
import engine.Sound;
import engine.Sound.Instrument;
import engine.Sound.Instrument.Wave;
import engine.Sound.Note;
import engine.Sound.Tune;
import engine.Sprite;
import engine.SpriteBuilder;

/**
 * The things of this game, to be replaced when building another one: {@link Head}, {@link Body},
 * {@link Tail} and {@link Apple}. Each one says how it looks, moves and sounds; what they have in common is in {@link Entity}.
 *
 * <p>It is also the factory that makes them: the rules ask it for what they need, and it gives
 * them the world where they live, its field and the sound. It also keeps them in layers, to give them their ticks and
 * to paint them: see {@link Layer}. Who is in the game, and what happens between them, is in the {@link SnakeSimulation}.
 */
final class Entities extends Layers<Entities.Layer> {
    /** Cells of a bitmap per cell of a drawing: one leaves everything as it is drawn, two doubles it. */
    private static final int SCALE = 1;
    /** Cells from the centre of a square to the next one: fewer than the width of a segment, so that they overlap a little. */
    static final int SQUARE_SIDE = 10;

    /** The order of painting: each layer goes over the ones before it. */
    enum Layer { APPLE, TAIL, BODIES, HEAD, GAME_OVER }

    private final Field field;

    Entities(CellGrid cells, Field field, Sound sound) {
        super(Layer.values(), cells, sound);
        this.field = field;
    }

    /** The head of the caterpillar, in the middle of the field. It goes before the segments, so that they see it leave. */
    Head head() {
        Head head = new Head();
        assignToLayer(head, Layer.HEAD);
        return head;
    }

    /** The segments of the caterpillar, none yet: the ones the rules put in this list are painted and move. */
    List<Body> bodies() {
        List<Body> bodies = new ArrayList<>();
        assignToLayer(bodies, Layer.BODIES);
        return bodies;
    }

    /** A new segment behind the last part before the tail. */
    Body body(SnakePart leader) {
        return new Body(leader);
    }

    /** The tail of the caterpillar, behind the head. It goes after the segments, so that it sees them leave. */
    Tail tail(Head head) {
        Tail tail = new Tail(head);
        assignToLayer(tail, Layer.TAIL);
        return tail;
    }

    /** An apple; the rules say where. */
    Apple apple() {
        Apple apple = new Apple();
        assignToLayer(apple, Layer.APPLE);
        return apple;
    }

    /** The words of the end, in the middle of the screen. */
    GameOver gameOver() {
        GameOver words = new GameOver(cells, sound);
        assignToLayer(words.letters(), Layer.GAME_OVER);
        return words;
    }

    /**
     * What the head and the segments share: the top and, always under it on the screen, the legs.
     *
     * <p>It crawls one cell on every tick, from the centre of a square to the next one: its pilot sees to that.
     * All the parts start and stop together, so they all reach their centres on the same tick.
     * They also explode together.
     */
    abstract class SnakePart extends Entity {
        private enum Piece implements PieceName { TOP, LEGS, EXPLOSION }

        private static final Sprite LEGS = Sprites.legs(SCALE);
        private static final Sprite EXPLOSION = SpriteBuilder.explosion(Palette.LIME, SCALE);

        /** The states: alive, exploding, as long as the frames of its explosion, and gone when it ends. */
        enum State implements StateName { ALIVE, EXPLODING, GONE }

        private SnakePart(Sprite top, int topRow) {
            super(Entities.this.cells, 1, 1);    // one cell on every tick, so it crawls instead of jumping
            addFixedPiece(Piece.TOP, top, 0, topRow, 1);
            // The three frames of a stride fill the time it takes to cross a square, so the legs keep pace with the advance.
            addFixedPiece(Piece.LEGS, LEGS, 0, 6, SQUARE_SIDE / 3);
            addPiece(Piece.EXPLOSION, EXPLOSION, 0, 0, 10);    // ten ticks each frame
            setSolid(Piece.EXPLOSION, false);
            // The parts overlap, and more when one turns behind the other: to bite, the head has to go well into a square.
            setHitRadius(SQUARE_SIDE / 4);
            addStates(State.values());
            setDuration(State.EXPLODING, animationTicks(Piece.EXPLOSION), State.GONE);
        }

        /** It appears in the centre of a square, and waits there. */
        void appear(Square square, Direction direction) {
            place(square.column(), square.row());
            face(direction);
            pilot.moveBySquares(SQUARE_SIDE);
        }

        @Override
        protected void onStateEntered(StateName next) {
            switch ((State) next) {
                case ALIVE -> {
                    showOnly(Piece.TOP, Piece.LEGS);
                    setCellsPerMove(1);
                }
                case EXPLODING -> {
                    showOnly(Piece.EXPLOSION);
                    setCellsPerMove(0);
                }
                case GONE -> showOnly();    // nothing
            }
        }
    }

    /** The head: it goes where the player asks, turning only in the centres of the squares. */
    final class Head extends SnakePart {
        private static final Sprite TOP = Sprites.head(SCALE);
        /** Steps of an ant: a tiny tap, soft and dry. */
        private static final Instrument ANT_STEP = new Instrument(Wave.TRIANGLE, 0, 0, 6, 3);

        /** Its steps, two notes in turn: tip, tap. */
        private final Tune steps = new Tune(ANT_STEP, 20, Note.E.hz(6), Note.B.hz(5));

        private Head() {
            super(TOP, -1);    // room for the antennae
            startLife();
        }

        /** It appears in the middle of the field, looking up: at the start, and after each explosion. */
        void startLife() {
            setState(State.ALIVE);
            appear(field.middle(), Direction.N);
            pilot.go(Direction.N);
        }

        @Override
        protected void onStateEntered(StateName next) {
            super.onStateEntered(next);
            if (next == State.EXPLODING) {
                sound.play(Instrument.EXPLOSION, 600, 750);    // a low noise that dies away
            }
        }

        /** Two steps in each move to the next square: one at the start and another halfway. */
        @Override
        protected void onSquareMoveStarted() {
            steps.playNext(sound);
        }

        @Override
        protected void onSquareMoveHalfway() {
            steps.playNext(sound);
        }

        /**
         * Tells its pilot the way to take, except back the way it has come. Without a new one, it goes straight on.
         *
         * @param wanted the way the keys ask for now, or {@code null} when they ask for none
         */
        void steer(Direction wanted) {
            if (wanted != null && wanted != pilot.lastWay().opposite()) {
                pilot.go(wanted);
            }
        }
    }

    /** What goes behind another part: from every centre it goes to the one that the part in front of it has left. */
    abstract class Follower extends SnakePart {
        private SnakePart leader;

        private Follower(Sprite top, SnakePart leader) {
            super(top, 0);
            this.leader = leader;
        }

        /** From now on it goes behind another part. */
        void follow(SnakePart leader) {
            this.leader = leader;
        }

        /** While the part in front of it does not leave its centre, it waits in its own: the last one that part left. */
        @Override
        public boolean step(long iterations) {
            pilot.goTo(leader.pilot.lastSquare());
            return super.step(iterations);
        }
    }

    /** A segment of the body, between the head and the tail. */
    final class Body extends Follower {
        private static final Sprite TOP = Sprites.body(SCALE);

        /**
         * It is born in the centre its leader comes from, where the tail was going, and waits there for the snake to
         * set out again. Until then it does not collide: the head may have just left that very centre.
         */
        private Body(SnakePart leader) {
            super(TOP, leader);
            appear(leader.pilot.lastSquare(), leader.direction());
            setSolid(SnakePart.Piece.TOP, false);
            setSolid(SnakePart.Piece.LEGS, false);
            sound.slide(Instrument.BLOP, Note.C.hz(4), Note.C.hz(5), 120);    // it swells and pops out
        }

        @Override
        protected void onSquareMoveStarted() {
            setSolid(SnakePart.Piece.TOP, true);
            setSolid(SnakePart.Piece.LEGS, true);
        }
    }

    /** The last part of the caterpillar. When a segment is born in front of it, it waits a square to let it go. */
    final class Tail extends Follower {
        private static final Sprite TOP = Sprites.tail(SCALE);

        private Tail(Head head) {
            super(TOP, head);
            startLife(head);
        }

        /** It appears one square behind the head, that has just appeared: at the start, and after each explosion. */
        void startLife(Head head) {
            setState(State.ALIVE);
            follow(head);
            Square start = head.pilot.lastSquare();
            appear(new Square(start.column(), start.row() + SQUARE_SIDE), Direction.N);
        }
    }

    /** The food: an apple, still, that shines and seems to turn from time to time. */
    final class Apple extends Entity {
        private static final Sprite FRUIT = Sprites.apple(SCALE);
        private static final Sprite SHINE = Sprites.appleShine(SCALE);

        private enum Piece implements PieceName { FRUIT, SHINE }

        /** The states: still, shining, as long as the frames of its shine, and gone when there is no free place for it. */
        enum State implements StateName { STILL, SHINING, GONE }

        private Apple() {
            super(Entities.this.cells, 1, 0);
            addPiece(Piece.FRUIT, FRUIT, 0, 0);
            addPiece(Piece.SHINE, SHINE, 0, 0, 10);    // ten ticks each frame
            addStates(State.values());
            setDuration(State.STILL, 180, State.SHINING);    // three seconds
            setDuration(State.SHINING, animationTicks(Piece.SHINE), State.STILL);
        }

        @Override
        protected void onStateEntered(StateName next) {
            switch ((State) next) {
                case STILL -> showOnly(Piece.FRUIT);
                case SHINING -> showOnly(Piece.SHINE);
                case GONE -> showOnly();    // nothing
            }
        }
    }
}
