package engine;

import java.net.URL;
import java.util.List;
import java.util.Map;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;

/**
 * Window, controls and application lifecycle. It keeps the {@link Keyboard} and the
 * {@link Mouse} up to date, gives the {@link Simulation} its ticks and the {@link WorldRenderer} each picture to
 * show. The simulation and the renderer do not know each other.
 *
 * <p>Each game extends it, to say its title and to make its simulation.
 */
public abstract class Game extends Application {
    private static final int DEFAULT_WIDTH = 1200;
    private static final int DEFAULT_HEIGHT = 900;

    private final FrameTimer frameTimer = new FrameTimer();
    private Stage stage;
    /** Size of the world, in cells, and of each cell, in pixels. */
    private int columns;
    private int rows;
    private int cellSize;
    /** The world, new after each reset, and the simulation that runs in it. */
    private CellGrid cells;
    private Simulation simulation;
    private WorldRenderer renderer;
    private Sound sound;
    private Keyboard keyboard;
    private Mouse mouse;
    private AnimationTimer animationTimer;
    private Button startButton;
    private Button pauseButton;
    private Button iterationButton;
    private Label iterationLabel;
    private long iterations;
    private boolean running;

    /** The title of the window. */
    protected abstract String title();

    /** The simulation of the game, with everything in its place, for a new world: at the start and after each reset. */
    protected abstract Simulation newSimulation(CellGrid cells, Sound sound, Keyboard keyboard, Mouse mouse);

    /** Which edges of the world are joined: none, four walls, unless told otherwise. */
    protected CellGrid.Wrap wrap() {
        return CellGrid.Wrap.NONE;
    }

    /** The controls that the game adds to the toolbar: none unless told otherwise. */
    protected List<Node> controls() {
        return List.of();
    }

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        Map<String, String> parameters = getParameters().getNamed();
        int width = positiveParameter(parameters, "width", DEFAULT_WIDTH);
        int height = positiveParameter(parameters, "height", DEFAULT_HEIGHT);
        cellSize = positiveParameter(parameters, "cell-size", 3);
        // Cells cover the canvas whole: a side that is not a multiple of the cell size is cut
        // down to the closest multiple below it.
        width -= width % cellSize;
        height -= height % cellSize;
        if (width < 3 || height < 3) {
            System.err.println("Dimensions are too small; using the defaults.");
            width = DEFAULT_WIDTH - DEFAULT_WIDTH % cellSize;
            height = DEFAULT_HEIGHT - DEFAULT_HEIGHT % cellSize;
        }
        // The canvas takes four bytes a pixel and each cell twelve: four for its colour in the picture of
        // the grid, four for its layers and four in the image the renderer shows. Together, no more than 128 MB.
        long bytes = 4L * width * height + 12L * (width / cellSize) * (height / cellSize);
        if (bytes > 128L * 1024 * 1024) {
            System.err.println("Dimensions are too large; using the defaults.");
            width = DEFAULT_WIDTH - DEFAULT_WIDTH % cellSize;
            height = DEFAULT_HEIGHT - DEFAULT_HEIGHT % cellSize;
        }

        columns = width / cellSize;
        rows = height / cellSize;
        Canvas canvas = new Canvas(width, height);
        sound = new GameSound();
        keyboard = new Keyboard();
        mouse = new Mouse();
        renderer = new WorldRenderer(canvas, columns, rows);
        // The shell only notes the events down; what the mouse means is the business of the rules.
        canvas.setOnMouseMoved(this::moveMouse);
        canvas.setOnMouseDragged(this::moveMouse);
        canvas.setOnMousePressed(event -> mouse.press());
        canvas.setOnMouseReleased(event -> mouse.release());

        startButton = new Button("Start");
        pauseButton = new Button("Pause");
        iterationButton = new Button("Iteration");
        Button resetButton = new Button("Reset");
        iterationLabel = new Label();
        startButton.setOnAction(event -> startAnimation());
        pauseButton.setOnAction(event -> pauseAnimation());
        iterationButton.setOnAction(event -> advance());
        resetButton.setOnAction(event -> resetWorld());
        // Arrow keys are game keys: a focused button would swallow UP for focus
        // traversal before the scene handler ever sees it.
        for (Button button : new Button[] {startButton, pauseButton, iterationButton, resetButton}) {
            button.setFocusTraversable(false);
        }

        HBox toolbar = new HBox(startButton, pauseButton, iterationButton, resetButton);
        for (Node control : controls()) {
            control.setFocusTraversable(false);
            toolbar.getChildren().add(control);
        }
        toolbar.getChildren().add(iterationLabel);
        toolbar.getStyleClass().add("toolbar");
        BorderPane root = new BorderPane();
        root.setCenter(canvas);
        root.setBottom(toolbar);

