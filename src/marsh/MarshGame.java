package marsh;

import engine.CellGrid;
import engine.Game;
import engine.Keyboard;
import engine.Mouse;
import engine.Simulation;
import engine.Sound;

/** The game of the two tanks in the marsh. */
public final class MarshGame extends Game {
    public static void main(String[] args) {
        launch(args);
    }

    @Override
    protected String title() {
        return "Marsh";
    }

    @Override
    protected Simulation newSimulation(CellGrid cells, Sound sound, Keyboard keyboard, Mouse mouse) {
        return new MarshSimulation(cells, sound, keyboard);
    }
}
