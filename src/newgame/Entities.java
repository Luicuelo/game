package newgame;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import engine.CellGrid;
import engine.Entity;
import engine.Sound;

/**
 * The things of the game, and the factory that makes them. Each one is a nested class that extends
 * {@link Entity}, with a method here that makes it and puts it in its {@link Layer}.
 */
final class Entities {
    /** Cells of a bitmap per cell of a drawing: one leaves everything as it is drawn, two doubles it. */
    private static final int SCALE = 1;

    /** The order of painting: each layer goes over the ones before it. */
    private enum Layer {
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
}
