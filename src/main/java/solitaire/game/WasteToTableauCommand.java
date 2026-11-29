package solitaire.game;

import java.util.List;
import solitaire.model.Board;
import solitaire.model.Card;
import solitaire.model.IllegalMoveException;
import solitaire.model.Tableau;

/** Перенос верхней карты сброса в указанный столбец. */
public final class WasteToTableauCommand implements MoveCommand {

    private final int targetTableau;
    private boolean executed;

    /**
     * Создаёт команду переноса из сброса в столбец.
     *
     * @param targetTableau индекс целевого столбца (0..6)
     * @throws IllegalMoveException если индекс вне диапазона
     */
    public WasteToTableauCommand(int targetTableau) {
        if (targetTableau < 0 || targetTableau >= Board.TABLEAU_COUNT) {
            throw new IllegalMoveException("Некорректный номер столбца: " + targetTableau);
        }
        this.targetTableau = targetTableau;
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
        if (executed || board.waste().isEmpty()) {
            return false;
        }
        Card card = board.waste().top().orElseThrow();
        return board.tableau(targetTableau).canAccept(List.of(card));
    }

    @Override
    public List<GameEvent> execute(Board board) {
        if (executed) {
            throw new IllegalStateException("Команда уже выполнена");
        }
        if (!canExecute(board)) {
            throw new IllegalMoveException("Нельзя переложить карту из сброса в столбец " + (targetTableau + 1));
        }
        Card card = board.waste().removeTop();
        Tableau target = board.tableau(targetTableau);
        target.placeRun(List.of(card));
        executed = true;
        return List.of(new GameEvent.CardsMoved(
                PileRef.waste(), PileRef.tableau(targetTableau), List.of(card)));
    }

    @Override
    public void undo(Board board) {
        if (!executed) {
            throw new IllegalStateException("Команда не была выполнена");
        }
        Card card = board.tableau(targetTableau).removeRun(1).get(0);
        board.waste().place(card);
        executed = false;
    }

    @Override
    public String describe() {
        return "Сброс -> Столбец " + (targetTableau + 1);
    }
}