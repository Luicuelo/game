package hive;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import engine.CellGrid;
import engine.Direction;
import engine.Entity;
import engine.GameOver;
import engine.Material;
import engine.Palette;
import engine.Sound;
import engine.Sound.Instrument;
import engine.Sound.Note;
import engine.Sprite;

/**
 * The things of this game, {@link Leaf}, {@link Ball} and {@link Comb}, and the factory that makes them. Each one
 * says how it looks, moves and sounds; what they have in common is in {@link Entity}.
 */
final class Entities {
    /** Cells of a bitmap per cell of a drawing: one leaves everything as it is drawn, two doubles it. */
    private static final int SCALE = 1;

    /** The order of painting: each layer goes over the ones before it. */
    private enum Layer {
        COMBS, LEAF, BALL, GAME_OVER
    }

    private final CellGrid cells;
    private final Sound sound;
    /** The entities of each layer. An EnumMap goes through its keys in the order of the enum: the order of painting. */
    private final Map<Layer, List<? extends Entity>> layers = new EnumMap<>(Layer.class);

    Entities(CellGrid cells, Sound sound) {
        this.cells = cells;
        this.sound = sound;
    }

    /** Paints all the entities, layer by layer. */
    void paint() {
        for (List<? extends Entity> layer : layers.values()) {
            for (Entity entity : layer) {
                entity.paint();
            }
        }
    }

    /** The leaf of the player, in the middle, just over the water. */
    Leaf leaf() {
        Leaf leaf = new Leaf();
        layers.put(Layer.LEAF, List.of(leaf));
        return leaf;
    }

    /** The ball, that waits on the leaf. */
    Ball ball(Leaf leaf) {
        Ball ball = new Ball(leaf);
        layers.put(Layer.BALL, List.of(ball));
        return ball;
    }

    /** The combs of the hive, one for each mark of its drawing, in the middle of the world. */
    List<Comb> combs() {
        int columnsApart = 9;    // a mark is half a comb, so that each row fits between the combs of the one above
        int left = (cells.columns() - (Drawings.HIVE[0].length() - 1) * columnsApart) / 2;
        List<Comb> combs = new ArrayList<>();
        for (int row = 0; row < Drawings.HIVE.length; row++) {
            for (int mark = 0; mark < Drawings.HIVE[row].length(); mark++) {
                char kind = Drawings.HIVE[row].charAt(mark);
                if (kind != ' ') {
                    combs.add(new Comb(kind == 'h' ? Comb.HONEY : Comb.WAX, left + mark * columnsApart, 50 + row * 10));
                }
            }
        }
        layers.put(Layer.COMBS, combs);
        return combs;
    }

    /** The words of the end. */
    GameOver gameOver() {
        GameOver words = new GameOver(cells, sound);
        layers.put(Layer.GAME_OVER, words.letters());
        return words;
    }

    /** The leaf of the player: it goes left and right. */
    final class Leaf extends Entity {
        /** The only piece of the leaf. */
        private enum Part { BLADE }

        private static final Sprite BLADE = Sprites.leaf(SCALE);

        private Leaf() {
            super(Entities.this.cells, 1, 0);    // it moves on every tick, while it is driven
            addPiece(Part.BLADE, BLADE, 0, 0);
            place(cells.columns() / 2, cells.rows() * 9 / 10);
        }

        /** Goes to one side or stops. */
        void drive(boolean left, boolean right) {
            setCellsPerMove(left == right ? 0 : 3);
            face(left ? Direction.W : Direction.E);
        }
    }

    /** The ball: it waits on the leaf until it is thrown, and then it flies. */
    final class Ball extends Entity {
        /** The only piece of the ball. */
        private enum Part { BALL }

        private static final Sprite BALL = Sprites.ball(SCALE);

        /** The states of the ball. Both last until told otherwise. */
        enum State implements Entity.State {
            WAITING, FLYING;

            @Override
            public int duration() {
                return 0;
            }

            @Override
            public State nextState() {
                return WAITING;
            }
        }

        private final Leaf leaf;

        private Ball(Leaf leaf) {
            super(Entities.this.cells, 1, 0);    // it moves on every tick, but only once it is thrown
            this.leaf = leaf;
            addPiece(Part.BALL, BALL, 0, 0);
            setHitRadius(radius());    // it bounces by its place, not by where it is painted
            pilot.allowAnyAngle();
            setState(State.WAITING);
        }

        @Override
        protected void enter(Entity.State next) {
            switch ((State) next) {
                case WAITING -> {
                    setCellsPerMove(0);
                    waitOnLeaf();
                }
                case FLYING -> {
                    setCellsPerMove(3);
                    face(Direction.NNE);
                }
            }
        }

        /** While it waits, it goes wherever the leaf goes. */
        @Override
        public boolean step(long iterations) {
            if (state() == State.WAITING) {
                waitOnLeaf();
            }
            return super.step(iterations);
        }

        private void waitOnLeaf() {
            place((int) leaf.column(), (int) leaf.row() - 6);
        }

        /**
         * The leaf sends it up, away from a point under its middle: the nearer the edge it falls, the more it
         * leans. If it is already going up, it goes on.
         */
        void leaveFrom(Leaf leaf) {
            if (direction().dy() < 0) {
                return;
            }
            int column = (int) Math.round(column());
            int row = (int) Math.round(row());
            pilot.aimAt(column + column - (int) leaf.column(), row - 16);
            pilot.turnAtOnce();
            stay();
            sound.play(Instrument.BEEP, Note.C.hz(4), 40);
        }

        @Override
        public void bounce(Material material) {
            super.bounce(material);
            sound.play(Instrument.BEEP, Note.G.hz(3), 40);
        }
    }

    /** A comb of the hive: it is there until the ball breaks it. */
    final class Comb extends Entity {
        /** The only piece of the comb. */
        private enum Part { COMB }

        /** The two kinds of comb: each one is painted with one of them. */
        private static final Sprite HONEY = Sprites.comb(Palette.ORANGE, SCALE);
        private static final Sprite WAX = Sprites.comb(Palette.YELLOW, SCALE);

        /** The states of the comb. Both last until told otherwise. */
        enum State implements Entity.State {
            WHOLE, BROKEN;

            @Override
            public int duration() {
                return 0;
            }

            @Override
            public State nextState() {
                return WHOLE;
            }
        }

        private Comb(Sprite sprite, int column, int row) {
            super(Entities.this.cells, 1, 0);    // it never moves
            addPiece(Part.COMB, sprite, 0, 0);
            place(column, row);
            setState(State.WHOLE);
        }

        /** What is not seen does not collide. */
        @Override
        protected void enter(Entity.State next) {
            switch ((State) next) {
                case WHOLE -> showOnly(Part.COMB);
                case BROKEN -> {
                    showOnly();    // nothing
                    sound.play(Instrument.BELL, Note.E.hz(5), 60);
                }
            }
        }
    }
}
