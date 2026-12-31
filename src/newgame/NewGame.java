package newgame;

import engine.CellGrid;
import engine.Game;
import engine.Keyboard;
import engine.Mouse;
import engine.Rules;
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
    protected Rules newRules(CellGrid cells, Sound sound, Keyboard keyboard, Mouse mouse) {
        return new Simulation(cells, sound, keyboard, mouse);
    }
}
