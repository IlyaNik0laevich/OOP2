package solitaire.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Столбец раскладки. Нижние {@code hiddenCount()} карт лежат рубашкой вверх,
 * остальные открыты и всегда образуют убывающую последовательность с чередованием цвета.
 */
public final class Tableau extends Pile {

    private int hidden;

    /**
     * Кладёт карту рубашкой вверх. Используется только при раздаче.
     *
     * @param card карта
     * @throws IllegalMoveException если в столбце уже есть открытые карты
     */
    public void dealFaceDown(Card card) {
        if (faceUpCount() > 0) {
            throw new IllegalMoveException("Нельзя положить закрытую карту поверх открытых");
        }
        push(card);
        hidden++;
    }

    /**
     * Возвращает число закрытых карт.
     *
     * @return количество карт рубашкой вверх
     */
    public int hiddenCount() {
        return hidden;
    }

    /**
     * Возвращает число открытых карт.
     *
     * @return количество карт лицом вверх
     */
    public int faceUpCount() {
        return size() - hidden;
    }

    /**
     * Возвращает открытые карты снизу вверх.
     *
     * @return неизменяемый список открытых карт
     */
    public List<Card> faceUpCards() {
        return cards().subList(hidden, size());
    }

    /**
     * Правило снятия: можно взять от одной карты до всех открытых.
     *
     * @param count сколько карт сверху снимаем
     * @return {@code true}, если столько открытых карт есть
     */
    public boolean canRemove(int count) {
        return count >= 1 && count <= faceUpCount();
    }

    /**
     * Снимает стопку открытых карт сверху.
     *
     * @param count сколько карт снять
     * @return снятые карты снизу вверх
     * @throws IllegalMoveException если {@link #canRemove(int)} возвращает {@code false}
     */
    public List<Card> removeRun(int count) {
        if (!canRemove(count)) {
            throw new IllegalMoveException(
                    "Нельзя снять " + count + " карт: открыто " + faceUpCount());
        }
        List<Card> run = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            run.add(pop());
        }
        Collections.reverse(run);
        return List.copyOf(run);
    }

    /**
     * Правило приёма: на пустое место ложится король, на карту ложится карта
     * на единицу младше и другого цвета. Стопка должна образовывать корректную
     * убывающую последовательность с чередованием цвета. На закрытую карту класть нельзя.
     *
     * @param run кладёмая стопка снизу вверх
     * @return {@code true}, если стопку можно положить
     */
    public boolean canAccept(List<Card> run) {
        if (run.isEmpty() || needsFlip() || !isValidRun(run)) {
            return false;
        }
        Card first = run.get(0);
        if (isEmpty()) {
            return first.rank() == Rank.KING;
        }
        Card top = top().orElseThrow();
        return first.rank().isDirectlyBelow(top.rank()) && first.isOppositeColorTo(top);
    }
    private static boolean isValidRun(List<Card> run) {
        for (int i = 1; i < run.size(); i++) {
            Card prev = run.get(i - 1);
            Card curr = run.get(i);
            if (!curr.rank().isDirectlyBelow(prev.rank()) || !curr.isOppositeColorTo(prev)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Кладёт стопку открытых карт сверху. Правила не проверяет: вызывающий обязан
     * убедиться, что {@link #canAccept(List)} вернул {@code true}
     * (кроме отмены хода, которая восстанавливает прежнее состояние).
     *
     * @param run карты снизу вверх
     */
    public void placeRun(List<Card> run) {
        run.forEach(this::push);
    }

    /**
     * Проверяет, что все оставшиеся карты закрыты и верхнюю нужно вскрыть.
     *
     * @return {@code true}, если нужно вскрытие
     */
    public boolean needsFlip() {
        return !isEmpty() && hidden == size();
    }

    /**
     * Вскрывает верхнюю карту.
     *
     * @throws IllegalMoveException если вскрывать нечего
     */
    public void flipTop() {
        if (!needsFlip()) {
            throw new IllegalMoveException("Нечего вскрывать: верхняя карта уже открыта");
        }
        hidden--;
    }

    /**
     * Закрывает верхнюю карту обратно. Нужно только для отмены {@link #flipTop()}.
     *
     * @throws IllegalMoveException если такое закрытие не соответствует отмене вскрытия
     */
    public void unflipTop() {
        if (isEmpty() || hidden != size() - 1) {
            throw new IllegalMoveException("Нельзя закрыть карту: столбец не в состоянии после вскрытия");
        }
        hidden++;
    }
}
