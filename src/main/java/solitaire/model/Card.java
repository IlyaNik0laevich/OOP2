package solitaire.model;

import java.util.Comparator;
import java.util.Objects;

/**
 * Игральная карта. Неизменяема; равенство определяется достоинством и мастью.
 * Естественный порядок: сначала по достоинству, затем по масти.
 *
 * @param rank достоинство карты
 * @param suit масть карты
 */
public record Card(Rank rank, Suit suit) implements Comparable<Card> {

    /** Компаратор: сначала достоинство, затем масть. */
    public static final Comparator<Card> BY_RANK_THEN_SUIT =
            Comparator.comparing(Card::rank).thenComparing(Card::suit);

    /**
     * Создаёт карту.
     *
     * @param rank достоинство, не {@code null}
     * @param suit масть, не {@code null}
     */
    public Card {
        Objects.requireNonNull(rank, "rank");
        Objects.requireNonNull(suit, "suit");
    }

    /**
     * Возвращает цвет карты.
     *
     * @return цвет её масти
     */
    public Color color() {
        return suit.color();
    }

    /**
     * Проверяет, что цвета двух карт различны.
     *
     * @param other вторая карта
     * @return {@code true}, если одна красная, а другая чёрная
     */
    public boolean isOppositeColorTo(Card other) {
        return color() != other.color();
    }

    @Override
    public int compareTo(Card other) {
        return BY_RANK_THEN_SUIT.compare(this, other);
    }

    @Override
    public String toString() {
        return rank.label() + suit.symbol();
    }
}
