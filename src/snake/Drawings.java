package snake;

/**
 * The pictures of the game, drawn as text: one character per cell, which says how strongly the cell
 * is painted. {@link Sprites} turns them into sprites, which is where they get their colours.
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
    /**
     * Head seen from behind (moving north, away from the player): no eyes, and the two antennae
     * apart. The legs go below, one pair of rows for each frame: see {@link #LEGS}.
     */
    static final String[] HEAD_BACK = {
            "   #     #   ",
            "    *   *    ",
            "   #######   ",
            "  #########  ",
            " #*********# ",
            " #*********# ",
            " #*********# ",
            " #*********# ",
            " #*********# ",
            "  #*******#  ",
            "   #*****#   "
    };

    /** Head seen from the front (moving south, towards the player): two eyes, and the two antennae apart. */
    static final String[] HEAD_FRONT = {
            "   #     #   ",
            "    *   *    ",
            "   #######   ",
            "  #########  ",
            " #*  ***  *# ",
            " #*# *** #*# ",
            " #*********# ",
            " #*********# ",
            " #*********# ",
            "  #*******#  ",
            "   #*****#   "
    };

    /** Head in profile (moving east): one eye, and the two antennae close together, leaning forward. */
    static final String[] HEAD_SIDE = {
            "       # #   ",
            "      * *    ",
            "   #######   ",
            "  #########  ",
            " #******  *# ",
            " #******# *# ",
            " #*********# ",
            " #*********# ",
            " #*********# ",
            "  #*******#  ",
            "   #*****#   "
    };

    /** The last segment seen from behind (moving north): the tail shows as a bright V. From the other sides it is as the rest of the body. */
    static final String[] TAIL_BACK = {
            "    #####    ",
            "   #*****#   ",
            "  #*******#  ",
            " #*********# ",
            " #***#*#***# ",
            " #****#****# ",
            " #*********# ",
            "  #*******#  ",
            "   #*****#   ",
            "    #####    "
    };

    /** Body seen from the front or from behind (moving south or north): brighter in the middle. */
    static final String[] BODY_FRONT = {
            "    #####    ",
            "   #*****#   ",
            "  #*******#  ",
            " #**#####**# ",
            " #**#####**# ",
            " #**#####**# ",
            " #**#####**# ",
            "  #*******#  ",
            "   #*****#   ",
            "    #####    "
    };

    /** Body in profile (moving east): its plain side. */
    static final String[] BODY_SIDE = {
            "    #####    ",
            "   #*****#   ",
            "  #*******#  ",
            " #*********# ",
            " #*********# ",
            " #*********# ",
            " #*********# ",
            "  #*******#  ",
            "   #*****#   ",
            "    #####    "
    };

    /**
     * The two legs that go below every view:
     * frame 0 both on the ground, frame 1 the right one raised, frame 2 the left one raised.
     * Right and left are as seen on the screen.
     */
    static final String[][] LEGS = {
            {
                "   XX   XX   ",
                "  XXX   XXX  "
            },
            {
                "   XX   XXX  ",
                "  XXX        "
            },
            {
                "  XXX   XX   ",
                "        XXX  "
            }
    };

    /**
     * The same legs seen in profile: closer together than from the front or the back, since from
     * the side each pair of legs nearly covers the other, and both feet pointing forwards, the way
     * the caterpillar walks.
     */
    static final String[][] LEGS_SIDE = {
            {
                "    XX  XX   ",
                "    XXX XXX  "
            },
            {
                "    XX  XXX  ",
                "    XXX      "
            },
            {
                "    XXX XX   ",
                "        XXX  "
            }
    };

    /**
     * What the snake eats: an apple, with a shine on the left, a stem and a leaf on top. Frame 0 is the
     * apple as it is. In the others it seems to turn round once: the leaf goes behind the stem, and comes
     * back by the left, the front and the right, and a bright band crosses the apple along with it.
     */
    static final String[][] APPLE = {
            {
                "             ",
                "      x ##   ",
                "      x###   ",
                "      x      ",
                "  ####x####  ",
                " #*##******# ",
                " #*#*******# ",
                " #*********# ",
                " #*********# ",
                "  #*******#  ",
                "   #*****#   ",
                "    #####    ",
                "             "
            },
            {
                "             ",
                "     *x*     ",
                "     *x*     ",
                "      x      ",
                "  ####x####  ",
                " #*##******# ",
                " #*#*******# ",
                " #*********# ",
                " #*********# ",
                "  #*******#  ",
                "   #*****#   ",
                "    #####    ",
                "             "
            },
            {
                "             ",
                "   ## x      ",
                "   ###x      ",
                "      x      ",
                "  ####x####  ",
                " #####*****# ",
                " ####******# ",
                " ###*******# ",
                " ##********# ",
                "  #*******#  ",
                "   #*****#   ",
                "    #####    ",
                "             "
            },
            {
                "             ",
                "      x      ",
                "     ###     ",
                "      #      ",
                "  ####x####  ",
                " #*##**###*# ",
                " #*#*####**# ",
                " #*#####***# ",
                " ######****# ",
                "  ####****#  ",
                "   ##****#   ",
                "    #####    ",
                "             "
            },
            {
                "             ",
                "      x #    ",
                "      x##    ",
                "      x      ",
                "  ####x####  ",
                " #*##******# ",
                " #*#****#### ",
                " #*****###*# ",
                " #****####*# ",
                "  #**####*#  ",
                "   ####**#   ",
                "    #####    ",
                "             "
            }
    };
}
