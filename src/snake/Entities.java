package snake;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import engine.Board;
import engine.CellGrid;
import engine.CommonDrawings;
import engine.Direction;
import engine.Entity;
import engine.GameOver;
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
 * them the world where they live, the board, the sound and their sprites. It also keeps them in layers to paint them: see
 * {@link Layer}. Who is in the game, and what happens between them, is in the {@link SnakeSimulation}.
 */
final class Entities {
    /** Cells of the side of a square of the board: the width of the sprites. */
    static final int SQUARE = 13;
    /** Cells of a bitmap per cell of a drawing: one leaves everything as it is drawn, two doubles it. */
    private static final int SCALE = 1;
    /** Cells the head advances in one move: one world cell, so it crawls instead of jumping. */
    private static final int CELLS_PER_MOVE = 1;
    /** Ticks between one move and the next: one, so it moves on every tick. */
    private static final int TICKS_PER_MOVE = 1;
    /**
     * Ticks each frame of the legs is seen: the three frames of a stride fill the time the head
     * takes to cross one square of the board as closely as whole ticks allow, so the legs
     * keep pace with the advance.
     */
    private static final int LEGS_FRAME_TICKS = SQUARE * TICKS_PER_MOVE / 3;

    /** The order of painting: each layer goes over the ones before it. */
    private enum Layer { APPLE, BODIES, HEAD, GAME_OVER }

    private final CellGrid cells;
    private final Board board;
    private final Sound sound;
    /** The entities of each layer. An EnumMap goes through its keys in the order of the enum: the order of painting. */
    private final Map<Layer, List<? extends Entity>> layers = new EnumMap<>(Layer.class);

    private final Sprite headSprite = Sprites.head(SCALE);
    private final Sprite bodySprite = Sprites.body(SCALE);
    private final Sprite legsSprite = Sprites.legs(SCALE);
    private final Sprite explosionSprite = SpriteBuilder.explosion(Palette.LIME, SCALE);
    private final Sprite appleSprite = Sprites.apple(SCALE);

    Entities(CellGrid cells, Board board, Sound sound) {
        this.cells = cells;
        this.board = board;
        this.sound = sound;
    }

    /** Paints all the entities, layer by layer. In each layer, the first ones go over the others. */
    void paint() {
        for (List<? extends Entity> layer : layers.values()) {
            for (int i = layer.size() - 1; i >= 0; i--) {
                layer.get(i).paint();
            }
        }
    }

