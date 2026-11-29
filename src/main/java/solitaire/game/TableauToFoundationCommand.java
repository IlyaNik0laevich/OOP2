package solitaire.game;

import java.util.ArrayList;
import java.util.List;
import solitaire.model.Board;
import solitaire.model.Card;
import solitaire.model.IllegalMoveException;
import solitaire.model.Suit;
import solitaire.model.Tableau;

/** Перенос верхней карты столбца в дом её масти с авто-вскрытием закрытой карты. */
public final class TableauToFoundationCommand implements MoveCommand {

    private final int fromTableau;
    private Suit movedSuit;
    private boolean flipped;
    private boolean executed;

    /**
     * Создаёт команду переноса из столбца в дом.
     *
     * @param fromTableau индекс столбца-источника (0..6)
     * @throws IllegalMoveException если индекс вне диапазона
     */
    public TableauToFoundationCommand(int fromTableau) {
        if (fromTableau < 0 || fromTableau >= Board.TABLEAU_COUNT) {
            throw new IllegalMoveException("Некорректный номер столбца: " + fromTableau);
        }
        this.fromTableau = fromTableau;
    }

    /**
     * Возвращает индекс столбца-источника.
     *
     * @return индекс столбца (0..6)
     */
    public int fromTableau() {
        return fromTableau;
    }

    @Override
    public boolean canExecute(Board board) {
        if (executed) {
            return false;
        }
        Tableau from = board.tableau(fromTableau);
        if (from.faceUpCount() < 1) {
            return false;
        }
        Card card = from.top().orElseThrow();
        return board.foundation(card.suit()).canAccept(card);
    }

    @Override
    public List<GameEvent> execute(Board board) {
        if (executed) {
            throw new IllegalStateException("Команда уже выполнена");
        }
        if (!canExecute(board)) {
            throw new IllegalMoveException(
                    "Нельзя переложить карту из столбца " + (fromTableau + 1) + " в дом");
        }
        Tableau from = board.tableau(fromTableau);
        Card card = from.removeRun(1).get(0);
        board.foundation(card.suit()).place(card);
        movedSuit = card.suit();

        List<GameEvent> events = new ArrayList<>(2);
        events.add(new GameEvent.CardsMoved(
                PileRef.tableau(fromTableau), PileRef.foundation(movedSuit), List.of(card)));

        flipped = false;
        if (from.needsFlip()) {
            from.flipTop();
            flipped = true;
            events.add(new GameEvent.CardFlipped(fromTableau, from.top().orElseThrow()));
        }
        executed = true;
        return List.copyOf(events);
    }

    @Override
    public void undo(Board board) {
        if (!executed) {
            throw new IllegalStateException("Команда не была выполнена");
        }
        Tableau from = board.tableau(fromTableau);
        if (flipped) {
            from.unflipTop();
            flipped = false;
        }
        Card card = board.foundation(movedSuit).removeTop();
        from.placeRun(List.of(card));
        movedSuit = null;
        executed = false;
    }

    @Override
    public String describe() {
        return "Столбец " + (fromTableau + 1) + " -> Дом";
    }
}