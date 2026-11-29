package solitaire.game;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import solitaire.model.Board;
import solitaire.model.IllegalMoveException;

/**
 * Составная команда (паттерны Composite + Command).
 * Выполняет последовательность подкоманд как один атомарный ход и откатывает их
 * в обратном порядке. Используется, в частности, для автосбора в дом.
 */
public final class CompositeCommand implements MoveCommand {

    private final String description;
    private final List<MoveCommand> steps;
    private boolean executed;

    /**
     * Создаёт составную команду.
     *
     * @param description описание макрокоманды
     * @param steps       непустой список шагов в порядке выполнения
     * @throws IllegalMoveException если список шагов пуст
     */
    public CompositeCommand(String description, List<MoveCommand> steps) {
        this.description = Objects.requireNonNull(description, "description");
        this.steps = List.copyOf(steps);
        if (this.steps.isEmpty()) {
            throw new IllegalMoveException("Составная команда не может быть пустой");
        }
    }

    /**
     * Возвращает список вложенных команд.
     *
     * @return неизменяемый список шагов
     */
    public List<MoveCommand> steps() {
        return steps;
    }

    @Override
    public boolean canExecute(Board board) {
        return !executed && steps.get(0).canExecute(board);
    }

    @Override
    public List<GameEvent> execute(Board board) {
        if (executed) {
            throw new IllegalStateException("Команда уже выполнена");
        }
        List<GameEvent> events = new ArrayList<>();
        int completed = 0;
        try {
            for (MoveCommand step : steps) {
                events.addAll(step.execute(board));
                completed++;
            }
        } catch (RuntimeException ex) {
            for (int i = completed - 1; i >= 0; i--) {
                steps.get(i).undo(board);
            }
            throw ex;
        }
        executed = true;
        return List.copyOf(events);
    }

    @Override
    public void undo(Board board) {
        if (!executed) {
            throw new IllegalStateException("Команда не была выполнена");
        }
        for (int i = steps.size() - 1; i >= 0; i--) {
            steps.get(i).undo(board);
        }
        executed = false;
    }

    @Override
    public String describe() {
        return description;
    }
}