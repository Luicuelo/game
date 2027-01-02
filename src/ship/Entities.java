package ship;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import engine.CellGrid;
import engine.Direction;
import engine.Entity;
import engine.Layers;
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
 * them the world where they live and the sound. It also keeps them in layers, to give them their
 * ticks and to paint them: see {@link Layer}.
 */
final class Entities extends Layers<Entities.Layer> {
    /** Cells of a bitmap per cell of a drawing: one leaves everything as it is drawn, two doubles it. */
    private static final int SCALE = 1;

    /** The order of painting: each layer goes over the ones before it. */
    enum Layer {
        TARGETS, BULLETS, SHIP
    }

    Entities(CellGrid cells, Sound sound) {
        super(Layer.values(), cells, sound);
    }

    /** The ship of the player, in the middle of the world, with its bullets. */
    Ship ship() {
        Ship ship = new Ship(cells, sound);
        assignToLayer(ship.bullets, Layer.BULLETS);
        assignToLayer(ship, Layer.SHIP);
        return ship;
    }

    /** Some targets, each one anywhere. */
    List<Target> targets(int count) {
        List<Target> targets = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            targets.add(new Target(cells, sound));
        }
        assignToLayer(targets, Layer.TARGETS);
        return targets;
    }

    /**
     * The ship of the player: a hull and, while it thrusts, the flame behind it. It carries five
     * bullets, always the same ones: each comes back to it when it is over.
     */
    static final class Ship extends Entity {
        /** The pieces of the ship. */
        private enum Piece implements PieceName { HULL, FLAME }

        private static final Sprite HULL = Sprites.hull(SCALE);
        private static final Sprite FLAME = Sprites.flame(SCALE);

        /** The states of the ship: at rest, or with the thruster on. Both last until told otherwise. */
        enum State implements StateName { NORMAL, THRUSTING }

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
            addPiece(Piece.HULL, HULL, 0, 0);
            addPiece(Piece.FLAME, FLAME, 0, HULL.getHeight(0), 2);    // one hull below
            setSolid(Piece.FLAME, false);
            pilot.allowSixteenDirections();
            face(Direction.E);
            place(cells.columns() / 2, cells.rows() / 2);
            addStates(State.values());
            for (int i = 0; i < 5; i++) {
                bullets.add(new Bullet(this));
            }
        }

        /** What the ship shows, how fast it wants to go and what it sounds on entering each state. */
        @Override
        protected void onStateEntered(StateName next) {
            switch ((State) next) {
                case NORMAL -> {
                    showOnly(Piece.HULL);
                    pilot.setTargetTicksPerMove(TICKS_PER_MOVE);
                    sound.stop(ENGINE);
                }
                case THRUSTING -> {
                    showOnly(Piece.HULL, Piece.FLAME);
                    pilot.setTargetTicksPerMove(1);
                }
            }
        }

        @Override
        public boolean step(long iterations) {
            if (state() == State.THRUSTING) {
                sound.start(ENGINE, 1500);    // on every tick: a pause silences it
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
        private enum Piece implements PieceName { STICK }

        private static final Sprite STICK = Sprites.bullet(SCALE);

        /** The shot: hard, it starts loud and dies away. It is played with {@link Sound#slide}. */
        private static final Instrument LASER = new Instrument(Wave.PULSE, 0, 8, 2, 0);

        /** The states of a bullet: waiting in the ship, or in flight. Both last until told otherwise. */
        enum State implements StateName { READY, FLYING }

        /** The ship that fires it. */
        private final Ship ship;

        private Bullet(Ship ship) {
            super(ship.cells, 1, 0,    // it moves on every tick, but only once it is fired
                    1, 1);    // it turns on every tick, but too little to come back to the mouse
            addPiece(Piece.STICK, STICK, 0, 0);
            this.ship = ship;
            pilot.allowAnyAngle();
            addStates(State.values());
        }

        /** Only in flight is it seen, and only what is seen collides. */
        @Override
        protected void onStateEntered(StateName next) {
            switch ((State) next) {
                case READY -> {
                    showOnly();    // nothing
                    setCellsPerMove(0);
                }
                case FLYING -> {
                    showOnly(Piece.STICK);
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
        private enum Piece implements PieceName { RINGS, EXPLOSION }

        private static final Sprite RINGS = Sprites.target(SCALE);
        private static final Sprite EXPLOSION = SpriteBuilder.explosion(Palette.LIME, SCALE);

        /** The states of the target: whole until it is hit, and exploding, as long as the frames of its explosion. */
        enum State implements StateName { WHOLE, EXPLODING }

        private final Sound sound;
        private final Random random = new Random();

        private Target(CellGrid cells, Sound sound) {
            super(cells, 1, 0);    // it never moves
            this.sound = sound;
            addPiece(Piece.RINGS, RINGS, 0, 0, 30);
            addPiece(Piece.EXPLOSION, EXPLOSION, 0, 0, 10);    // ten ticks each frame
            setSolid(Piece.EXPLOSION, false);
            addStates(State.values());
            setDuration(State.EXPLODING, animationTicks(Piece.EXPLOSION), State.WHOLE);
        }

        @Override
        protected void onStateEntered(StateName next) {
            switch ((State) next) {
                case WHOLE -> {
                    showOnly(Piece.RINGS);
                    placeAnywhere();
                }
                case EXPLODING -> {
                    showOnly(Piece.EXPLOSION);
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
