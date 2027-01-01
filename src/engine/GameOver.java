package engine;

import java.util.ArrayList;
import java.util.List;

import engine.Sound.Instrument;
import engine.Sound.Note;
import engine.Sound.Tune;

/**
 * The words of the end of the game: they grow, with a sad scale going down, and stay there. Each
 * letter is an entity; here they go together.
 */
public final class GameOver {
    private static final String WORDS = "GAME OVER";
    /** The sizes, one after another: cells of the world per cell of the drawing. */
    private static final int[] SCALES = {1, 2, 3, 4, 5, 6};
    /** Ticks that each size is seen. */
    private static final int SIZE_TICKS = 10;

    private final List<Letter> letters = new ArrayList<>();

    public GameOver(CellGrid cells, Sound sound) {
        for (int i = 0; i < WORDS.length(); i++) {
            if (WORDS.charAt(i) != ' ') {
                // They all change at the same time, so only the first one is heard.
                letters.add(new Letter(cells, i == 0 ? sound : Sound.SILENT, WORDS.charAt(i), i - WORDS.length() / 2));
            }
        }
    }

    /** The letters, to paint them. */
    public List<? extends Entity> letters() {
        return letters;
    }

    /** The words come out, only once. */
    public void show() {
        for (Letter letter : letters) {
            if (letter.state() == Letter.State.HIDDEN) {
                letter.setState(Letter.State.GROWING);
            }
        }
    }

    /** One tick of all the letters. */
    public void step(long iterations) {
        for (Letter letter : letters) {
            letter.step(iterations);
        }
    }

    /**
     * A letter. It grows because its sprite has a frame for each size. With each new one it moves away
     * from the centre, to make room for the others, and a note sounds.
     */
    private static final class Letter extends Entity {
        /** The pieces: the letter while it grows, one size per frame, and at its full size. */
        private enum Part { GROWING, BIG }

        /** The states, in order: hidden while the game goes on, growing through all the sizes, and still for ever. */
        enum State implements Entity.State {
            HIDDEN(0), GROWING(SCALES.length * SIZE_TICKS), STILL(0);

            private final int ticks;

            State(int ticks) {
                this.ticks = ticks;
            }

            @Override
            public int duration() {
                return ticks;
            }

            @Override
            public State nextState() {
                return STILL;
            }
        }

        /** A minor scale going down, one note per size, each one a little shorter than the size. */
        private final Tune lament = new Tune(Instrument.TROMBONE, 130,
                Note.C.hz(5), Note.A_SHARP.hz(4), Note.G_SHARP.hz(4), Note.G.hz(4), Note.F.hz(4), Note.D_SHARP.hz(4));

        private final Sound sound;
        /** Its place in the words, counted from the middle one: negative to the left. */
        private final int place;

        private Letter(CellGrid cells, Sound sound, char letter, int place) {
            super(cells, 1, 0);    // its pilot never moves it: it is placed with each size
            this.sound = sound;
            this.place = place;
            addPiece(Part.GROWING, SpriteBuilder.letter(letter, Palette.RED, SCALES), 0, 0, SIZE_TICKS);
            addPiece(Part.BIG, SpriteBuilder.letter(letter, Palette.RED, SCALES[SCALES.length - 1]), 0, 0);
            setState(State.HIDDEN);
        }

        @Override
        protected void enter(Entity.State next) {
            switch ((State) next) {
                case HIDDEN -> showOnly();    // nothing
                case GROWING -> {
                    showOnly(Part.GROWING);
                    fitSize();    // the first one
                }
                case STILL -> {
                    showOnly(Part.BIG);    // where it was
                    sound.slide(Instrument.TROMBONE, Note.D.hz(4), Note.C.hz(4), 1000);    // the last sob
                }
            }
        }

        @Override
        public boolean step(long iterations) {
            int lastFrame = frame(Part.GROWING);
            boolean moved = super.step(iterations);
            if (state() == State.GROWING && frame(Part.GROWING) != lastFrame) {
                fitSize();
            }
            return moved;
        }

        /** Puts it where it goes in the words at the size it has now, with the words in the middle of the world, and plays the note of that size. */
        private void fitSize() {
            int scale = SCALES[frame(Part.GROWING)];
            int width = 6 * scale;    // five cells of the drawing and one of space
            place(cells.columns() / 2 + place * width, cells.rows() / 2);
            lament.playNext(sound);
        }
    }
}
