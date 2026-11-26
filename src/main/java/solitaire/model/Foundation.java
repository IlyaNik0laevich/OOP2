package solitaire.model;

import java.util.Objects;
import java.util.Optional;

/** Дом: стопка одной масти, которая растёт от туза до короля. */
public final class Foundation extends Pile {

    private final Suit suit;

    /**
     * Создаёт пустой дом для масти.
     *
     * @param suit масть дома, не {@code null}
     */
    public Foundation(Suit suit) {
        this.suit = Objects.requireNonNull(suit, "suit");
    }

    /**
     * Возвращает масть дома.
     *
     * @return масть
     */
    public Suit suit() {
        return suit;
    }

    /**
     * Возвращает достоинство, которое дом ждёт следующим.
     *
     * @return туз для пустого дома, следующее по старшинству достоинство или пустое значение,
     *         если дом полон
     */
    public Optional<Rank> nextRank() {
        if (isEmpty()) {
            return Optional.of(Rank.ACE);
        }
        return top().orElseThrow().rank().next();
    }

    /**
     * Возвращает карту, которую дом ждёт следующей.
     *
     * @return следующая карта или пустое значение, если дом полон
     */
    public Optional<Card> nextCard() {
        return nextRank().map(rank -> new Card(rank, suit));
    }

    /**
     * Правило дома: принимается ровно следующая карта своей масти.
     *
     * @param card проверяемая карта
     * @return {@code true}, если карту можно положить
     */
    public boolean canAccept(Card card) {
        return nextCard().filter(card::equals).isPresent();
    }

    /**
     * Кладёт карту в дом. Правила не проверяет: вызывающий обязан убедиться,
     * что {@link #canAccept(Card)} вернул {@code true}.
     *
     * @param card карта
     */
    public void place(Card card) {
        push(card);
    }

    /**
     * Снимает верхнюю карту дома.
     *
     * @return снятая карта
     * @throws IllegalMoveException если дом пуст
     */
    public Card removeTop() {
        return pop();
    }

    /**
     * Проверяет, собрана ли вся масть.
     *
     * @return {@code true}, если в доме 13 карт
     */
    public boolean isComplete() {
        return size() == Rank.values().length;
    }
}
