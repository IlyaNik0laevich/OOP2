package solitaire.game;

import java.util.List;
import solitaire.model.Board;
import solitaire.model.IllegalMoveException;

/**
 * Команда игрового хода (паттерн Command).
 * Инкапсулирует проверку допустимости, выполнение и точный откат хода.
 */
public interface MoveCommand {

    /**
     * Проверяет, допустима ли команда на текущей раскладке.
     *
     * @param board раскладка
     * @return {@code true}, если ход возможен по правилам
     */
    boolean canExecute(Board board);

    /**
     * Выполняет ход, изменяя состояние раскладки.
     *
     * @param board раскладка
     * @return события, произошедшие при выполнении хода
     * @throws IllegalMoveException если ход нарушает правила
     */
    List<GameEvent> execute(Board board);

    /**
     * Откатывает ранее выполненный ход, восстанавливая прежнее состояние раскладки.
     *
     * @param board раскладка
     */
    void undo(Board board);

    /**
     * Возвращает краткое описание хода для журнала и подсказок.
     *
     * @return текстовое описание команды
     */
    String describe();
}