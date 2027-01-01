package ship;

import engine.Palette;
import engine.Sprite;
import engine.Sprite.Directions;
import engine.SpriteBuilder;

/** The sprites of this game: its {@link Drawings} with their colours. In all, the scale is the cells of a bitmap per cell of the drawing. */
final class Sprites {
    private Sprites() {
    }

    /** The hull of the ship: one white frame, turned to every direction. */
    static Sprite hull(int scale) {
        return SpriteBuilder.spriteOf(new String[][] {Drawings.HULL}, Directions.SIXTEEN, new Palette[] {Palette.WHITE}, scale);
    }

    /** The flame of the thruster: two frames, the red fire and its yellow hot core, turned to every direction. */
    static Sprite flame(int scale) {
        return SpriteBuilder.spriteOf(new String[][] {Drawings.FLAME, Drawings.FLAME_CORE},
                Directions.SIXTEEN, new Palette[] {Palette.RED, Palette.YELLOW}, scale);
    }

    /** The bullet of the ship: one white frame, turned to every direction. */
    static Sprite bullet(int scale) {
        return SpriteBuilder.spriteOf(new String[][] {Drawings.BULLET}, Directions.SIXTEEN, new Palette[] {Palette.WHITE}, scale);
    }

    /** A target: two frames of the same colour, the same whichever way it faces. */
    static Sprite target(int scale) {
        return SpriteBuilder.spriteOf(Drawings.TARGET, Directions.ONE, new Palette[] {Palette.LIME, Palette.LIME}, scale);
    }
}
