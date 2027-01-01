package marsh;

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
 * In {@link #MARSH} each character is a square of the ground; {@link MarshSimulation} says what each one means.
 */
final class Drawings {
    private Drawings() {
    }

    /**
     * The tank, pointing north: two tracks, a round turret and a short cannon. The tracks have fainter stripes,
     * two cells thick to stand the turns, and in the second frame they change places, so that they seem to roll.
     */
    static final String[][] TANK = {{
            "     ###     ",
            "     ###     ",
            "###  ###  ###",
            "###  ###  ###",
            "XXXXX###XXXXX",
            "XXXX#####XXXX",
            "###X##*##X###",
            "###X#***#X###",
            "XXXX##*##XXXX",
            "XXXX#####XXXX",
            "###XXXXXXX###",
            "###       ###",
            "XXX       XXX"
    }, {
            "     ###     ",
            "     ###     ",
            "XXX  ###  XXX",
            "XXX  ###  XXX",
            "###XX###XX###",
            "###X#####X###",
            "XXXX##*##XXXX",
            "XXXX#***#XXXX",
            "###X##*##X###",
            "###X#####X###",
            "XXXXXXXXXXXXX",
            "XXX       XXX",
            "###       ###"
    }};

    /** The shell: a ball. */
    static final String[] SHELL = {
            "###",
            "###",
            "###"
    };

    /** The marsh: ruins (#) and ponds (~), with a thick wall above for the scores. */
    static final String[] MARSH = {
            "########################################",
            "########################################",
            "#                                      #",
            "#                          ~~~~        #",
            "#    #######              ~~~~~~~      #",
            "#    #                   ~~~~~~~~~     #",
            "#    #                    ~~~~~~~      #",
            "#    #       ##             ~~~        #",
            "#            ##                        #",
            "#                                      #",
            "#                                 #    #",
            "#                       #         #    #",
            "#   ~~~                 #         #    #",
            "#  ~~~~~                #      ####    #",
            "#  ~~~~~~                              #",
            "#   ~~~~~~                             #",
            "#     ~~~                              #",
            "#             ####                     #",
            "#                #                     #",
            "#                #        ~~           #",
            "#                        ~~~~    ##    #",
            "#    ##                   ~~     ##    #",
            "#     ##                               #",
            "#      ##                              #",
            "#       ##        ~~~                  #",
            "#        ##      ~~~~~     ########    #",
            "#                 ~~~                  #",
            "#                                      #",
            "#                                      #",
            "########################################"
    };
}
