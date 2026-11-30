package solitaire.game;

/** Текущее состояние партии. */
public enum GameStatus {
    /** Партия продолжается. */
    IN_PROGRESS,
    /** Все четыре дома собраны — победа. */
    WON,
    /** Продуктивных ходов не осталось — тупик. */
    STUCK
}