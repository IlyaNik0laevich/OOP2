package solitaire.game;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Random;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import solitaire.model.Board;
import solitaire.model.Card;
import solitaire.model.Foundation;
import solitaire.model.IllegalMoveException;
import solitaire.model.Suit;
import solitaire.model.Tableau;

/**
 * Движок партии «Косынки». Управляет раскладкой, историей команд (undo/redo),
 * журналом событий, автосбором в дом и определением победы или тупика.
 * Не выполняет консольный ввод-вывод.
 */
public final class SolitaireGame {

    private final OptionalLong seed;
    private final Board board;
    private final DrawStrategy drawStrategy;
    private final UndoRedoHistory<MoveCommand> history = new UndoRedoHistory<>();
    private final List<GameEvent> eventLog = new ArrayList<>();
    private GameStatus status;

    private SolitaireGame(OptionalLong seed, Board board, DrawStrategy drawStrategy) {
        this.seed = seed;
        this.board = Objects.requireNonNull(board, "board");
        this.drawStrategy = Objects.requireNonNull(drawStrategy, "drawStrategy");
        this.status = computeStatus();
    }

    /**
     * Создаёт новую партию с раздачей по зерну и стандартной стратегией добора по 1 карте.
     *
     * @param seed зерно генератора случайных чисел
     * @return новая партия
     */
    public static SolitaireGame newGame(long seed) {
        return newGame(seed, new DrawOneStrategy());
    }

    /**
     * Создаёт новую партию с раздачей по зерну и выбранной стратегией добора.
     *
     * @param seed         зерно генератора случайных чисел
     * @param drawStrategy стратегия добора из запаса
     * @return новая партия
     */
    public static SolitaireGame newGame(long seed, DrawStrategy drawStrategy) {
        Objects.requireNonNull(drawStrategy, "drawStrategy");
        Board dealt = Board.deal(new Random(seed));
        return new SolitaireGame(OptionalLong.of(seed), dealt, drawStrategy);
    }

    /**
     * Создаёт партию из готовой раскладки. Используется в тестах и при загрузке состояния.
     *
     * @param board        готовая раскладка
     * @param drawStrategy стратегия добора
     * @return партия на переданной раскладке
     */
    public static SolitaireGame fromBoard(Board board, DrawStrategy drawStrategy) {
        return new SolitaireGame(OptionalLong.empty(), board, drawStrategy);
    }

    /**
     * Возвращает текущую раскладку.
     *
     * @return раскладка
     */
    public Board board() {
        return board;
    }

    /**
     * Возвращает стратегию добора партии.
     *
     * @return стратегия добора
     */
    public DrawStrategy drawStrategy() {
        return drawStrategy;
    }

    /**
     * Возвращает зерно раздачи, если партия создана через {@link #newGame(long, DrawStrategy)}.
     *
     * @return зерно или пустое значение
     */
    public OptionalLong seed() {
        return seed;
    }

    /**
     * Возвращает текущий статус партии.
     *
     * @return статус ({@link GameStatus#IN_PROGRESS}, {@link GameStatus#WON} или {@link GameStatus#STUCK})
     */
    public GameStatus status() {
        return status;
    }

    /**
     * Возвращает число применённых ходов (без учёта отменённых).
     *
     * @return количество ходов в истории отмены
     */
    public int moveCount() {
        return history.undoSize();
    }

    /**
     * Проверяет, можно ли отменить последний ход.
     *
     * @return {@code true}, если история отмены не пуста
     */
    public boolean canUndo() {
        return history.canUndo();
    }

    /**
     * Проверяет, можно ли повторить отменённый ход.
     *
     * @return {@code true}, если история повтора не пуста
     */
    public boolean canRedo() {
        return history.canRedo();
    }

    /**
     * Возвращает журнал всех произошедших событий партии.
     *
     * @return неизменяемый список событий
     */
    public List<GameEvent> eventLog() {
        return List.copyOf(eventLog);
    }

    /**
     * Возвращает список всех активных выполненных команд в хронологическом порядке.
     *
     * @return неизменяемый список команд
     */
    public List<MoveCommand> appliedMoves() {
        return history.appliedActions();
    }

