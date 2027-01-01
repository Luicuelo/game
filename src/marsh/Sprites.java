
package marsh;
import engine.Palette;
import engine.Sprite;
import engine.Sprite.Directions;
import engine.SpriteBuilder;

/** The sprites of this game: its {@link Drawings} with their colours. In all, the scale is the cells of a bitmap per cell of the drawing. */
final class Sprites {
    private Sprites() {
    }

    /** A tank that stands still: only its first frame, turned to every direction. */
    static Sprite stoppedTank(Palette color, int scale) {
        return SpriteBuilder.spriteOf(new String[][] {Drawings.TANK[0]}, Directions.SIXTEEN, new Palette[] {color}, scale);
    }

    /** A tank with its tracks rolling: two frames of the same colour, turned to every direction. */
    static Sprite drivingTank(Palette color, int scale) {
        return SpriteBuilder.spriteOf(Drawings.TANK, Directions.SIXTEEN, new Palette[] {color, color}, scale);
    }

    /** The shell of a tank: one frame, the same whichever way it faces. */
    static Sprite shell(Palette color, int scale) {
        return SpriteBuilder.spriteOf(new String[][] {Drawings.SHELL}, Directions.ONE, new Palette[] {color}, scale);
    }
}
