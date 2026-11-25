package solitaire.model;

/** Бросается при недопустимой операции: ход нарушает правила или стопка в неподходящем состоянии. */
public class IllegalMoveException extends RuntimeException {

    /**
     * Создаёт исключение с описанием причины.
     *
     * @param message что именно недопустимо
     */
    public IllegalMoveException(String message) {
        super(message);
    }
}
