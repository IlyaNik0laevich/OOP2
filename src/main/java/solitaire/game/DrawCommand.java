package solitaire.game;

import java.util.ArrayList;
import java.util.List;
import solitaire.model.Board;
import solitaire.model.Card;
import solitaire.model.IllegalMoveException;

/** Команда добора от одной до {@code count} карт из запаса в сброс. */
public final class DrawCommand implements MoveCommand {

    private final int count;
    private int actualDrawn;
    private boolean executed;

    /**
     * Создаёт команду добора.
     *
     * @param count сколько карт пытаться добрать (обычно 1 или 3)
     * @throws IllegalMoveException если {@code count < 1}
     */
    public DrawCommand(int count) {
        if (count < 1) {
            throw new IllegalMoveException("Число добираемых карт должно быть не меньше 1: " + count);
        }
        this.count = count;
    }

    /**
     * Возвращает запрошенное число карт для добора.
     *
     * @return запрошенное количество карт
     */
    public int count() {
        return count;
    }

    @Override
    public boolean canExecute(Board board) {
        return !executed && !board.stock().isEmpty();
    }

    @Override
    public List<GameEvent> execute(Board board) {
        if (executed) {
            throw new IllegalStateException("Команда уже выполнена");
        }
        if (board.stock().isEmpty()) {
            throw new IllegalMoveException("Нельзя добрать карту: запас пуст");
        }
        int toDraw = Math.min(count, board.stock().size());
        List<Card> drawn = new ArrayList<>(toDraw);
        for (int i = 0; i < toDraw; i++) {
            Card card = board.stock().draw();
            board.waste().place(card);
            drawn.add(card);
        }
        actualDrawn = toDraw;
        executed = true;
        return List.of(new GameEvent.StockDrawn(drawn));
    }

    @Override
    public void undo(Board board) {
        if (!executed) {
            throw new IllegalStateException("Команда не была выполнена");
        }
        for (int i = 0; i < actualDrawn; i++) {
            board.stock().place(board.waste().removeTop());
        }
        actualDrawn = 0;
        executed = false;
    }

    @Override
    public String describe() {
        return "Добор из запаса (" + count + ")";
    }
}