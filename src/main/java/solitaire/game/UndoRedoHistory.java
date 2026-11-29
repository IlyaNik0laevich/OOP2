package solitaire.game;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Обобщённая история действий с поддержкой отмены и повтора на двух стеках {@link ArrayDeque}.
 * При записи нового действия ветка повтора очищается.
 *
 * @param <T> тип сохраняемого действия
 */
public final class UndoRedoHistory<T> {

    private final Deque<T> undoStack = new ArrayDeque<>();
    private final Deque<T> redoStack = new ArrayDeque<>();

    /**
     * Сохраняет выполненное действие и сбрасывает стек повтора.
     *
     * @param action действие, не {@code null}
     */
    public void record(T action) {
        Objects.requireNonNull(action, "action");
        undoStack.push(action);
        redoStack.clear();
    }

    /**
     * Проверяет, есть ли действия для отмены.
     *
     * @return {@code true}, если стек отмены не пуст
     */
    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    /**
     * Проверяет, есть ли действия для повтора.
     *
     * @return {@code true}, если стек повтора не пуст
     */
    public boolean canRedo() {
        return !redoStack.isEmpty();
    }

    /**
     * Извлекает последнее выполненное действие для отмены и переносит его в стек повтора.
     *
     * @return действие для отмены или пустое значение, если отменять нечего
     */
    public Optional<T> popForUndo() {
        if (undoStack.isEmpty()) {
            return Optional.empty();
        }
        T action = undoStack.pop();
        redoStack.push(action);
        return Optional.of(action);
    }

    /**
     * Извлекает последнее отменённое действие для повтора и возвращает его в стек отмены.
     *
     * @return действие для повтора или пустое значение, если повторять нечего
     */
    public Optional<T> popForRedo() {
        if (redoStack.isEmpty()) {
            return Optional.empty();
        }
        T action = redoStack.pop();
        undoStack.push(action);
        return Optional.of(action);
    }

    /**
     * Возвращает число выполненных (доступных для отмены) действий.
     *
     * @return размер стека отмены
     */
    public int undoSize() {
        return undoStack.size();
    }

    /**
     * Возвращает число отменённых (доступных для повтора) действий.
     *
     * @return размер стека повтора
     */
    public int redoSize() {
        return redoStack.size();
    }

    /**
     * Возвращает все применённые действия в хронологическом порядке (от первого к последнему).
     *
     * @return неизменяемый список действий
     */
    public List<T> appliedActions() {
        List<T> result = new ArrayList<>(undoStack.size());
        undoStack.descendingIterator().forEachRemaining(result::add);
        return List.copyOf(result);
    }

    /** Очищает оба стека истории. */
    public void clear() {
        undoStack.clear();
        redoStack.clear();
    }
}