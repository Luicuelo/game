package engine;

import java.util.Arrays;

/**
 * What a cell of the world is made of, each material bound to a fixed index, as the colours of
 * {@link Palette}. It says what the cell is, not what happens there: water may slow a tank down and let
 * a shell fly over it. That is up to the rules of each entity; see {@link Entity#onMaterial}.
 */
public enum Material {
    /** Index 0: what an empty grid has. */
    NONE(0),
    WALL(1),
    WATER(2);

    /** Materials addressed by their index; unnamed indices are none. */
    private static final Material[] BY_INDEX = new Material[256];

    static {
        Arrays.fill(BY_INDEX, NONE);
        for (Material material : values()) {
            BY_INDEX[material.index] = material;
        }
    }

    private final int index;

    Material(int index) {
        this.index = index;
    }

    /** The material an index names; indices without a name give none. */
    public static Material of(int index) {
        return BY_INDEX[index & 0xFF];
    }

    /** Index of the material: 0, 1, 2... */
    public int getIndex() {
        return index;
    }
}
