package engine;

/**
 * The simulation of a game: its things and its rules. Each game extends it with its own, and {@link Game}
 * makes a new one with each new world, gives it its ticks and asks it for each picture.
 */
public abstract class Simulation {
    /** The world where everything happens. */
    protected final CellGrid cells;

    /** A new simulation begins in silence: whatever sounded in the one before is over. */
    protected Simulation(CellGrid cells, Sound sound) {
        this.cells = cells;
        sound.stopAll();
    }

    /**
     * Advances the game one tick.
     *
     * @param iterations ticks taken so far
     */
    public abstract void step(long iterations);

    /** Paints the whole picture into the grid, without changing anything in the game. */
    public final void paint() {
        paintLayers();
        cells.paint();    // mixes the layers: all that has been stamped until now
        paintImages();
    }

    /** Stamps the things of the game over the background: the entities, the scores. */
    protected abstract void paintLayers();

    /** Stamps images over the picture already mixed: they have colours of their own. None unless told otherwise. */
    protected void paintImages() {
    }
}
