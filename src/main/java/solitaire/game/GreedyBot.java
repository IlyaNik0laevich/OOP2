package solitaire.game;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;
import solitaire.model.Board;
import solitaire.model.Card;
import solitaire.model.Pile;
import solitaire.model.Tableau;

/**
 * Простой жадный бот без перебора для демонстрационных прогонов и интеграционных тестов.
 * На каждом шаге выбирает первый приоритетный ход: отправка в дом, вскрытие закрытой карты,
 * освобождение столбца, перенос из сброса, открытие карты под дом или добор из запаса.
 */
public final class GreedyBot {

    private record BoardState(List<List<Card>> piles, List<Integer> hiddenCounts) {
        static BoardState capture(Board board) {
            List<List<Card>> piles = board.allPiles().stream().map(Pile::cards).toList();
            List<Integer> hidden = board.tableaus().stream().map(Tableau::hiddenCount).toList();
            return new BoardState(piles, hidden);
        }
    }

    /**
     * Выбирает следующий ход для текущей позиции без изменения состояния игры.
     *
     * @param game текущая партия
     * @return выбранная команда хода или пустое значение, если партия завершена
     */
    public Optional<MoveCommand> chooseMove(SolitaireGame game) {
        Objects.requireNonNull(game, "game");
        if (game.status() != GameStatus.IN_PROGRESS) {
            return Optional.empty();
        }
        Board board = game.board();

        // 1. Отправка младшей доступной карты со столбца в дом
        Optional<MoveCommand> tableauToFoundation = IntStream.range(0, Board.TABLEAU_COUNT)
                .filter(i -> board.tableau(i).faceUpCount() > 0)
                .filter(i -> {
                    Card top = board.tableau(i).top().orElseThrow();
                    return board.foundation(top.suit()).canAccept(top);
                })
                .boxed()
                .min(Comparator.comparing(
                        i -> board.tableau(i).top().orElseThrow(),
                        Card.BY_RANK_THEN_SUIT))
                .map(TableauToFoundationCommand::new);
        if (tableauToFoundation.isPresent()) {
            return tableauToFoundation;
        }

        // 2. Отправка верхней карты сброса в дом
        MoveCommand wasteToFoundation = new WasteToFoundationCommand();
        if (wasteToFoundation.canExecute(board)) {
            return Optional.of(wasteToFoundation);
        }

        // 3. Перенос всей открытой стопки столбца ради вскрытия закрытой карты
        Optional<MoveCommand> revealMove = findTableauMove(board, true, false);
        if (revealMove.isPresent()) {
            return revealMove;
        }

        // 4. Перенос всей открытой стопки для освобождения пустого столбца
        Optional<MoveCommand> freeColumnMove = findTableauMove(board, false, true);
        if (freeColumnMove.isPresent()) {
            return freeColumnMove;
        }

        // 5. Выход карты из сброса на столбец
        Optional<MoveCommand> wasteToTableau = IntStream.range(0, Board.TABLEAU_COUNT)
                .mapToObj(WasteToTableauCommand::new)
                .filter(cmd -> cmd.canExecute(board))
                .map(MoveCommand.class::cast)
                .findFirst();
        if (wasteToTableau.isPresent()) {
            return wasteToTableau;
        }

        // 6. Частичный перенос стопки, открывающий карту для немедленной отправки в дом
        Optional<MoveCommand> exposeForFoundation = findExposeForFoundationMove(board);
        if (exposeForFoundation.isPresent()) {
            return exposeForFoundation;
        }

        // 7. Добор из запаса или пересборка сброса
        return game.drawStrategy().nextStockCommand(board);
    }

    /**
     * Прогоняет партию до победы, тупика, повторения позиции или исчерпания лимита ходов.
     *
     * @param game     партия
     * @param maxMoves максимальное число ходов (не отрицательное)
     * @return все события, произошедшие за время прогона
     */
    public List<GameEvent> play(SolitaireGame game, int maxMoves) {
        Objects.requireNonNull(game, "game");
        if (maxMoves < 0) {
            throw new IllegalArgumentException("Лимит ходов не может быть отрицательным: " + maxMoves);
        }
        List<GameEvent> allEvents = new ArrayList<>();
        Set<BoardState> visited = new HashSet<>();
        visited.add(BoardState.capture(game.board()));

        for (int step = 0; step < maxMoves && game.status() == GameStatus.IN_PROGRESS; step++) {
            Optional<MoveCommand> move = chooseMove(game);
            if (move.isEmpty()) {
                break;
            }
            allEvents.addAll(game.apply(move.get()));
            if (!visited.add(BoardState.capture(game.board()))) {
                break;
            }
        }
        return List.copyOf(allEvents);
    }

    private Optional<MoveCommand> findTableauMove(
            Board board, boolean requireHidden, boolean requireFreeColumn) {
        for (int fromIdx = 0; fromIdx < Board.TABLEAU_COUNT; fromIdx++) {
            Tableau from = board.tableau(fromIdx);
            int count = from.faceUpCount();
            if (count == 0) {
                continue;
            }
            if (requireHidden && from.hiddenCount() == 0) {
                continue;
            }
            if (requireFreeColumn && from.hiddenCount() > 0) {
                continue;
            }
            for (int toIdx = 0; toIdx < Board.TABLEAU_COUNT; toIdx++) {
                if (toIdx == fromIdx) {
                    continue;
                }
                if (requireFreeColumn && board.tableau(toIdx).isEmpty()) {
                    continue;
                }
                MoveCommand cmd = new TableauToTableauCommand(fromIdx, toIdx, count);
                if (cmd.canExecute(board)) {
                    return Optional.of(cmd);
                }
            }
        }
        return Optional.empty();
    }

    private Optional<MoveCommand> findExposeForFoundationMove(Board board) {
        for (int fromIdx = 0; fromIdx < Board.TABLEAU_COUNT; fromIdx++) {
            Tableau from = board.tableau(fromIdx);
            List<Card> faceUp = from.faceUpCards();
            for (int count = 1; count < faceUp.size(); count++) {
                Card exposed = faceUp.get(faceUp.size() - count - 1);
                if (!board.foundation(exposed.suit()).canAccept(exposed)) {
                    continue;
                }
                for (int toIdx = 0; toIdx < Board.TABLEAU_COUNT; toIdx++) {
                    if (toIdx == fromIdx) {
                        continue;
                    }
                    MoveCommand cmd = new TableauToTableauCommand(fromIdx, toIdx, count);
                    if (cmd.canExecute(board)) {
                        return Optional.of(cmd);
                    }
                }
            }
        }
        return Optional.empty();
    }
}