    /**
     * Выполняет переданную команду хода, записывает её в историю и обновляет статус партии.
     *
     * @param command команда хода
     * @return события, произошедшие в результате хода
     * @throws IllegalMoveException если партия уже выиграна или ход недопустим
     */
    public List<GameEvent> apply(MoveCommand command) {
        return executeAndRecord(command, null);
    }

    /**
     * Добирает карты из запаса или пересобирает сброс в пустой запас согласно стратегии.
     *
     * @return события хода
     * @throws IllegalMoveException если и запас, и сброс пусты
     */
    public List<GameEvent> drawOrRecycle() {
        MoveCommand command = drawStrategy.nextStockCommand(board)
                .orElseThrow(() -> new IllegalMoveException("Запас и сброс пусты"));
        return apply(command);
    }

    /**
     * Переносит верхнюю карту сброса в указанный столбец.
     *
     * @param targetTableau индекс столбца (0..6)
     * @return события хода
     */
    public List<GameEvent> moveWasteToTableau(int targetTableau) {
        return apply(new WasteToTableauCommand(targetTableau));
    }

    /**
     * Переносит верхнюю карту сброса в дом её масти.
     *
     * @return события хода
     */
    public List<GameEvent> moveWasteToFoundation() {
        return apply(new WasteToFoundationCommand());
    }

    /**
     * Переносит стопку открытых карт из одного столбца в другой.
     *
     * @param fromTableau индекс столбца-источника (0..6)
     * @param toTableau   индекс целевого столбца (0..6)
     * @param count       число переносимых карт
     * @return события хода
     */
    public List<GameEvent> moveTableauToTableau(int fromTableau, int toTableau, int count) {
        return apply(new TableauToTableauCommand(fromTableau, toTableau, count));
    }

    /**
     * Переносит верхнюю карту указанного столбца в дом её масти.
     *
     * @param fromTableau индекс столбца (0..6)
     * @return события хода
     */
    public List<GameEvent> moveTableauToFoundation(int fromTableau) {
        return apply(new TableauToFoundationCommand(fromTableau));
    }

    /**
     * Возвращает верхнюю карту дома указанной масти в столбец.
     *
     * @param suit          масть дома
     * @param targetTableau индекс целевого столбца (0..6)
     * @return события хода
     */
    public List<GameEvent> moveFoundationToTableau(Suit suit, int targetTableau) {
        return apply(new FoundationToTableauCommand(suit, targetTableau));
    }

    /**
     * Автоматически собирает в дома все доступные верхние карты сброса и столбцов.
     * На каждом шаге выбирается младшая доступная карта по {@link Card#BY_RANK_THEN_SUIT}.
     * Все переносы оформляются одной составной командой, поэтому отменяются одним {@link #undo()}.
     *
     * @return события автосбора (если переносить нечего — одно событие с нулём карт)
     * @throws IllegalMoveException если партия уже выиграна
     */
    public List<GameEvent> autoCollect() {
        if (status == GameStatus.WON) {
            throw new IllegalMoveException("Партия уже выиграна");
        }
        List<MoveCommand> steps = new ArrayList<>();
        while (true) {
            Optional<MoveCommand> next = nextAutoCollectStep();
            if (next.isEmpty()) {
                break;
            }
            MoveCommand step = next.get();
            step.execute(board);
            steps.add(step);
        }
        if (steps.isEmpty()) {
            return List.of(new GameEvent.AutoCollectCompleted(0));
        }
        // Откатываем пробный прогон, чтобы выполнить серию атомарной CompositeCommand
        for (int i = steps.size() - 1; i >= 0; i--) {
            steps.get(i).undo(board);
        }
        CompositeCommand macro = new CompositeCommand(
                "Автосбор в дом (" + steps.size() + ")", steps);
        return executeAndRecord(macro, new GameEvent.AutoCollectCompleted(steps.size()));
    }

    /**
     * Отменяет последний ход.
     *
     * @return событие отмены
     * @throws IllegalMoveException если отменять нечего
     */
    public List<GameEvent> undo() {
        MoveCommand command = history.popForUndo()
                .orElseThrow(() -> new IllegalMoveException("Нет ходов для отмены"));
        command.undo(board);
        status = computeStatus();
        GameEvent event = new GameEvent.MoveUndone(command.describe());
        eventLog.add(event);
        return List.of(event);
    }

