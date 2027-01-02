package newgame;

import engine.CellGrid;
import engine.Entity;
import engine.Layers;
import engine.Sound;

/**
 * The things of the game, and the factory that makes them. Each one is a nested class that extends
 * {@link Entity}, with a method here that makes it and puts it in its {@link Layer}.
 */
final class Entities extends Layers<Entities.Layer> {
    /** Cells of a bitmap per cell of a drawing: one leaves everything as it is drawn, two doubles it. */
    private static final int SCALE = 1;

    /** The order of painting: each layer goes over the ones before it. */
    enum Layer {
    }

    Entities(CellGrid cells, Sound sound) {
        super(Layer.values(), cells, sound);
    }
}
