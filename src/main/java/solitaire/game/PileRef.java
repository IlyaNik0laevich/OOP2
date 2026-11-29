package solitaire.game;

import java.util.Objects;
import solitaire.model.Board;
import solitaire.model.IllegalMoveException;
import solitaire.model.Suit;

/**
 * Идентификатор стопки на столе. Используется в событиях и описаниях ходов,
 * чтобы не передавать наружу изменяемые ссылки на стопки.
 */
public sealed interface PileRef
        permits PileRef.StockRef, PileRef.WasteRef, PileRef.TableauRef, PileRef.FoundationRef {

    /**
     * Возвращает человекочитаемое название стопки.
     *
     * @return название стопки
     */
    String label();

    /**
     * Ссылка на запас.
     *
     * @return идентификатор запаса
     */
    static StockRef stock() {
        return StockRef.INSTANCE;
    }

    /**
     * Ссылка на сброс.
     *
     * @return идентификатор сброса
     */
    static WasteRef waste() {
        return WasteRef.INSTANCE;
    }

    /**
     * Ссылка на столбец по индексу (от 0 до 6).
     *
     * @param index индекс столбца
     * @return идентификатор столбца
     */
    static TableauRef tableau(int index) {
        return new TableauRef(index);
    }

    /**
     * Ссылка на дом заданной масти.
     *
     * @param suit масть дома
     * @return идентификатор дома
     */
    static FoundationRef foundation(Suit suit) {
        return new FoundationRef(suit);
    }

    /** Идентификатор запаса. */
    record StockRef() implements PileRef {
        private static final StockRef INSTANCE = new StockRef();

        @Override
        public String label() {
            return "запас";
        }
    }

    /** Идентификатор сброса. */
    record WasteRef() implements PileRef {
        private static final WasteRef INSTANCE = new WasteRef();

        @Override
        public String label() {
            return "сброс";
        }
    }

    /**
     * Идентификатор столбца раскладки.
     *
     * @param index номер столбца от 0 до 6
     */
    record TableauRef(int index) implements PileRef {
        /**
         * Создаёт ссылку на столбец.
         *
         * @param index номер столбца от 0 до 6
         * @throws IllegalMoveException если номер вне диапазона
         */
        public TableauRef {
            if (index < 0 || index >= Board.TABLEAU_COUNT) {
                throw new IllegalMoveException("Некорректный номер столбца: " + index);
            }
        }

        @Override
        public String label() {
            return "столбец " + (index + 1);
        }
    }

    /**
     * Идентификатор дома.
     *
     * @param suit масть дома
     */
    record FoundationRef(Suit suit) implements PileRef {
        /**
         * Создаёт ссылку на дом.
         *
         * @param suit масть, не {@code null}
         */
        public FoundationRef {
            Objects.requireNonNull(suit, "suit");
        }

        @Override
        public String label() {
            return "дом " + suit.symbol();
        }
    }
}