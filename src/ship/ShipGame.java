package ship;

import java.util.List;

import javafx.scene.Node;
import javafx.scene.control.CheckBox;

import engine.CellGrid;
import engine.Game;
import engine.Keyboard;
import engine.Mouse;
import engine.Simulation;
import engine.Sound;

/** The game of the ship, with a switch in the toolbar to play it without the mouse. */
public final class ShipGame extends Game {
    /** The style of the engine makes it look like a sliding switch. */
    private final CheckBox keyboardSwitch = new CheckBox("Keyboard");

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    protected String title() {
        return "Ship";
    }

    @Override
    protected Simulation newSimulation(CellGrid cells, Sound sound, Keyboard keyboard, Mouse mouse) {
        return new ShipSimulation(cells, sound, keyboard, mouse, keyboardSwitch::isSelected);
    }

    @Override
    protected List<Node> controls() {
        return List.of(keyboardSwitch);
    }
}
