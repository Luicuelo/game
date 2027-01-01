package snake;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import engine.CellGrid;
import engine.CommonDrawings;
import engine.Direction;
import engine.Entity;
import engine.GameOver;
import engine.Ground;
import engine.Ground.Square;
import engine.Palette;
import engine.Sound;
import engine.Sound.Instrument;
import engine.Sound.Instrument.Wave;
import engine.Sound.Note;
import engine.Sound.Tune;
import engine.Sprite;
import engine.SpriteBuilder;

/**
 * The things of this game, to be replaced when building another one: {@link Head}, {@link Body}
 * and {@link Apple}. Each one says how it looks, moves and sounds; what they have in common is in {@link Entity}.
 *
 * <p>It is also the factory that makes them: the rules ask it for what they need, and it gives
 * them the world where they live, its ground and the sound. It also keeps them in layers to paint them: see
 * {@link Layer}. Who is in the game, and what happens between them, is in the {@link SnakeSimulation}.
 */
final class Entities {
    /** Cells of a bitmap per cell of a drawing: one leaves everything as it is drawn, two doubles it. */
    private static final int SCALE = 1;

    /** The order of painting: each layer goes over the ones before it. */
    private enum Layer { APPLE, BODIES, HEAD, GAME_OVER }

    private final CellGrid cells;
    private final Ground ground;
    private final Sound sound;
    /** The entities of each layer. An EnumMap goes through its keys in the order of the enum: the order of painting. */
    private final Map<Layer, List<? extends Entity>> layers = new EnumMap<>(Layer.class);

    Entities(CellGrid cells, Ground ground, Sound sound) {
        this.cells = cells;
        this.ground = ground;
        this.sound = sound;
        if (ground.squareSide() < Apple.FRUIT.getWidth(0)) {    // the parts of the snake are as wide as the apple
            throw new IllegalArgumentException("The world is too small: the snake does not fit in squares of "
                    + ground.squareSide() + " cells");
        }
    }

    /** Paints all the entities, layer by layer. In each layer, the first ones go over the others. */
    void paint() {
        for (List<? extends Entity> layer : layers.values()) {
            for (int i = layer.size() - 1; i >= 0; i--) {
                layer.get(i).paint();
            }
        }
    }

    /** The head of the caterpillar, in the middle of the field. */
    Head head() {
        Head head = new Head();
        layers.put(Layer.HEAD, List.of(head));
        return head;
    }

    /** The segments of the caterpillar, none yet: the ones the rules put in this list are painted. */
    List<Body> bodies() {
        List<Body> bodies = new ArrayList<>();
        layers.put(Layer.BODIES, bodies);
        return bodies;
    }

    /** A new segment behind the tail. */
    Body body(SnakePart tail) {
        return new Body(tail);
    }

    /** An apple; the rules say where. */
    Apple apple() {
        Apple apple = new Apple();
        layers.put(Layer.APPLE, List.of(apple));
        return apple;
    }

    /** The words of the end, in the middle of the screen. */
    GameOver gameOver() {
        GameOver words = new GameOver(cells, sound);
        layers.put(Layer.GAME_OVER, words.letters());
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
        private enum Piece { TOP, LEGS, EXPLOSION }

        private static final Sprite LEGS = Sprites.legs(SCALE);
        private static final Sprite EXPLOSION = SpriteBuilder.explosion(Palette.LIME, SCALE);
        /** Ticks that each frame of the explosion is seen. */
        private static final int EXPLOSION_FRAME_TICKS = 10;

        /** The states: alive, exploding, as long as the frames of its explosion, and gone when it ends. */
        enum State implements Entity.State {
            ALIVE(0), EXPLODING(CommonDrawings.EXPLOSION.length * EXPLOSION_FRAME_TICKS), GONE(0);

            private final int ticks;

            State(int ticks) {
                this.ticks = ticks;
            }

            @Override
            public int duration() {
                return ticks;
            }

            @Override
            public State nextState() {
                return GONE;
            }
        }

        private SnakePart(Sprite top, int topRow) {
            super(Entities.this.cells, 1, 1);    // one cell on every tick, so it crawls instead of jumping
            addFixedPiece(Piece.TOP, top, 0, topRow, 1);
            // The three frames of a stride fill the time it takes to cross a square, so the legs keep pace with the advance.
            addFixedPiece(Piece.LEGS, LEGS, 0, 6, ground.squareSide() / 3);
            addPiece(Piece.EXPLOSION, EXPLOSION, 0, 0, EXPLOSION_FRAME_TICKS);
            setSolid(Piece.EXPLOSION, false);
            // Two parts brush when one turns behind the other: to bite, the head has to go well into a square.
            setHitRadius(ground.squareSide() / 4);
            setState(State.ALIVE);
        }

        /** It appears in the centre of a square, and waits there. */
        void appear(Square square, Direction direction) {
            place(square.column(), square.row());
            face(direction);
            pilot.moveBySquares(ground.squareSide());
        }

        @Override
        protected void enter(Entity.State next) {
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
            appear(ground.square(15, 12), Direction.N);    // the middle, as the squares are counted in the drawing of the field
            pilot.go(Direction.N);
        }

        @Override
        protected void enter(Entity.State next) {
            super.enter(next);
            if (next == State.EXPLODING) {
                sound.play(Instrument.EXPLOSION, 600, 750);    // a low noise that dies away
            }
        }

        /** Two steps in each move to the next square: one at the start and another halfway. */
        @Override
        protected void startSquareMove() {
            steps.playNext(sound);
        }

        @Override
        protected void halfSquareMove() {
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

    /** A segment of the body: from every centre it goes to the one that the part in front of it has left. */
    final class Body extends SnakePart {
        private static final Sprite TOP = Sprites.body(SCALE);

        private final SnakePart leader;

        /**
         * It is born in the centre the tail comes from, and waits there for the snake to set out again.
         * Until then it does not collide: the head may have just left that very centre.
         */
        private Body(SnakePart tail) {
            super(TOP, 0);
            leader = tail;
            appear(tail.pilot.lastSquare(), tail.direction());
            setSolid(SnakePart.Piece.TOP, false);
            setSolid(SnakePart.Piece.LEGS, false);
            sound.slide(Instrument.BLOP, Note.C.hz(4), Note.C.hz(5), 120);    // it swells and pops out
        }

        /** While the part in front of it does not leave its centre, it waits in its own: the last one that part left. */
        @Override
        public boolean step(long iterations) {
            pilot.goTo(leader.pilot.lastSquare());
            return super.step(iterations);
        }

        @Override
        protected void startSquareMove() {
            setSolid(SnakePart.Piece.TOP, true);
            setSolid(SnakePart.Piece.LEGS, true);
        }
    }

    /** The food: an apple, still. */
    final class Apple extends Entity {
        private enum Piece { FRUIT }

        private static final Sprite FRUIT = Sprites.apple(SCALE);

        private Apple() {
            super(Entities.this.cells, 1, 0);
            addPiece(Piece.FRUIT, FRUIT, 0, 0);
        }
    }
}
