package hive;

import engine.Palette;
import engine.Sprite;
import engine.Sprite.Directions;
import engine.SpriteBuilder;

/** The sprites of this game: its {@link Drawings} with their colours. None of them turns. In all, the scale is the cells of a bitmap per cell of the drawing. */
final class Sprites {
    private Sprites() {
    }

    static Sprite leaf(int scale) {
        return SpriteBuilder.spriteOf(new String[][] {Drawings.LEAF}, Directions.ONE, new Palette[] {Palette.LIGHTGREEN}, scale);
    }

    static Sprite ball(int scale) {
        return SpriteBuilder.spriteOf(new String[][] {Drawings.BALL}, Directions.ONE, new Palette[] {Palette.WHITE}, scale);
    }

    static Sprite comb(Palette color, int scale) {
        return SpriteBuilder.spriteOf(new String[][] {Drawings.COMB}, Directions.ONE, new Palette[] {color}, scale);
    }
}
