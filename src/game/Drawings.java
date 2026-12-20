package game;

/**
 * The pictures of the game, drawn as text: one character per cell, which says how strongly the cell
 * is painted. {@link SpriteBuilder} turns them into sprites, which is where they get their colours.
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
 * Drawings that turn are drawn pointing north, better with an odd width and height so that there is
 * a cell in the centre to turn about. Every row of a drawing has the same length.
 */
final class Drawings {
    /** Hull of the ship, pointing north: solid border, fainter fill, curved bottom. */
    static final String[] HULL = {
            "      #      ",
            "     #*#     ",
            "    #***#    ",
            "    #***#    ",
            "   #*****#   ",
            "   #*****#   ",
            "  #*******#  ",
            "  #*******#  ",
            " #*********# ",
            " #**#####**# ",
            " ##       ## ",
            "##         ##",
            "             "
    };

    /** Flame pointing north: a W of fire hanging below the ship. */
    static final String[] FLAME = {
            "         ",
            "         ",
            "#       #",
            "#**   **#",
            "#*  #  *#",
            " # # # # ",
            "  #   #  ",
            "         ",
            "         "
    };

    /** Hot core of the flame, pointing north: an open V. */
    static final String[] FLAME_CORE = {
            "     ",
            "#   #",
            " # # ",
            "  #  ",
            "     "
    };

    /**
     * The invaders, top row of the formation first: two frames each. They never turn, so they are
     * drawn as they look on screen, two cells wide per dot of the original.
     */
    static final String[][][] INVADERS = {
            // Horned one, with crooked antennae
            {{
                    "              ##",
                    "  ##        ##  ",
                    "##  ##    ##    ",
                    "##    ####      ",
                    "    ##########  ",
                    "  ####  ##  ####",
                    "  ############  ",
                    "  ############  ",
                    "  ##        ##  ",
                    "######    ######"
            }, {
                    "##              ",
                    "  ##        ##  ",
                    "    ##    ##  ##",
                    "      ####    ##",
                    "  ##########    ",
                    "####  ##  ####  ",
                    "  ############  ",
                    "  ############  ",
                    "  ##        ##  ",
                    "  ####    ####  "
            }},
            // Long-armed one, with its arms hanging
            {{
                    "    ########    ",
                    "  ############  ",
                    "  ##  ####  ##  ",
                    "################",
                    "##  ##    ##  ##",
                    "##    ####    ##",
                    "##    ####    ##",
                    "##  ##    ##  ##",
                    "##  ##    ##  ##",
                    "##  ##    ##  ##"
            }, {
                    "    ########    ",
                    "  ############  ",
                    "  ##  ####  ##  ",
                    "################",
                    "##  ##    ##  ##",
                    "##    ####    ##",
                    "##    ####    ##",
                    "##  ##    ##  ##",
                    "  ####    ####  ",
                    "    ##    ##    "
            }},
            // Dancer, raising and lowering its arms
            {{
                    "##            ##",
                    "##            ##",
                    "##  ##    ##  ##",
                    "##  ########  ##",
                    "  ##  ####  ##  ",
                    "      ####      ",
                    "      ####      ",
                    "      ####      ",
                    "    ##    ##    ",
                    "####        ####"
            }, {
                    "                ",
                    "                ",
                    "    ##    ##    ",
                    "    ########    ",
                    "  ##  ####  ##  ",
                    "##    ####    ##",
                    "##    ####    ##",
                    "      ####      ",
                    "    ##    ##    ",
                    "    ##    ##    "
            }},
            // Crab, opening and closing its legs
            {{
                    "    ########    ",
                    "  ############  ",
                    "######  ##  ####",
                    "  ############  ",
                    "    ########    ",
                    "    ##    ##    ",
                    "    ##    ##    ",
                    "  ##        ##  ",
                    "  ##        ##  ",
                    "##            ##"
            }, {
                    "    ########    ",
                    "  ############  ",
                    "######  ##  ####",
                    "  ############  ",
                    "    ########    ",
                    "    ##    ##    ",
                    "  ##        ##  ",
                    "  ##        ##  ",
                    "    ##    ##    ",
                    "    ##    ##    "
            }},
            // One-eyed walker, on two feet
            {{
                    "    ########    ",
                    "  ############  ",
                    "########    ####",
                    "########    ####",
                    "################",
                    "  ##  ######    ",
                    "  ##      ##    ",
                    "  ##      ##    ",
                    "  ##      ##    ",
                    "  ######  ######"
            }, {
                    "    ########    ",
                    "  ############  ",
                    "########    ####",
                    "########    ####",
                    "################",
                    "  ##  ######    ",
                    "  ##      ##    ",
                    "  ##      ##    ",
                    "  ##      ##    ",
                    "####    ####    "
            }},
            // Runner, swinging its legs to each side
            {{
                    "      ####      ",
                    "  ##  ####  ##  ",
                    "####  ####  ####",
                    "################",
                    "  ##        ##  ",
                    "  ##        ##  ",
                    "  ##        ##  ",
                    "  ##      ##    ",
                    "##      ##      ",
                    "##    ##        "
            }, {
                    "      ####      ",
                    "  ##  ####  ##  ",
                    "####  ####  ####",
                    "################",
                    "  ##        ##  ",
                    "  ##        ##  ",
                    "  ##        ##  ",
                    "    ##      ##  ",
                    "      ##      ##",
                    "        ##    ##"
            }}
    };

    /** Shield the invaders wear away, whole. */
    static final String[] SHIELD = {
            "    ########    ",
            "    ########    ",
            "  ############  ",
            "  ############  ",
            "  ############  ",
            "  ############  ",
            "  ############  ",
            "  ############  ",
            "################",
            "################",
            "################",
            "################",
            "################",
            "####        ####",
            "####        ####"
    };

    private Drawings() {
        // Drawings only.
    }
}
