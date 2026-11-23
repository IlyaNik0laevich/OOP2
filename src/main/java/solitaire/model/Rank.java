package solitaire.model;

import java.util.Optional;

/** Достоинство карты от туза до короля. Порядок констант совпадает с порядком в пасьянсе. */
public enum Rank {
    /** Туз. */
    ACE(1, "A"),
    /** Двойка. */
    TWO(2, "2"),
    /** Тройка. */
    THREE(3, "3"),
    /** Четвёрка. */
    FOUR(4, "4"),
    /** Пятёрка. */
    FIVE(5, "5"),
    /** Шестёрка. */
    SIX(6, "6"),
    /** Семёрка. */
    SEVEN(7, "7"),
    /** Восьмёрка. */
    EIGHT(8, "8"),
    /** Девятка. */
    NINE(9, "9"),
    /** Десятка. */
    TEN(10, "10"),
    /** Валет. */
    JACK(11, "J"),
    /** Дама. */
    QUEEN(12, "Q"),
    /** Король. */
    KING(13, "K");

    private final int value;
    private final String label;

    Rank(int value, String label) {
        this.value = value;
        this.label = label;
    }

    /**
     * Возвращает числовое значение достоинства (туз = 1, король = 13).
     *
     * @return число от 1 до 13
     */
    public int value() {
        return value;
    }

    /**
     * Возвращает короткое обозначение для вывода.
     *
     * @return например {@code "A"}, {@code "10"}, {@code "K"}
     */
    public String label() {
        return label;
    }

    /**
     * Проверяет, что это достоинство ровно на один ниже заданного.
     * Например, шестёрка «ровно ниже» семёрки.
     *
     * @param other достоинство, с которым сравниваем
     * @return {@code true}, если {@code other} старше на единицу
     */
    public boolean isDirectlyBelow(Rank other) {
        return value + 1 == other.value;
    }

    /**
     * Возвращает следующее по старшинству достоинство.
     *
     * @return следующее достоинство или пустое значение для короля
     */
    public Optional<Rank> next() {
        return this == KING ? Optional.empty() : Optional.of(values()[ordinal() + 1]);
    }
}
