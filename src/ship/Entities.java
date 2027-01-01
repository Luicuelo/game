package ship;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import engine.CellGrid;
import engine.CommonDrawings;
import engine.Direction;
import engine.Entity;
import engine.Palette;
import engine.Sound;
import engine.Sound.Instrument;
import engine.Sound.Instrument.Wave;
import engine.Sprite;
import engine.SpriteBuilder;

/**
 * The things of this game, to be replaced when building another one: {@link Ship}, {@link Bullet} and
 * {@link Target}. Each one says how it looks, moves and sounds; what they have in common is in
 * {@link Entity}.
 *
 * <p>It is also the factory that makes them: the rules ask it for the ship and the targets, and it gives
 * them the world where they live and the sound. It also keeps them in layers to paint them:
 * see {@link Layer}.
 */
final class Entities {
    /** Cells of a bitmap per cell of a drawing: one leaves everything as it is drawn, two doubles it. */
    private static final int SCALE = 1;

    /** The order of painting: each layer goes over the ones before it. */
    private enum Layer {
        TARGETS, BULLETS, SHIP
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

    /** The ship of the player, in the middle of the world, with its bullets. */
    Ship ship() {
        Ship ship = new Ship(cells, sound);
        layers.put(Layer.BULLETS, ship.bullets);
        layers.put(Layer.SHIP, List.of(ship));
        return ship;
    }

    /** Some targets, each one anywhere. */
    List<Target> targets(int count) {
        List<Target> targets = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            targets.add(new Target(cells, sound));
        }
        layers.put(Layer.TARGETS, targets);
        return targets;
    }

    /**
     * The ship of the player: a hull and, while it thrusts, the flame behind it. It carries five
     * bullets, always the same ones: each comes back to it when it is over.
     */
    static final class Ship extends Entity {
        /** The pieces of the ship. */
        private enum Part { HULL, FLAME }

        private static final Sprite HULL = Sprites.hull(SCALE);
        private static final Sprite FLAME = Sprites.flame(SCALE);

        /** The states of the ship: at rest, or with the thruster on. Both last until told otherwise. */
        enum State implements Entity.State {
            NORMAL, THRUSTING;

            @Override
            public int duration() {
                return 0;
            }

            @Override
            public State nextState() {
                return NORMAL;
            }
        }

        /** Ticks between one move and the next with the thruster off. */
        private static final int TICKS_PER_MOVE = 5;
        /** The thruster: a steady hiss, for {@link Sound#start}. */
        private static final Instrument ENGINE = new Instrument(Wave.NOISE, 2, 0, 7, 6);

        /** Its bullets, whatever each one is doing. */
        final List<Bullet> bullets = new ArrayList<>();
        /** First tick when it can fire again. */
        private long nextShotTick;
        private final Sound sound;

        private Ship(CellGrid cells, Sound sound) {
            super(cells, TICKS_PER_MOVE, 1, 3);    // it turns every three ticks: with more, it feels heavier
            this.sound = sound;
            addPiece(Part.HULL, HULL, 0, 0);
            addPiece(Part.FLAME, FLAME, 0, HULL.getHeight(0), 2);    // one hull below
            setSolid(Part.FLAME, false);
            pilot.allowSixteenDirections();
            face(Direction.E);
            place(cells.columns() / 2, cells.rows() / 2);
            setState(State.NORMAL);
            for (int i = 0; i < 5; i++) {
                bullets.add(new Bullet(this));
            }
        }

        /** What the ship shows, how fast it wants to go and what it sounds on entering each state. */
        @Override
        protected void enter(Entity.State next) {
            switch ((State) next) {
                case NORMAL -> {
                    showOnly(Part.HULL);
                    pilot.setTargetTicksPerMove(TICKS_PER_MOVE);
                    sound.stop(ENGINE);
                }
                case THRUSTING -> {
                    showOnly(Part.HULL, Part.FLAME);
                    pilot.setTargetTicksPerMove(1);
                }
            }
        }

        @Override
        public boolean step(long iterations) {
            if (state() == State.THRUSTING) {
                sound.start(ENGINE, 1500);    // on every tick: a pause silences it
            }
            for (Bullet bullet : bullets) {
                bullet.step(iterations);
            }
            return super.step(iterations);
        }

        /** Turns the thruster on or off. */
        void thrust(boolean on) {
            setState(on ? State.THRUSTING : State.NORMAL);
        }

        /** It wants to go towards a cell, and so do its bullets, which turn much less. */
        void aimAt(int column, int row) {
            pilot.aimAt(column, row);
            for (Bullet bullet : bullets) {
                bullet.pilot.aimAt(column, row);
            }
        }

