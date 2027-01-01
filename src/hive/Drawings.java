package hive;

/**
 * The pictures of the game, drawn as text. In those of the entities, each character is one cell and says
 * how strongly it is painted; {@link Sprites} gives them their colours:
 *
 * <pre>
 *   #      100%, the contour
 *   *       75%, the fill
 *   X       50%
 *   x       25%
 *   .       15%
 *   space    0%, not painted
 * </pre>
 *
 * In {@link #GARDEN} each character is a square of the ground, and in {@link #HIVE}, a comb.
 */
final class Drawings {
    private Drawings() {
    }

    /** The leaf: long, with its nerve in the middle. */
    static final String[] LEAF = {
            "    #######################    ",
            "  ###########################  ",
            "###XXXXXXXXXXXXXXXXXXXXXXXXX###",
            "  ###########################  ",
            "    #######################    "
    };

    /** The ball. */
    static final String[] BALL = {
            " ### ",
            "#####",
            "#####",
            "#####",
            " ### "
    };

    /** A comb: a cell of the hive, with its honey inside. */
    static final String[] COMB = {
            "   ###########   ",
            " ##***********## ",
            "##*****XXX*****##",
            "#*****XXXXX*****#",
            "#*****XXXXX*****#",
            "#*****XXXXX*****#",
            "##*****XXX*****##",
            " ##***********## ",
            "   ###########   "
    };

    /** The hive: rows of combs with honey (h) and with wax (w), each one between those of the row above, and a way in at the bottom. */
    static final String[] HIVE = {
            "          h h h h h h h          ",
            "       w w w w w w w w w w       ",
            "    h h h h h h h h h h h h h    ",
            "   h h h h h h h h h h h h h h   ",
            "  w w w w w w w w w w w w w w w  ",
            " h h h h h h h h h h h h h h h h ",
            "  h h h h h h       h h h h h h  ",
            "   w w w w w w     w w w w w w   ",
            "    h h h h h       h h h h h    "
    };

    /** The garden: a frame of wood (#), thick above for the numbers, and open below over the pond (~). */
    static final String[] GARDEN = {
            "########################################",
            "########################################",
            "#                                      #",
            "#                                      #",
            "#                                      #",
            "#                                      #",
            "#                                      #",
            "#                                      #",
            "#                                      #",
            "#                                      #",
            "#                                      #",
            "#                                      #",
            "#                                      #",
            "#                                      #",
            "#                                      #",
            "#                                      #",
            "#                                      #",
            "#                                      #",
            "#                                      #",
            "#                                      #",
            "#                                      #",
            "#                                      #",
            "#                                      #",
            "#                                      #",
            "#                                      #",
            "#                                      #",
            "#                                      #",
            "#                                      #",
            "#~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~#",
            "#~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~#"
    };
}
