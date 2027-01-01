package engine;

import java.util.Arrays;

/**
 * What a cell of the world is made of, each material at the index of its place in the enum, as the colours of
 * {@link Palette}. It says what the cell is, not what happens there: water may slow a tank down and let
 * a shell fly over it. That is up to the rules of each entity; see {@link Entity#onMaterial}.
 */
public enum Material {
    /** Index 0: what an empty grid has. */
    NONE,
    WALL,
    WATER;

    /**
     * Materials addressed by their index, which is their place in the enum. The array is kept because an
     * index is a byte read from the grid, from 0 to 255, and most values name no material: they answer
     * NONE without a bounds check. {@code values()} would also work, but it copies the whole array on
     * every call, and this is asked for each cell the entities look ahead at.
     */
    private static final Material[] BY_INDEX = new Material[256];

    static {
        Arrays.fill(BY_INDEX, NONE);
        for (Material material : values()) {
            BY_INDEX[material.ordinal()] = material;
        }
    }

    /** The material an index names; indices without a name give none. */
    public static Material of(int index) {
        return BY_INDEX[index & 0xFF];
    }

    /** Index of the material: its place in the enum, 0, 1, 2... */
    public int getIndex() {
        return ordinal();
    }
}
