package marsh;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import engine.CellGrid;
import engine.CommonDrawings;
import engine.Direction;
import engine.Entity;
import engine.Material;
import engine.Palette;
import engine.Sound;
import engine.Sound.Instrument;
import engine.Sound.Instrument.Wave;
import engine.Sound.Note;
import engine.SpriteBuilder;

/**
 * The things of this game, {@link Tank} and {@link Shell}, and the factory that makes them. Each one says
 * how it looks, moves and sounds; what they have in common is in {@link Entity}.
 */
final class Entities {
    /** Cells of a bitmap per cell of a drawing: one leaves everything as it is drawn, two doubles it. */
    private static final int SCALE = 1;

    /** The order of painting: each layer goes over the ones before it. The shells come out from under the tanks. */
    private enum Layer {
        SHELLS, TANKS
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

    /** The two tanks, one at each side of the world and face to face, with their shells. */
    List<Tank> tanks() {
        int row = cells.rows() * 3 / 5;    // where the marsh has a clearing at both sides
        Tank left = new Tank(cells, sound, Palette.YELLOW, cells.columns() / 8, row, Direction.E);
        Tank right = new Tank(cells, sound, Palette.PINK, cells.columns() * 7 / 8, row, Direction.W);
        layers.put(Layer.TANKS, List.of(left, right));
        layers.put(Layer.SHELLS, List.of(left.shell, right.shell));
        return List.of(left, right);
    }

    /** The tank of a player. It has only one shell: until it is over, it cannot fire again. */
    static final class Tank extends Entity {
        /** The pieces of the tank: only one is seen at a time. */
        private enum Part { STOPPED, DRIVING, EXPLOSION }

        /** Ticks that each frame of the explosion is seen. */
        private static final int EXPLOSION_FRAME_TICKS = 10;

        /** The states of the tank: when it is hit it explodes, as long as the frames of its explosion, and it is gone until the next round. */
        enum State implements Entity.State {
            STOPPED(0), DRIVING(0), EXPLODING(CommonDrawings.EXPLOSION.length * EXPLOSION_FRAME_TICKS), GONE(0);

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

        /** Ticks between one move and the next at the normal speed. */
        private static final int TICKS_PER_MOVE = 2;
        /** The engine: a low purr, for {@link Sound#start}. */
        private static final Instrument ENGINE = new Instrument(Wave.SAWTOOTH, 2, 0, 4, 4);

        final Palette color;
        final Shell shell;
        /** The times it has hit the other tank. */
        int score;
        private final Sound sound;
        /** Where it starts each round, and the way it faces. */
        private final int startColumn;
        private final int startRow;
        private final Direction startDirection;

        private Tank(CellGrid cells, Sound sound, Palette color, int startColumn, int startRow, Direction startDirection) {
            super(cells, TICKS_PER_MOVE, 0, 6);    // it turns every six ticks: it is heavy
            this.sound = sound;
            this.color = color;
            this.startColumn = startColumn;
            this.startRow = startRow;
            this.startDirection = startDirection;
            addPiece(Part.STOPPED, Sprites.stoppedTank(color, SCALE), 0, 0);
            // A stripe is two cells thick: each frame lasts what the tank takes to advance them.
            addPiece(Part.DRIVING, Sprites.drivingTank(color, SCALE), 0, 0, 2 * TICKS_PER_MOVE);
            addPiece(Part.EXPLOSION, SpriteBuilder.explosion(color, SCALE), 0, 0, EXPLOSION_FRAME_TICKS);
            setSolid(Part.EXPLOSION, false);
            setHitRadius(8);    // the hull is 13 cells wide: turned on a diagonal it needs some more
            pilot.allowSixteenDirections();
            shell = new Shell(this);
            startRound();
        }

        /** Goes back to its start, whole and with its shell ready. */
        void startRound() {
            place(startColumn, startRow);
            face(startDirection);
            setState(State.STOPPED);
            shell.setState(Shell.State.READY);
        }

        /** Whether it can be driven: neither exploding nor gone. */
        boolean isWhole() {
            return state() == State.STOPPED || state() == State.DRIVING;
        }

        @Override
        protected void enter(Entity.State next) {
            switch ((State) next) {
                case STOPPED -> {
                    showOnly(Part.STOPPED);
                    setCellsPerMove(0);
                    sound.stop(ENGINE);
                }
                case DRIVING -> {
                    showOnly(Part.DRIVING);
                    setCellsPerMove(1);
                }
                case EXPLODING -> {
                    showOnly(Part.EXPLOSION);
                    setCellsPerMove(0);
                    sound.stop(ENGINE);
                    sound.play(Instrument.EXPLOSION, 600, 750);    // a low noise that dies away
                }
                case GONE -> showOnly();    // nothing
            }
        }

        @Override
        public boolean step(long iterations) {
            if (state() == State.DRIVING) {
                sound.start(ENGINE, 55);    // on every tick: a pause silences it
            }
            return super.step(iterations);
        }

        /** Goes forward or stops. */
        void drive(boolean on) {
            setState(on ? State.DRIVING : State.STOPPED);
        }

        /** It wants to go at its normal speed. */
        void goNormal() {
            pilot.setTargetTicksPerMove(TICKS_PER_MOVE);
        }

        /** It wants to go slowly, at less than half its speed. */
        void goSlow() {
            pilot.setTargetTicksPerMove(5);
        }

        /** Fires the shell, unless it is already flying. */
        void fire() {
            shell.setState(Shell.State.FLYING);
        }
    }

    /** The shell of the tank: it flies straight for a while, bouncing if the rules say so. */
    static final class Shell extends Entity {
        /** The only piece of the shell. */
        private enum Part { BALL }

        /** The shot: hard, it starts loud and dies away. It is played with {@link Sound#slide}. */
        private static final Instrument CANNON = new Instrument(Wave.NOISE, 0, 7, 0, 6);

        /** The states of the shell: waiting in the tank until it is fired, and two seconds in flight. */
        enum State implements Entity.State {
            READY(0), FLYING(120);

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
                return READY;
            }
        }

        private final Tank tank;

        private Shell(Tank tank) {
            super(tank.cells, 1, 0);    // it moves on every tick, but only once it is fired
            this.tank = tank;
            addPiece(Part.BALL, Sprites.shell(tank.color, SCALE), 0, 0);
            setState(State.READY);
        }

        @Override
        protected void enter(Entity.State next) {
            switch ((State) next) {
                case READY -> {
                    showOnly();    // nothing
                    setCellsPerMove(0);
                }
                case FLYING -> {
                    showOnly(Part.BALL);
                    setCellsPerMove(3);
                    leaveFromTank();
                    tank.sound.slide(CANNON, 900, 200, 150);
                }
            }
        }

        /** It starts in the centre of the tank, where there is never a wall, even with one right in front of the cannon. */
        private void leaveFromTank() {
            face(tank.direction());
            place((int) Math.round(tank.column()), (int) Math.round(tank.row()));
        }

        /** It bounces with a dry knock. */
        @Override
        public void bounce(Material material) {
            super.bounce(material);
            tank.sound.slide(Instrument.CLONK, Note.A.hz(4), Note.A.hz(3), 60);
        }
    }
}
