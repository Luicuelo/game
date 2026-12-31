package engine;

import engine.Sound.Instrument;
import engine.Sound.Note;
import engine.Sound.Tune;

/** The words of the end of the game: they grow, with a sad scale going down, and stay there. */
public final class GameOver extends Entity {
    /** The pieces: the words while they grow, one size per frame, and at their full size. */
    private enum Part { GROWING, BIG }

    private static final String WORDS = "GAME OVER";
    /** Ticks that each size is seen, and each note lasts. */
    private static final int SIZE_TICKS = 15;

    /** The states: hidden while the game goes on, growing up to six times their size, and still. */
    enum State implements Entity.State {
        HIDDEN(0), GROWING(6 * SIZE_TICKS), BIG(0);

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
            return BIG;
        }
    }

    /** A minor scale going down, one note per size. */
    private final Tune lament = new Tune(Instrument.TROMBONE, 200,
            Note.C.hz(5), Note.A_SHARP.hz(4), Note.G_SHARP.hz(4), Note.G.hz(4), Note.F.hz(4), Note.D_SHARP.hz(4));

    private final Sound sound;

    public GameOver(CellGrid cells, Sound sound) {
        super(cells, 1, 0);    // it never moves
        this.sound = sound;
        addPiece(Part.GROWING, SpriteBuilder.text(WORDS, Palette.RED, 1, 2, 3, 4, 5, 6), 0, 0, SIZE_TICKS);
        addPiece(Part.BIG, SpriteBuilder.text(WORDS, Palette.RED, 6), 0, 0);
        place(cells.columns() / 2, cells.rows() / 2);
        setState(State.HIDDEN);
    }

    /** The words come out, only once. */
    public void show() {
        if (state() == State.HIDDEN) {
            setState(State.GROWING);
        }
    }

    @Override
    protected void enter(Entity.State next) {
        switch ((State) next) {
            case HIDDEN -> showOnly();    // nothing
            case GROWING -> showOnly(Part.GROWING);
            case BIG -> {
                showOnly(Part.BIG);
                sound.slide(Instrument.TROMBONE, Note.D.hz(4), Note.C.hz(4), 1000);    // the last sob
            }
        }
    }

    /** While the words grow, a note sounds with each new size. */
    @Override
    public boolean step(long iterations) {
        if (state() == State.GROWING && stateTicks() % SIZE_TICKS == 0) {
            lament.playNext(sound);
        }
        return super.step(iterations);
    }
}