        /** Whether it has a bullet ready and enough time has passed since the last shot. */
        boolean canFire(long iterations) {
            return !readyBullets().isEmpty() && iterations >= nextShotTick;
        }

        /** Fires one of the bullets that are ready. */
        Bullet fire(long iterations) {
            nextShotTick = iterations + 10;    // at most six a second
            Bullet bullet = readyBullets().get(0);
            bullet.setState(Bullet.State.FLYING);
            return bullet;
        }

        private List<Bullet> readyBullets() {
            return bullets.stream().filter(bullet -> bullet.state() == Bullet.State.READY).toList();
        }
    }

    /** A bullet of the ship: it follows the mouse, turning very little, until it hits something or leaves the world. */
    static final class Bullet extends Entity {
        /** The only piece of the bullet. */
        private enum Part { STICK }

        private static final Sprite STICK = Sprites.bullet(SCALE);

        /** The shot: hard, it starts loud and dies away. It is played with {@link Sound#slide}. */
        private static final Instrument LASER = new Instrument(Wave.PULSE, 0, 8, 2, 0);

        /** The states of a bullet: waiting in the ship, or in flight. Both last until told otherwise. */
        enum State implements Entity.State {
            READY, FLYING;

            @Override
            public int duration() {
                return 0;
            }

            @Override
            public State nextState() {
                return READY;
            }
        }

        /** The ship that fires it. */
        private final Ship ship;

        private Bullet(Ship ship) {
            super(ship.cells, 1, 0,    // it moves on every tick, but only once it is fired
                    1, 1);    // it turns on every tick, but too little to come back to the mouse
            addPiece(Part.STICK, STICK, 0, 0);
            this.ship = ship;
            pilot.allowAnyAngle();
            setState(State.READY);
        }

        /** Only in flight is it seen, and only what is seen collides. */
        @Override
        protected void enter(Entity.State next) {
            switch ((State) next) {
                case READY -> {
                    showOnly();    // nothing
                    setCellsPerMove(0);
                }
                case FLYING -> {
                    showOnly(Part.STICK);
                    setCellsPerMove(3);
                    leaveFromNose();
                    ship.sound.slide(LASER, 820, 110, 280);
                }
            }
        }

        /**
         * It starts where the ship ends, going forwards. Near an edge that may be past it:
         * on the other side of the world if it is joined, or in the wall, where the bullet ends.
         */
        private void leaveFromNose() {
            face(ship.direction());
            int distance = ship.radius() + radius();
            place(cells.wrapColumn(ship.columnAhead(distance)), cells.wrapRow(ship.rowAhead(distance)));
        }

        /** A bullet that leaves the world can be fired again. */
        @Override
        public boolean step(long iterations) {
            boolean moved = super.step(iterations);
            if (state() == State.FLYING && hasCrossedEdge()) {
                setState(State.READY);
            }
            return moved;
        }
    }

    /** A target: it blinks, still, until something hits it. Then it explodes, and appears somewhere else. */
    static final class Target extends Entity {
        /** The pieces of the target: only one is seen at a time. */
        private enum Part { RINGS, EXPLOSION }

        private static final Sprite RINGS = Sprites.target(SCALE);
        private static final Sprite EXPLOSION = SpriteBuilder.explosion(Palette.LIME, SCALE);

        /** Ticks that each frame of the explosion is seen. */
        private static final int EXPLOSION_FRAME_TICKS = 10;

        /** The states of the target: whole until it is hit, and exploding, as long as the frames of its explosion. */
        enum State implements Entity.State {
            WHOLE(0), EXPLODING(CommonDrawings.EXPLOSION.length * EXPLOSION_FRAME_TICKS);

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
                return WHOLE;
            }
        }

        private final Sound sound;
        private final Random random = new Random();

        private Target(CellGrid cells, Sound sound) {
            super(cells, 1, 0);    // it never moves
            this.sound = sound;
            addPiece(Part.RINGS, RINGS, 0, 0, 30);
            addPiece(Part.EXPLOSION, EXPLOSION, 0, 0, EXPLOSION_FRAME_TICKS);
            setSolid(Part.EXPLOSION, false);
            setState(State.WHOLE);
        }

        @Override
        protected void enter(Entity.State next) {
            switch ((State) next) {
                case WHOLE -> {
                    showOnly(Part.RINGS);
                    placeAnywhere();
                }
                case EXPLODING -> {
                    showOnly(Part.EXPLOSION);
                    sound.play(Instrument.EXPLOSION, 600, 750);    // a low noise that dies away
                }
            }
        }

        /** Any place of the world: if it does not fit there whole, its first step brings it inside. */
        private void placeAnywhere() {
            place(random.nextInt(cells.columns()), random.nextInt(cells.rows()));
        }
    }
}
