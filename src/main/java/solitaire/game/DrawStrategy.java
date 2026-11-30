package solitaire.game;

import java.util.Optional;
import java.util.Set;
import solitaire.model.Board;
import solitaire.model.Card;

/**
 * Стратегия работы с запасом и сбросом (паттерн Strategy).
 * Определяет, сколько карт добирается за один ход и какие карты запаса/сброса
 * достижимы перебором при проверке тупика.
 */
public interface DrawStrategy {

    /**
     * Возвращает максимальное число карт, добираемых за один ход.
     *
     * @return число карт (например, 1 или 3)
     */
    int drawCount();

    /**
     * Возвращает название стратегии для отображения.
     *
     * @return название режима добора
     */
    String name();

    /**
     * Возвращает следующую команду для запаса: добор карт или пересборку сброса.
     *
     * @param board текущая раскладка
     * @return команду для выполнения или пустое значение, если и запас, и сброс пусты
     */
    default Optional<MoveCommand> nextStockCommand(Board board) {
        if (!board.stock().isEmpty()) {
            return Optional.of(new DrawCommand(drawCount()));
        }
        if (!board.waste().isEmpty()) {
            return Optional.of(new RecycleStockCommand());
        }
        return Optional.empty();
    }

    /**
     * Возвращает множество карт из запаса и сброса, которые могут оказаться
     * наверху сброса при неограниченной прокрутке запаса в данном режиме.
     *
     * @param board текущая раскладка
     * @return неизменяемое множество достижимых карт
     */
    Set<Card> reachableStockWasteCards(Board board);
}