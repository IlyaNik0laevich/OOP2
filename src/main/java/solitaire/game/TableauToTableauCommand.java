package solitaire.game;

import java.util.ArrayList;
import java.util.List;
import solitaire.model.Board;
import solitaire.model.Card;
import solitaire.model.IllegalMoveException;
import solitaire.model.Tableau;

/** Перенос одной или нескольких открытых карт из одного столбца в другой с авто-вскрытием. */
public final class TableauToTableauCommand implements MoveCommand {

    private final int fromTableau;
    private final int toTableau;
    private final int cardCount;
    private boolean flipped;
    private boolean executed;

    /**
     * Создаёт команду переноса стопки между столбцами.
     *
     * @param fromTableau индекс столбца-источника (0..6)
     * @param toTableau   индекс целевого столбца (0..6)
     * @param cardCount   число переносимых открытых карт (не меньше 1)
     * @throws IllegalMoveException если индексы некорректны, столбцы совпадают или {@code cardCount < 1}
     */
    public TableauToTableauCommand(int fromTableau, int toTableau, int cardCount) {
        if (fromTableau < 0 || fromTableau >= Board.TABLEAU_COUNT
                || toTableau < 0 || toTableau >= Board.TABLEAU_COUNT) {
            throw new IllegalMoveException("Некорректные номера столбцов: " + fromTableau + " -> " + toTableau);
        }
        if (fromTableau == toTableau) {
            throw new IllegalMoveException("Нельзя переносить карты в тот же столбец");
        }
        if (cardCount < 1) {
            throw new IllegalMoveException("Число карт должно быть не меньше 1: " + cardCount);
        }
        this.fromTableau = fromTableau;
        this.toTableau = toTableau;
        this.cardCount = cardCount;
    }

    /**
     * Возвращает индекс столбца-источника.
     *
     * @return индекс столбца (0..6)
     */
    public int fromTableau() {
        return fromTableau;
    }

    /**
     * Возвращает индекс целевого столбца.
     *
     * @return индекс столбца (0..6)
     */
    public int toTableau() {
        return toTableau;
    }

    /**
     * Возвращает число переносимых карт.
     *
     * @return число карт
     */
    public int cardCount() {
        return cardCount;
    }

    @Override
    public boolean canExecute(Board board) {
        if (executed) {
            return false;
        }
        Tableau from = board.tableau(fromTableau);
        Tableau to = board.tableau(toTableau);
        if (!from.canRemove(cardCount)) {
            return false;
        }
        List<Card> faceUp = from.faceUpCards();
        List<Card> run = faceUp.subList(faceUp.size() - cardCount, faceUp.size());
        return to.canAccept(run);
    }

    @Override
    public List<GameEvent> execute(Board board) {
        if (executed) {
            throw new IllegalStateException("Команда уже выполнена");
        }
        if (!canExecute(board)) {
            throw new IllegalMoveException("Недопустимый перенос из столбца "
                    + (fromTableau + 1) + " в столбец " + (toTableau + 1));
        }
        Tableau from = board.tableau(fromTableau);
        Tableau to = board.tableau(toTableau);
        List<Card> run = from.removeRun(cardCount);
        to.placeRun(run);

        List<GameEvent> events = new ArrayList<>(2);
        events.add(new GameEvent.CardsMoved(
                PileRef.tableau(fromTableau), PileRef.tableau(toTableau), run));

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
        Tableau to = board.tableau(toTableau);
        if (flipped) {
            from.unflipTop();
            flipped = false;
        }
        List<Card> run = to.removeRun(cardCount);
        from.placeRun(run);
        executed = false;
    }

    @Override
    public String describe() {
        return "Столбец " + (fromTableau + 1) + " -> Столбец " + (toTableau + 1)
                + " (" + cardCount + " шт.)";
    }
}