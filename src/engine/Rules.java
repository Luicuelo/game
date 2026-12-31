package engine;

/**
 * The rules of a game: what {@link Game} asks of each one. It makes new rules with each new world,
 * and gives them the world, the sound, the keyboard and the mouse.
 */
public interface Rules {
    /**
     * Advances the game one tick.
     *
     * @param iterations ticks taken so far
     */
    void step(long iterations);

    /** Paints the whole picture into the grid, without changing anything in the game. */
    void paint();
}
