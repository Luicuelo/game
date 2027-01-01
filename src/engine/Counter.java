package engine;

/** A number painted straight onto the grid, with zeros on the left: a score. It is not an {@link Entity}: it neither moves nor collides. */
public final class Counter {
    private final CellGrid cells;
    private final Sprite digits;
    private final int digitCount;
    /** The cell of its corner. */
    private final int left;
    private final int top;

    /** @param digitCount digits it shows; of a longer number, only the last ones are seen */
    public Counter(CellGrid cells, Palette color, int digitCount, int left, int top) {
        this.cells = cells;
        this.digitCount = digitCount;
        this.left = left;
        this.top = top;
        digits = SpriteBuilder.digits(color, 2);
    }

    /** From the last digit to the first: the remainder of dividing by ten is the last one. */
    public void paint(int number) {
        int rest = number;
        for (int i = digitCount - 1; i >= 0; i--) {
            int column = left + i * 12;    // a digit is ten cells wide
            cells.stamp(digits, digits.bitmapOf(Direction.N, rest % 10), column, top, CellGrid.MAX_INTENSITY);
            rest /= 10;
        }
    }
}
