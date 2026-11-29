package solitaire.game;

import java.util.List;
import java.util.Objects;
import solitaire.model.Board;
import solitaire.model.Card;
import solitaire.model.Foundation;
import solitaire.model.IllegalMoveException;
import solitaire.model.Suit;

/** Возврат верхней карты из дома обратно в столбец. */
public final class FoundationToTableauCommand implements MoveCommand {

    private final Suit suit;
    private final int targetTableau;
    private boolean executed;

    /**
     * Создаёт команду возврата карты из дома в столбец.
     *
     * @param suit          масть дома, не {@code null}
     * @param targetTableau индекс целевого столбца (0..6)
     * @throws IllegalMoveException если индекс столбца вне диапазона
     */
    public FoundationToTableauCommand(Suit suit, int targetTableau) {
        this.suit = Objects.requireNonNull(suit, "suit");
        if (targetTableau < 0 || targetTableau >= Board.TABLEAU_COUNT) {
            throw new IllegalMoveException("Некорректный номер столбца: " + targetTableau);
        }
        this.targetTableau = targetTableau;
    }

    /**
     * Возвращает масть дома-источника.
     *
     * @return масть
     */
    public Suit suit() {
        return suit;
    }

    /**
     * Возвращает индекс целевого столбца.
     *
     * @return индекс столбца (0..6)
     */
    public int targetTableau() {
        return targetTableau;
    }

    @Override
    public boolean canExecute(Board board) {
        if (executed) {
            return false;
        }
        Foundation foundation = board.foundation(suit);
        if (foundation.isEmpty()) {
            return false;
        }
        Card card = foundation.top().orElseThrow();
        return board.tableau(targetTableau).canAccept(List.of(card));
    }

    @Override
    public List<GameEvent> execute(Board board) {
        if (executed) {
            throw new IllegalStateException("Команда уже выполнена");
        }
        if (!canExecute(board)) {
            throw new IllegalMoveException("Нельзя вернуть карту из дома "
                    + suit.symbol() + " в столбец " + (targetTableau + 1));
        }
        Card card = board.foundation(suit).removeTop();
        board.tableau(targetTableau).placeRun(List.of(card));
        executed = true;
        return List.of(new GameEvent.CardsMoved(
                PileRef.foundation(suit), PileRef.tableau(targetTableau), List.of(card)));
    }

    @Override
    public void undo(Board board) {
        if (!executed) {
            throw new IllegalStateException("Команда не была выполнена");
        }
        Card card = board.tableau(targetTableau).removeRun(1).get(0);
        board.foundation(suit).place(card);
        executed = false;
    }

    @Override
    public String describe() {
        return "Дом " + suit.symbol() + " -> Столбец " + (targetTableau + 1);
    }
}