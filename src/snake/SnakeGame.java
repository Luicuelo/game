package snake;

import engine.CellGrid;
import engine.Game;
import engine.Keyboard;
import engine.Mouse;
import engine.Simulation;
import engine.Sound;

/** The game of the caterpillar. */
public final class SnakeGame extends Game {
    public static void main(String[] args) {
        launch(args);
    }

    @Override
    protected String title() {
        return "Snake";
    }

    @Override
    protected Simulation newSimulation(CellGrid cells, Sound sound, Keyboard keyboard, Mouse mouse) {
        return new SnakeSimulation(cells, sound, keyboard);
    }
}
