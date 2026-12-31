package snake;

import engine.CellGrid;
import engine.Game;
import engine.Keyboard;
import engine.Mouse;
import engine.Rules;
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
    protected Rules newRules(CellGrid cells, Sound sound, Keyboard keyboard, Mouse mouse) {
        return new Simulation(cells, sound, keyboard);
    }
}
