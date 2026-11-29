package solitaire.game;

import java.util.List;
import solitaire.model.Board;
import solitaire.model.IllegalMoveException;

/** Команда пересборки сброса обратно в пустой запас с сохранением порядка карт. */
public final class RecycleStockCommand implements MoveCommand {

    private int recycledCount;
    private boolean executed;

    @Override
    public boolean canExecute(Board board) {
        return !executed && board.stock().isEmpty() && !board.waste().isEmpty();
    }

    @Override
    public List<GameEvent> execute(Board board) {
        if (executed) {
            throw new IllegalStateException("Команда уже выполнена");
        }
        if (!board.stock().isEmpty()) {
            throw new IllegalMoveException("Нельзя пересобрать сброс: в запасе ещё есть карты");
        }
        if (board.waste().isEmpty()) {
            throw new IllegalMoveException("Нельзя пересобрать сброс: сброс пуст");
        }
        int count = 0;
        while (!board.waste().isEmpty()) {
            board.stock().place(board.waste().removeTop());
            count++;
        }
        recycledCount = count;
        executed = true;
        return List.of(new GameEvent.StockRecycled(count));
    }

    @Override
    public void undo(Board board) {
        if (!executed) {
            throw new IllegalStateException("Команда не была выполнена");
        }
        for (int i = 0; i < recycledCount; i++) {
            board.waste().place(board.stock().draw());
        }
        recycledCount = 0;
        executed = false;
    }

    @Override
    public String describe() {
        return "Пересборка сброса в запас";
    }
}