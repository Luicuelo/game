package snake;

import static engine.SpriteBuilder.mirrored;

import engine.Palette;
import engine.Sprite;
import engine.Sprite.Directions;
import engine.SpriteBuilder;

/** The sprites of this game: its {@link Drawings} with their colours. In all, the scale is the cells of a bitmap per cell of the drawing. */
final class Sprites {
    private Sprites() {
    }

    /** The top of the head: no eyes from behind, two from the front and one in profile. */
    static Sprite head(int scale) {
        return SpriteBuilder.spriteOfDrawings(new String[][] {
                Drawings.HEAD_BACK, Drawings.HEAD_SIDE, Drawings.HEAD_FRONT, mirrored(Drawings.HEAD_SIDE)
        }, Directions.FOUR, new Palette[] {Palette.LIME}, scale);
    }

    /** The top of a segment: the same from behind as from the front, and plain sides. */
    static Sprite body(int scale) {
        return SpriteBuilder.spriteOfDrawings(new String[][] {
                Drawings.BODY_FRONT, Drawings.BODY_SIDE, Drawings.BODY_FRONT, mirrored(Drawings.BODY_SIDE)
        }, Directions.FOUR, new Palette[] {Palette.LIME}, scale);
    }

    /** The top of the last segment: as the others, but with the bright V of the tail from behind. */
    static Sprite tail(int scale) {
        return SpriteBuilder.spriteOfDrawings(new String[][] {
                Drawings.TAIL_BACK, Drawings.BODY_SIDE, Drawings.BODY_FRONT, mirrored(Drawings.BODY_SIDE)
        }, Directions.FOUR, new Palette[] {Palette.LIME}, scale);
    }

    /**
     * The legs walking, three frames in each view: both on the ground, right raised and left raised. To the
     * west, the mirror of a raised leg is the other one, so those two frames change places.
     */
    static Sprite legs(int scale) {
        String[][] front = Drawings.LEGS;    // the same from behind
        String[][] side = Drawings.LEGS_SIDE;
        return SpriteBuilder.spriteOfDrawings(new String[][] {
                front[0], front[1], front[2],                                   // north
                side[0], side[1], side[2],                                      // east
                front[0], front[1], front[2],                                   // south
                mirrored(side[0]), mirrored(side[2]), mirrored(side[1])         // west
        }, Directions.FOUR, new Palette[] {Palette.LIME, Palette.LIME, Palette.LIME}, scale);
    }

    /** The apple, still: the same whichever way it faces. */
    static Sprite apple(int scale) {
        return SpriteBuilder.spriteOf(new String[][] {Drawings.APPLE[0]}, Directions.ONE, new Palette[] {Palette.RED}, scale);
    }

    /** The apple turning round once, with a frame for each of its drawings. */
    static Sprite appleShine(int scale) {
        return SpriteBuilder.spriteOf(Drawings.APPLE, Directions.ONE, new Palette[] {Palette.RED, Palette.RED, Palette.RED, Palette.RED, Palette.RED}, scale);
    }
}
