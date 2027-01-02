package engine;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The entities of a game, in layers. Each game extends it with its own, where it makes them and assigns them to their
 * layer. What is there is painted and gets its ticks: there is nothing else to remember. The two things go in
 * different orders:
 * <ul>
 * <li>they are painted in the order of the enum of the layers: each layer goes over the ones before it;
 * <li>they take their ticks in the order in which they were assigned: if one follows another, it goes after it.
 * </ul>
 *
 * @param <L> enum of the game with its layers
 */
public abstract class Layers<L extends Enum<L>> {
    /** The world where the entities live, and the sound: what the game needs to make them. */
    protected final CellGrid cells;
    protected final Sound sound;
    /** The layers, in the order of painting. */
    private final L[] paintOrder;
    /** The entities of each layer. A LinkedHashMap goes through its keys in the order they were assigned: that of the ticks. */
    private final Map<L, List<? extends Entity>> entities = new LinkedHashMap<>();

    /** @param paintOrder all the layers, from the first one painted to the last: {@code Layer.values()} */
    protected Layers(L[] paintOrder, CellGrid cells, Sound sound) {
        this.cells = cells;
        this.sound = sound;
        this.paintOrder = paintOrder;
    }

    /** Assigns an entity to a layer, where it is alone. */
    protected void assignToLayer(Entity entity, L layer) {
        assignToLayer(List.of(entity), layer);
    }

    /**
     * Assigns some entities to a layer, all those it has. The list is kept, not copied: what the game adds to it or
     * takes from it later counts.
     */
    protected void assignToLayer(List<? extends Entity> list, L layer) {
        if (entities.putIfAbsent(layer, list) != null) {
            throw new IllegalArgumentException("The layer " + layer + " already has its entities");
        }
    }

    /** One tick of all the entities. */
    public void step(long iterations) {
        for (List<? extends Entity> layer : entities.values()) {
            for (Entity entity : layer) {
                entity.step(iterations);
            }
        }
    }

    /** Paints all the entities, layer by layer. In each layer, the first ones go over the others. */
    public void paint() {
        for (L name : paintOrder) {
            List<? extends Entity> layer = entities.getOrDefault(name, List.of());
            for (int i = layer.size() - 1; i >= 0; i--) {
                layer.get(i).paint();
            }
        }
    }
}
