package solitaire.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Фабрика колоды из 52 карт. Не хранит состояния. */
public final class Deck {

    /** Число карт в колоде. */
    public static final int SIZE = 52;

    private Deck() {
    }

    /**
     * Возвращает упорядоченную колоду: по мастям, внутри масти от туза до короля.
     *
     * @return неизменяемый список из 52 разных карт
     */
    public static List<Card> ordered() {
        return Arrays.stream(Suit.values())
                .flatMap(suit -> Arrays.stream(Rank.values()).map(rank -> new Card(rank, suit)))
                .toList();
    }

    /**
     * Возвращает перетасованную колоду. Единственный источник случайности —
     * переданный генератор, поэтому одинаковое зерно даёт одинаковый порядок.
     *
     * @param rng генератор случайных чисел
     * @return неизменяемый список из 52 карт
     */
    public static List<Card> shuffled(Random rng) {
        List<Card> cards = new ArrayList<>(ordered());
        Collections.shuffle(cards, rng);
        return List.copyOf(cards);
    }
}