    /** The head of the caterpillar, in the middle of the world. */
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
        layers.put(Layer.GAME_OVER, List.of(words));
        return words;
    }

    /**
     * What the head and the segments share: the top and, always under it on the screen, the legs.
     *
     * <p>It crawls one cell per move, from the centre of a square of the board to the next one.
     * All the parts start and stop together, so they all reach their centres on the same tick.
     * They also explode together.
     */
    abstract class SnakePart extends Entity {
        private enum Piece { TOP, LEGS, EXPLOSION }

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

        /** The centre it set out from last: where a new segment is born if this is the tail. */
        private int lastColumn;
        private int lastRow;

        private SnakePart(Sprite top, int topRow) {
            super(Entities.this.cells, TICKS_PER_MOVE, 0);    // still until it is told to walk
            addFixedPiece(Piece.TOP, top, 0, topRow, 1);
            addFixedPiece(Piece.LEGS, legsSprite, 0, 6, LEGS_FRAME_TICKS);
            addPiece(Piece.EXPLOSION, explosionSprite, 0, 0, EXPLOSION_FRAME_TICKS);
            setSolid(Piece.EXPLOSION, false);
            // Two parts brush when one turns behind the other: to bite, the head has to go well into a square.
            setHitRadius(SQUARE / 4);
            setState(State.ALIVE);
        }

        /** It appears in a centre of the board, still. */
        void appear(int column, int row, Direction direction) {
            place(column, row);
            lastColumn = column;
            lastRow = row;
            face(direction);
            halt();
        }

        @Override
        protected void enter(Entity.State next) {
            switch ((State) next) {
                case ALIVE -> showOnly(Piece.TOP, Piece.LEGS);
                case EXPLODING -> {
                    showOnly(Piece.EXPLOSION);
                    halt();
                }
                case GONE -> showOnly();    // nothing
            }
        }

        /** Sets out from the centre where it is, the way it faces. */
        void walk() {
            lastColumn = (int) column();
            lastRow = (int) row();
            setCellsPerMove(CELLS_PER_MOVE);
        }

        /** Waits in the centre where it is; its legs go on. */
        void halt() {
            setCellsPerMove(0);
        }
    }

    /** The head: it goes where the player asks, turning only in the centres of the board. */
    final class Head extends SnakePart {
        /** Steps of an ant: a tiny tap, soft and dry. */
        private static final Instrument ANT_STEP = new Instrument(Wave.TRIANGLE, 0, 0, 6, 3);

        /**
         * The way the keys asked to go, waiting for the centre of the square: the last press wins,
         * and a press against the way the head has come is not recorded at all.
         */
        private Direction next;
        /** The way it set out last. Its first segment is behind, even if the head has turned since, waiting at a wall. */
        private Direction lastWay;
        /** Ticks since it set out from the last centre. */
        private int ticksWalked;
        /** Its steps, two notes in turn: tip, tap. */
        private final Tune steps = new Tune(ANT_STEP, 20, Note.E.hz(6), Note.B.hz(5));

        private Head() {
            super(headSprite, -1);    // room for the antennae
            startLife();
        }

        /** It appears in the middle of the board, looking up: at the start, and after each explosion. */
        void startLife() {
            setState(State.ALIVE);
            Board.Center middle = board.middle();
            appear(middle.column(), middle.row(), Direction.N);
            next = null;
            lastWay = Direction.N;
        }

        @Override
        protected void enter(Entity.State next) {
            super.enter(next);
            if (next == State.EXPLODING) {
                sound.play(Instrument.EXPLOSION, 600, 750);    // a low noise that dies away
            }
        }

        /** Sets out from a centre, with a step. */
        @Override
        void walk() {
            super.walk();
            lastWay = direction();
            steps.playNext(sound);
            ticksWalked = 0;
        }

        /** One tick, with another step halfway to the next centre. */
        @Override
        public boolean step(long iterations) {
            boolean moved = super.step(iterations);
            ticksWalked++;
            if (state() == State.ALIVE && ticksWalked == SQUARE / 2) {
                steps.playNext(sound);
            }
            return moved;
        }

        /**
         * Records the way asked, and turns to whatever was recorded once the head sits in the
         * centre of a square of the board: a press never cuts the stretch already started.
         *
         * @param wanted the way the keys ask for now, or {@code null} when they ask for none
         */
        void steer(Direction wanted) {
            if (wanted != null && wanted != lastWay.opposite()) {
                next = wanted;
            }
            if (next != null && board.isCentered(this)) {
                face(next);
                next = null;
            }
        }
    }

    /** A segment of the body: at every centre it turns to the part in front of it. */
    final class Body extends SnakePart {
        /**
         * It is born in the centre the tail comes from, and waits there for the snake to set out again.
         * Until then it does not collide: the head may have just left that very centre.
         */
        private Body(SnakePart tail) {
            super(bodySprite, 0);
            appear(tail.lastColumn, tail.lastRow, tail.direction());
            setSolid(SnakePart.Piece.TOP, false);
            setSolid(SnakePart.Piece.LEGS, false);
            sound.slide(Instrument.BLOP, Note.C.hz(4), Note.C.hz(5), 120);    // it swells and pops out
        }

        /**
         * Sets out to the centre where the part in front of it is. If it is still in this same one,
         * because two segments were born together, it waits for it to leave.
         */
        void follow(SnakePart leader) {
            if (leader.column() == column() && leader.row() == row()) {
                halt();
                return;
            }
            pilot.aimAt((int) leader.column(), (int) leader.row());
            pilot.turnAtOnce();
            walk();
            setSolid(SnakePart.Piece.TOP, true);
            setSolid(SnakePart.Piece.LEGS, true);
        }
    }

    /** The food: an apple, still. */
    final class Apple extends Entity {
        private enum Piece { FRUIT }

        private Apple() {
            super(Entities.this.cells, 1, 0);
            addPiece(Piece.FRUIT, appleSprite, 0, 0);
        }
    }
}
