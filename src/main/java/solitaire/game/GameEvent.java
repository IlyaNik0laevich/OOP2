package solitaire.game;

import java.util.List;
import java.util.Objects;
import solitaire.model.Card;

/**
 * Событие партии. Механика не печатает в консоль — вместо этого возвращает список событий,
 * который слой вывода форматирует в журнал.
 */
public sealed interface GameEvent
        permits GameEvent.StockDrawn,
        GameEvent.StockRecycled,
        GameEvent.CardsMoved,
        GameEvent.CardFlipped,
        GameEvent.AutoCollectCompleted,
        GameEvent.MoveUndone,
        GameEvent.MoveRedone,
        GameEvent.GameWon,
        GameEvent.GameStuck {

    /**
     * Из запаса в сброс добраны карты.
     *
     * @param cards добранные карты в порядке снятия
     */
    record StockDrawn(List<Card> cards) implements GameEvent {
        /** Создаёт событие добора. */
        public StockDrawn {
            cards = List.copyOf(cards);
        }
    }

    /**
     * Сброс пересобран обратно в запас.
     *
     * @param cardCount число возвращённых в запас карт
     */
    record StockRecycled(int cardCount) implements GameEvent {
    }

    /**
     * Карта или стопка перенесена между стопками.
     *
     * @param from  откуда перенесли
     * @param to    куда перенесли
     * @param cards перенесённые карты снизу вверх
     */
    record CardsMoved(PileRef from, PileRef to, List<Card> cards) implements GameEvent {
        /** Создаёт событие переноса карт. */
        public CardsMoved {
            Objects.requireNonNull(from, "from");
            Objects.requireNonNull(to, "to");
            cards = List.copyOf(cards);
        }
    }

    /**
     * В столбце вскрылась закрытая карта.
     *
     * @param tableauIndex индекс столбца (0..6)
     * @param card         вскрытая карта
     */
    record CardFlipped(int tableauIndex, Card card) implements GameEvent {
        /** Создаёт событие вскрытия карты. */
        public CardFlipped {
            Objects.requireNonNull(card, "card");
        }
    }

    /**
     * Завершён автосбор карт в дом.
     *
     * @param movedCount сколько карт отправлено в дом
     */
    record AutoCollectCompleted(int movedCount) implements GameEvent {
    }

    /**
     * Отменён последний ход.
     *
     * @param moveDescription описание отменённого хода
     */
    record MoveUndone(String moveDescription) implements GameEvent {
        /** Создаёт событие отмены. */
        public MoveUndone {
            Objects.requireNonNull(moveDescription, "moveDescription");
        }
    }

    /**
     * Повторён ранее отменённый ход.
     *
     * @param moveDescription описание повторённого хода
     */
    record MoveRedone(String moveDescription) implements GameEvent {
        /** Создаёт событие повтора. */
        public MoveRedone {
            Objects.requireNonNull(moveDescription, "moveDescription");
        }
    }

    /**
     * Партия выиграна: все четыре дома собраны.
     *
     * @param moveCount число выполненных ходов
     */
    record GameWon(int moveCount) implements GameEvent {
    }

    /**
     * Партия зашла в тупик: полезных допустимых ходов не осталось.
     *
     * @param moveCount число выполненных ходов
     */
    record GameStuck(int moveCount) implements GameEvent {
    }
}