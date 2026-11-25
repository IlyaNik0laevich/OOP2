package solitaire.model;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

/**
 * Базовая стопка карт. Реализована как стек на {@link ArrayDeque}: голова очереди — верхняя карта.
 * Изменять содержимое можно только через методы наследников, которые не дают нарушить инварианты.
 */
public abstract class Pile {

    private final Deque<Card> stack = new ArrayDeque<>();

    /**
     * Возвращает число карт в стопке.
     *
     * @return количество карт
     */
    public int size() {
        return stack.size();
    }

    /**
     * Проверяет, пуста ли стопка.
     *
     * @return {@code true}, если карт нет
     */
    public boolean isEmpty() {
        return stack.isEmpty();
    }

    /**
     * Возвращает верхнюю карту, не снимая её.
     *
     * @return верхняя карта или пустое значение, если стопка пуста
     */
    public Optional<Card> top() {
        return Optional.ofNullable(stack.peek());
    }

    /**
     * Возвращает все карты снизу вверх.
     *
     * @return неизменяемая копия содержимого; последняя карта списка — верхняя
     */
    public List<Card> cards() {
        List<Card> result = new ArrayList<>(stack.size());
        stack.descendingIterator().forEachRemaining(result::add);
        return List.copyOf(result);
    }

    /**
     * Кладёт карту наверх без проверки правил.
     *
     * @param card карта
     */
    protected void push(Card card) {
        stack.push(card);
    }

    /**
     * Снимает верхнюю карту.
     *
     * @return снятая карта
     * @throws IllegalMoveException если стопка пуста
     */
    protected Card pop() {
        if (stack.isEmpty()) {
            throw new IllegalMoveException("Стопка пуста");
        }
        return stack.pop();
    }
}
