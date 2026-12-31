package ship;

import java.util.List;

import javafx.scene.Node;
import javafx.scene.control.CheckBox;

import engine.CellGrid;
import engine.Game;
import engine.Keyboard;
import engine.Mouse;
import engine.Rules;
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
    protected Rules newRules(CellGrid cells, Sound sound, Keyboard keyboard, Mouse mouse) {
        return new Simulation(cells, sound, keyboard, mouse, keyboardSwitch::isSelected);
    }

    @Override
    protected List<Node> controls() {
        return List.of(keyboardSwitch);
    }
}
