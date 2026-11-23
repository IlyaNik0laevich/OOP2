package solitaire.model;

/** Масть игральной карты. Порядок констант задаёт порядок сравнения мастей. */
public enum Suit {
    /** Трефы. */
    CLUBS("♣", Color.BLACK),
    /** Бубны. */
    DIAMONDS("♦", Color.RED),
    /** Червы. */
    HEARTS("♥", Color.RED),
    /** Пики. */
    SPADES("♠", Color.BLACK);

    private final String symbol;
    private final Color color;

    Suit(String symbol, Color color) {
        this.symbol = symbol;
        this.color = color;
    }

    /**
     * Возвращает символ масти для вывода.
     *
     * @return символ масти
     */
    public String symbol() {
        return symbol;
    }

    /**
     * Возвращает цвет масти.
     *
     * @return красный или чёрный цвет
     */
    public Color color() {
        return color;
    }
}