    /**
     * Повторяет последний отменённый ход.
     *
     * @return событие повтора и события выполненной команды
     * @throws IllegalMoveException если повторять нечего
     */
    public List<GameEvent> redo() {
        MoveCommand command = history.popForRedo()
                .orElseThrow(() -> new IllegalMoveException("Нет ходов для повтора"));
        List<GameEvent> events = new ArrayList<>();
        events.add(new GameEvent.MoveRedone(command.describe()));
        events.addAll(command.execute(board));
        updateStatusAndAppendEvent(events);
        eventLog.addAll(events);
        return List.copyOf(events);
    }

    /**
     * Возвращает все допустимые по правилам команды на текущей раскладке.
     *
     * @return неизменяемый список допустимых ходов
     */
    public List<MoveCommand> availableMoves() {
        if (board.isWon()) {
            return List.of();
        }
        Stream<MoveCommand> toFoundation = Stream.concat(
                IntStream.range(0, Board.TABLEAU_COUNT)
                        .mapToObj(TableauToFoundationCommand::new),
                Stream.of(new WasteToFoundationCommand())
        ).filter(cmd -> cmd.canExecute(board));

        Stream<MoveCommand> wasteToTableau = IntStream.range(0, Board.TABLEAU_COUNT)
                .mapToObj(i -> (MoveCommand) new WasteToTableauCommand(i))
                .filter(cmd -> cmd.canExecute(board));

        Stream<MoveCommand> tableauToTableau = IntStream.range(0, Board.TABLEAU_COUNT)
                .boxed()
                .flatMap(from -> IntStream.rangeClosed(1, board.tableau(from).faceUpCount())
                        .boxed()
                        .flatMap(count -> IntStream.range(0, Board.TABLEAU_COUNT)
                                .filter(to -> to != from)
                                .mapToObj(to -> (MoveCommand) new TableauToTableauCommand(from, to, count))))
                .filter(cmd -> cmd.canExecute(board));

        Stream<MoveCommand> foundationToTableau = Stream.of(Suit.values())
                .flatMap(suit -> IntStream.range(0, Board.TABLEAU_COUNT)
                        .mapToObj(to -> (MoveCommand) new FoundationToTableauCommand(suit, to)))
                .filter(cmd -> cmd.canExecute(board));

        Stream<MoveCommand> stockMove = drawStrategy.nextStockCommand(board).stream();

        return Stream.of(toFoundation, wasteToTableau, tableauToTableau, foundationToTableau, stockMove)
                .flatMap(s -> s)
                .toList();
    }

    /**
     * Проверяет, зашла ли партия в тупик.
     * Тупик фиксируется, если раскладка не выиграна и не осталось ни одного продуктивного хода:
     * нельзя отправить карту в дом, нельзя сыграть ни одну достижимую карту запаса/сброса,
     * нет осмысленных переносов между столбцами (вскрывающих карту, освобождающих столбец
     * или открывающих карту для дома) и нет полезного возврата из дома.
     *
     * @return {@code true}, если партия в тупике
     */
    public boolean isStuck() {
        if (board.isWon()) {
            return false;
        }
        boolean canMoveTableauToFoundation = IntStream.range(0, Board.TABLEAU_COUNT)
                .mapToObj(TableauToFoundationCommand::new)
                .anyMatch(cmd -> cmd.canExecute(board));
        if (canMoveTableauToFoundation) {
            return false;
        }

        boolean hasUsefulTableauMove = IntStream.range(0, Board.TABLEAU_COUNT)
                .anyMatch(from -> IntStream.rangeClosed(1, board.tableau(from).faceUpCount())
                        .anyMatch(count -> IntStream.range(0, Board.TABLEAU_COUNT)
                                .filter(to -> to != from)
                                .anyMatch(to -> isHelpfulTableauMove(from, to, count))));
        if (hasUsefulTableauMove) {
            return false;
        }

        Set<Card> reachable = drawStrategy.reachableStockWasteCards(board);
        boolean canPlayFromStockWaste = reachable.stream().anyMatch(card ->
                board.foundation(card.suit()).canAccept(card)
                        || board.tableaus().stream().anyMatch(t -> t.canAccept(List.of(card))));
        if (canPlayFromStockWaste) {
            return false;
        }

        return !hasHelpfulFoundationReturn(reachable);
    }

