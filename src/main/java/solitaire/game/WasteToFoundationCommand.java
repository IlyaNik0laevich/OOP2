package solitaire.game;

import java.util.List;
import solitaire.model.Board;
import solitaire.model.Card;
import solitaire.model.IllegalMoveException;
import solitaire.model.Suit;

/** Перенос верхней карты сброса в дом её масти. */
public final class WasteToFoundationCommand implements MoveCommand {

    private Suit movedSuit;
    private boolean executed;

    @Override
    public boolean canExecute(Board board) {
        if (executed || board.waste().isEmpty()) {
            return false;
        }
        Card card = board.waste().top().orElseThrow();
        return board.foundation(card.suit()).canAccept(card);
    }

    @Override
    public List<GameEvent> execute(Board board) {
        if (executed) {
            throw new IllegalStateException("Команда уже выполнена");
        }
        if (!canExecute(board)) {
            throw new IllegalMoveException("Нельзя переложить верхнюю карту сброса в дом");
        }
        Card card = board.waste().removeTop();
        board.foundation(card.suit()).place(card);
        movedSuit = card.suit();
        executed = true;
        return List.of(new GameEvent.CardsMoved(
                PileRef.waste(), PileRef.foundation(movedSuit), List.of(card)));
    }

    @Override
    public void undo(Board board) {
        if (!executed) {
            throw new IllegalStateException("Команда не была выполнена");
        }
        Card card = board.foundation(movedSuit).removeTop();
        board.waste().place(card);
        movedSuit = null;
        executed = false;
    }

    @Override
    public String describe() {
        return "Сброс -> Дом";
    }
}