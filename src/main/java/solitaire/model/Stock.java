package solitaire.model;

/** Запас: карты рубашкой вверх, из которых игрок добирает карты в сброс. */
public final class Stock extends Pile {

    /**
     * Кладёт карту в запас.
     *
     * @param card карта
     */
    public void place(Card card) {
        push(card);
    }

    /**
     * Снимает верхнюю карту запаса.
     *
     * @return снятая карта
     * @throws IllegalMoveException если запас пуст
     */
    public Card draw() {
        return pop();
    }
}