    private List<GameEvent> executeAndRecord(MoveCommand command, GameEvent extraEvent) {
        Objects.requireNonNull(command, "command");
        if (status == GameStatus.WON) {
            throw new IllegalMoveException("Партия уже выиграна");
        }
        List<GameEvent> events = new ArrayList<>(command.execute(board));
        history.record(command);
        if (extraEvent != null) {
            events.add(extraEvent);
        }
        updateStatusAndAppendEvent(events);
        eventLog.addAll(events);
        return List.copyOf(events);
    }

    private Optional<MoveCommand> nextAutoCollectStep() {
        record Candidate(Card card, MoveCommand command) {
        }

        Stream<Candidate> wasteCandidate = board.waste().top()
                .filter(card -> board.foundation(card.suit()).canAccept(card))
                .map(card -> new Candidate(card, new WasteToFoundationCommand()))
                .stream();

        Stream<Candidate> tableauCandidates = IntStream.range(0, Board.TABLEAU_COUNT)
                .mapToObj(i -> {
                    Tableau tableau = board.tableau(i);
                    if (tableau.faceUpCount() == 0) {
                        return Optional.<Candidate>empty();
                    }
                    Card top = tableau.top().orElseThrow();
                    if (!board.foundation(top.suit()).canAccept(top)) {
                        return Optional.<Candidate>empty();
                    }
                    return Optional.of(new Candidate(top, new TableauToFoundationCommand(i)));
                })
                .flatMap(Optional::stream);

        return Stream.concat(wasteCandidate, tableauCandidates)
                .min(Comparator.comparing(Candidate::card, Card.BY_RANK_THEN_SUIT))
                .map(Candidate::command);
    }

    private boolean isHelpfulTableauMove(int fromIdx, int toIdx, int count) {
        TableauToTableauCommand cmd = new TableauToTableauCommand(fromIdx, toIdx, count);
        if (!cmd.canExecute(board)) {
            return false;
        }
        Tableau from = board.tableau(fromIdx);
        Tableau to = board.tableau(toIdx);
        if (count == from.faceUpCount()) {
            return from.hiddenCount() > 0 || !to.isEmpty();
        }
        List<Card> faceUp = from.faceUpCards();
        Card exposed = faceUp.get(faceUp.size() - count - 1);
        return board.foundation(exposed.suit()).canAccept(exposed);
    }

    private boolean hasHelpfulFoundationReturn(Set<Card> reachable) {
        for (Suit suit : Suit.values()) {
            Foundation foundation = board.foundation(suit);
            if (foundation.isEmpty()) {
                continue;
            }
            Card returned = foundation.top().orElseThrow();
            for (int toIdx = 0; toIdx < Board.TABLEAU_COUNT; toIdx++) {
                if (board.tableau(toIdx).canAccept(List.of(returned))
                        && canPlaceUsefulCardOn(returned, toIdx, reachable)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean canPlaceUsefulCardOn(Card returned, int targetTableau, Set<Card> reachable) {
        boolean fromStockWaste = reachable.stream()
                .anyMatch(c -> c.rank().isDirectlyBelow(returned.rank())
                        && c.isOppositeColorTo(returned));
        if (fromStockWaste) {
            return true;
        }
        for (int otherIdx = 0; otherIdx < Board.TABLEAU_COUNT; otherIdx++) {
            if (otherIdx == targetTableau) {
                continue;
            }
            List<Card> faceUp = board.tableau(otherIdx).faceUpCards();
            for (int i = 0; i < faceUp.size(); i++) {
                Card candidate = faceUp.get(i);
                if (!candidate.rank().isDirectlyBelow(returned.rank())
                        || !candidate.isOppositeColorTo(returned)) {
                    continue;
                }
                if (i == 0) {
                    return true;
                }
                Card exposed = faceUp.get(i - 1);
                if (board.foundation(exposed.suit()).canAccept(exposed)) {
                    return true;
                }
            }
        }
        return false;
    }

    private GameStatus computeStatus() {
        if (board.isWon()) {
            return GameStatus.WON;
        }
        return isStuck() ? GameStatus.STUCK : GameStatus.IN_PROGRESS;
    }

    private void updateStatusAndAppendEvent(List<GameEvent> events) {
        status = computeStatus();
        if (status == GameStatus.WON) {
            events.add(new GameEvent.GameWon(moveCount()));
        } else if (status == GameStatus.STUCK) {
            events.add(new GameEvent.GameStuck(moveCount()));
        }
    }
}