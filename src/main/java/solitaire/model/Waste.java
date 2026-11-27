package solitaire.model;

/** Сброс: открытые карты, добранные из запаса. Играть можно только верхней картой. */
public final class Waste extends Pile {

    /**
     * Кладёт карту в сброс.
     *
     * @param card карта
     */
    public void place(Card card) {
        push(card);
    }

    /**
     * Снимает верхнюю карту сброса.
     *
     * @return снятая карта
     * @throws IllegalMoveException если сброс пуст
     */
    public Card removeTop() {
        return pop();
    }
}
