package newgame;

import engine.CellGrid;
import engine.Keyboard;
import engine.Mouse;
import engine.Simulation;
import engine.Sound;

/** The rules of the game: what the player does, and what happens when things touch. */
final class NewSimulation extends Simulation {
    private final Entities entities;
    private final Sound sound;
    private final Keyboard keyboard;
    private final Mouse mouse;

    NewSimulation(CellGrid cells, Sound sound, Keyboard keyboard, Mouse mouse) {
        super(cells, sound);
        this.sound = sound;
        this.keyboard = keyboard;
        this.mouse = mouse;
        entities = new Entities(cells, sound);
        // Here, ask entities for the things of the game, and say what happens when they touch, with onCollision(),
        // or when they have a wall or water ahead, with onMaterial().
    }

    /** One tick of the game: read the keyboard and the mouse, and then all the entities take their tick. */
    @Override
    public void step(long iterations) {
        entities.step(iterations);
    }

    /** The entities. */
    @Override
    protected void paintLayers() {
        entities.paint();
    }
}
