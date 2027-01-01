package hive;

import engine.Palette;
import engine.Sprite;
import engine.SpriteBuilder;

/** The sprites of this game: its {@link Drawings} with their colours. None of them turns. In all, the scale is the cells of a bitmap per cell of the drawing. */
final class Sprites {
    private Sprites() {
    }

    static Sprite leaf(int scale) {
        return SpriteBuilder.spriteOf(new String[][] {Drawings.LEAF}, new Palette[] {Palette.LIGHTGREEN}, 1, scale);
    }

    static Sprite ball(int scale) {
        return SpriteBuilder.spriteOf(new String[][] {Drawings.BALL}, new Palette[] {Palette.WHITE}, 1, scale);
    }

    static Sprite comb(Palette color, int scale) {
        return SpriteBuilder.spriteOf(new String[][] {Drawings.COMB}, new Palette[] {color}, 1, scale);
    }
}