        animationTimer = new AnimationTimer() {
            /**
             * One pulse: advances the simulation by the ticks that fit in the elapsed
             * time and, if there was any, paints the screen once.
             */
            @Override
            public void handle(long now) {
                try {
                    int ticks = frameTimer.ticksFor(now);
                    for (int i = 0; i < ticks; i++) {
                        tick();
                    }
                    if (ticks > 0) {
                        paint();
                    }
                } catch (RuntimeException exception) {
                    pauseAnimation();
                    exception.printStackTrace();
                }
            }
        };
        resetWorld();
        updateControls();
        stage.setTitle(title());
        Scene scene = new Scene(root);
        applyStyle(scene);
        // ENTER and ESC press buttons; the other keys are only noted down.
        scene.setOnKeyPressed(event -> {
            switch (event.getCode()) {
                case ENTER -> startButton.fire();
                case ESCAPE -> resetButton.fire();
                default -> {
                    Keyboard.Key key = keyOf(event.getCode());
                    if (key != null) {
                        keyboard.press(key);
                    }
                }
            }
        });
        scene.setOnKeyReleased(event -> {
            Keyboard.Key key = keyOf(event.getCode());
            if (key != null) {
                keyboard.release(key);
            }
        });
        // Without the focus the releases never arrive: whatever was held down is let go.
        stage.focusedProperty().addListener((property, before, focused) -> {
            if (!focused) {
                keyboard.clear();
                mouse.release();
            }
        });
        stage.setScene(scene);
        stage.setResizable(false);
        // ESC is Reset: only Pause leaves the full screen.
        stage.setFullScreenExitKeyCombination(KeyCombination.NO_MATCH);
        stage.setFullScreenExitHint("");
        stage.show();
    }

    /** Loads the look of the toolbar; without the file the game runs with the standard one. */
    private static void applyStyle(Scene scene) {
        URL style = Game.class.getResource("game.css");
        if (style == null) {
            System.err.println("Warning: game.css not found on the classpath");
            return;
        }
        scene.getStylesheets().add(style.toExternalForm());
    }

    /** Translates a key of the toolkit into the game's own; any other is left out. */
    private static Keyboard.Key keyOf(KeyCode code) {
        return switch (code) {
            case W -> Keyboard.Key.W;
            case A -> Keyboard.Key.A;
            case S -> Keyboard.Key.S;
            case D -> Keyboard.Key.D;
            case UP -> Keyboard.Key.UP;
            case DOWN -> Keyboard.Key.DOWN;
            case LEFT -> Keyboard.Key.LEFT;
            case RIGHT -> Keyboard.Key.RIGHT;
            case SPACE -> Keyboard.Key.SPACE;
            case CONTROL -> Keyboard.Key.CONTROL;
            default -> null;
        };
    }

    private static int positiveParameter(Map<String, String> parameters, String name, int fallback) {
        String value = parameters.get(name);
        if (value == null) {
            return fallback;
        }
        try {
            int parsed = Integer.parseInt(value);
            if (parsed > 0) {
                return parsed;
            }
        } catch (NumberFormatException ignored) {
            // Non-integer values fall back to the same default as negative ones.
        }
        System.err.println("Invalid --" + name + " parameter; using " + fallback + ".");
        return fallback;
    }

    private void startAnimation() {
        frameTimer.reset();
        running = true;
        updateControls();
        stage.setFullScreen(true);
        animationTimer.start();
    }

    private void pauseAnimation() {
        animationTimer.stop();
        sound.stopAll();      // the held notes belong to the running loop
        running = false;
        updateControls();
        stage.setFullScreen(false);
    }

    /** One simulation tick, and its count. */
    private void tick() {
        simulation.step(iterations);
        iterations++;
    }

    /** One picture of the current state of the world, and its iteration. */
    private void paint() {
        simulation.paint();
        renderer.show(cells);
        iterationLabel.setText("Iteration: " + iterations);
    }

    /** Takes the mouse to the cell under it. */
    private void moveMouse(MouseEvent event) {
        mouse.moveTo((int) (event.getX() / cellSize), (int) (event.getY() / cellSize));
    }

    /** One manual iteration: a single tick followed by its picture. */
    private void advance() {
        tick();
        paint();
        sound.stopAll();      // a manual tick must not leave the hiss running while paused
    }

    /** Makes a new world, throwing away the one there was, and starts the simulation from the beginning. */
    private void resetWorld() {
        iterations = 0;
        keyboard.clear();
        mouse.clear();
        cells = new CellGrid(rows, columns, wrap());
        simulation = newSimulation(cells, sound, keyboard, mouse);
        paint();
    }

    private void updateControls() {
        startButton.setDisable(running);
        pauseButton.setDisable(!running);
        iterationButton.setDisable(running);
    }

    @Override
    public void stop() {
        if (animationTimer != null) {
            animationTimer.stop();
        }
        if (sound != null) {
            sound.shutdown();
        }
    }

    /**
     * Turns the time between pulses into fixed-length ticks, so the simulation
     * speed does not depend on the screen refresh rate.
     */
    private static final class FrameTimer {
        /** Length of one simulation tick: sixty per second. */
        private static final long TICK_NANOS = 1_000_000_000L / 60;

        /** Timestamp of the previous pulse, in nanoseconds; -1 before the first one. */
        private long last = -1;
        /** Time left over from the previous pulses, in nanoseconds. */
        private long pending;

        /** Forgets the count so that a pause does not become a burst of ticks. */
        void reset() {
            last = -1;
            pending = 0;
        }

        /**
         * Tells how many ticks the simulation must advance to keep its pace.
         *
         * @param now timestamp of the pulse, in nanoseconds
         * @return ticks to advance now: 0, 1 or more if the machine is falling behind
         */
        int ticksFor(long now) {
            if (last < 0) {
                last = now;
                return 0;                      // the first pulse only opens the count
            }
            // One pulse makes up four ticks at most: down to about fifteen pulses per second.
            long elapsed = Math.max(0, Math.min(now - last, TICK_NANOS * 4));
            last = now;
            pending += elapsed;

            int ticks = 0;
            while (pending >= TICK_NANOS) {
                pending -= TICK_NANOS;
                ticks++;
            }
            return ticks;
        }
    }
}
