package hive;

import engine.CellGrid;
import engine.Game;
import engine.Keyboard;
import engine.Mouse;
import engine.Simulation;
import engine.Sound;

/** The game of the hive that a ball takes apart. */
public final class HiveGame extends Game {
    public static void main(String[] args) {
        launch(args);
    }

    @Override
    protected String title() {
        return "Hive";
    }

    @Override
    protected Simulation newSimulation(CellGrid cells, Sound sound, Keyboard keyboard, Mouse mouse) {
        return new HiveSimulation(cells, sound, keyboard);
    }
}
