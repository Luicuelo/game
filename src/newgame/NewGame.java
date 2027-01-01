package newgame;

import engine.CellGrid;
import engine.Game;
import engine.Keyboard;
import engine.Mouse;
import engine.Simulation;
import engine.Sound;

/** An empty game, ready to begin a new one: the window, the toolbar and a world with nothing in it. */
public final class NewGame extends Game {
    public static void main(String[] args) {
        launch(args);
    }

    @Override
    protected String title() {
        return "New game";
    }

    @Override
    protected Simulation newSimulation(CellGrid cells, Sound sound, Keyboard keyboard, Mouse mouse) {
        return new NewSimulation(cells, sound, keyboard, mouse);
    }
}
