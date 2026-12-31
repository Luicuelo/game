package newgame;

import engine.CellGrid;
import engine.Keyboard;
import engine.Mouse;
import engine.Rules;
import engine.Sound;

/** The rules of the game: what the player does, and what happens when things touch. */
final class Simulation implements Rules {
    private final CellGrid cells;
    private final Entities entities;
    private final Sound sound;
    private final Keyboard keyboard;
    private final Mouse mouse;

    Simulation(CellGrid cells, Sound sound, Keyboard keyboard, Mouse mouse) {
        this.cells = cells;
        this.sound = sound;
        this.keyboard = keyboard;
        this.mouse = mouse;
        sound.stopAll();
        entities = new Entities(cells, sound);
        // Here, ask entities for the things of the game, and say what happens when they touch, with onCollision(),
        // or when they have a wall or water ahead, with onMaterial().
    }

    /** One tick of the game: read the keyboard and the mouse, and call step() on each entity. */
    @Override
    public void step(long iterations) {
    }

    /** Paints the whole picture into the grid: the entities over the background, and the images on top. */
    @Override
    public void paint() {
        entities.paint();
        cells.paint();    // mixes the layers: all that has been stamped until now
        paintImages();
    }

    /** The place to stamp images, over the picture already mixed: they have colours of their own. */
    private void paintImages() {
    }
}
