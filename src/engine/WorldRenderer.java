package engine;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;

/** Shows the picture of a {@link CellGrid} on the canvas, each cell as a square block. It knows nothing of the game. */
final class WorldRenderer {
    private final Canvas canvas;
    /** The picture, with one pixel per cell: it is magnified when it is drawn. */
    private final WritableImage image;

    /**
     * @param canvas  where the grids are shown
     * @param columns columns of the grids it shows: the picture gets one pixel across per cell
     * @param rows    rows of the grids it shows: the picture gets one pixel down per cell
     */
    WorldRenderer(Canvas canvas, int columns, int rows) {
        this.canvas = canvas;
        image = new WritableImage(columns, rows);
    }

    /**
     * The picture is opaque and covers the canvas whole, so nothing needs clearing. The grid must have
     * the columns and the rows this renderer was made for: its picture has one pixel per cell.
     */
    void show(CellGrid cells) {
        image.getPixelWriter().setPixels(0, 0, cells.columns(), cells.rows(), PixelFormat.getByteBgraInstance(),
                cells.picture(), 0, cells.columns() * CellGrid.BYTES_PER_COLOR);
        GraphicsContext graphics = canvas.getGraphicsContext2D();
        graphics.setImageSmoothing(false);    // sharp cells, not blurred ones
        graphics.drawImage(image, 0, 0, canvas.getWidth(), canvas.getHeight());
    }
}
