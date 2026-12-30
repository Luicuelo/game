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
    /** Hull of the ship, pointing north: solid border, two cells thick to stand the turns, and fainter fill. */
    static final String[] HULL = {
            "      #      ",
            "      #      ",
            "     ###     ",
            "    ##*##    ",
            "   ###*###   ",
            "   ###*###   ",
            "   ###*###   ",
            "  ###***###  ",
            " ###*****### ",
            "###*******###",
            "#############",
            "####     ####",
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

    /** Bullet of the ship, pointing north: a stick. */
    static final String[] BULLET = {
            "   #   ",
            "   #   ",
            "   #   ",
            "   #   ",
            "   #   ",
            "   #   ",
            "   #   "
    };

    /** A target: two rings and its centre, and the same with the inner ring fainter, so that it blinks. */
    static final String[][] TARGET = {{
            "    #######    ",
            "  ##.......##  ",
            " #...........# ",
            " #...#####...# ",
            "#...#.....#...#",
            "#..#.......#..#",
            "#..#..###..#..#",
            "#..#..###..#..#",
            "#..#..###..#..#",
            "#..#.......#..#",
            "#...#.....#...#",
            " #...#####...# ",
            " #...........# ",
            "  ##.......##  ",
            "    #######    "
    }, {
            "    #######    ",
            "  ##.......##  ",
            " #...........# ",
            " #...xxxxx...# ",
            "#...x.....x...#",
            "#..x.......x..#",
            "#..x..###..x..#",
            "#..x..###..x..#",
            "#..x..###..x..#",
            "#..x.......x..#",
            "#...x.....x...#",
            " #...xxxxx...# ",
            " #...........# ",
            "  ##.......##  ",
            "    #######    "
    }};

    /** What is left of a thing when it is hit: rays that shrink towards the centre, long, then short, and a bubble. */
    static final String[][] EXPLOSION = {{
            "        ##        ",
            "        ##        ",
            "  ##    ##    ##  ",
            "  ##    ##    ##  ",
            "    ##  ##  ##    ",
            "    ##  ##  ##    ",
            "                  ",
            "                  ",
            "######      ######",
            "######      ######",
            "                  ",
            "                  ",
            "    ##  ##  ##    ",
            "    ##  ##  ##    ",
            "  ##    ##    ##  ",
            "  ##    ##    ##  ",
            "        ##        ",
            "        ##        "
            }, {
            "      ##      ",
            "      ##      ",
            "  ##  ##  ##  ",
            "  ##  ##  ##  ",
            "              ",
            "              ",
            "####      ####",
            "####      ####",
            "              ",
            "              ",
            "  ##  ##  ##  ",
            "  ##  ##  ##  ",
            "      ##      ",
            "      ##      "
            }, {
            "  ##  ",
            "  ##  ",
            "##  ##",
            "##  ##",
            "  ##  ",
            "  ##  "
            }};
}
