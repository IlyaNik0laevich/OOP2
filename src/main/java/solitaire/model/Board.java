package solitaire.model;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Раскладка «Косынки»: запас, сброс, семь столбцов и четыре дома.
 * Хранит только состояние и не печатает в консоль.
 */
public final class Board {

    /** Число столбцов раскладки. */
    public static final int TABLEAU_COUNT = 7;

    private final Stock stock = new Stock();
    private final Waste waste = new Waste();
    private final List<Tableau> tableaus = new ArrayList<>();
    private final Map<Suit, Foundation> foundations = new EnumMap<>(Suit.class);

    private Board() {
        for (int i = 0; i < TABLEAU_COUNT; i++) {
            tableaus.add(new Tableau());
        }
        for (Suit suit : Suit.values()) {
            foundations.put(suit, new Foundation(suit));
        }
    }

    /**
     * Создаёт пустую раскладку без карт. Нужна для тестов и восстановления состояния.
     *
     * @return пустая раскладка
     */
    public static Board empty() {
        return new Board();
    }

    /**
     * Раздаёт новую партию. Колода тасуется переданным генератором, поэтому одинаковое
     * зерно даёт одинаковую раскладку. В столбец с номером {@code i} (с нуля) кладётся
     * {@code i} закрытых карт и одна открытая, остальные 24 карты уходят в запас.
     *
     * @param rng единственный источник случайности партии
     * @return раскладка новой партии
     */
    public static Board deal(Random rng) {
        List<Card> deck = Deck.shuffled(rng);
        Board board = new Board();
        int next = 0;
        for (int column = 0; column < TABLEAU_COUNT; column++) {
            Tableau tableau = board.tableaus.get(column);
            for (int i = 0; i < column; i++) {
                tableau.dealFaceDown(deck.get(next++));
            }
            tableau.placeRun(List.of(deck.get(next++)));
        }
        while (next < deck.size()) {
            board.stock.place(deck.get(next++));
        }
        return board;
    }

    /**
     * Возвращает запас.
     *
     * @return запас
     */
    public Stock stock() {
        return stock;
    }

    /**
     * Возвращает сброс.
     *
     * @return сброс
     */
    public Waste waste() {
        return waste;
    }

    /**
     * Возвращает столбец по номеру.
     *
     * @param index номер от 0 до 6
     * @return столбец
     * @throws IndexOutOfBoundsException если номер вне диапазона
     */
    public Tableau tableau(int index) {
        return tableaus.get(index);
    }

    /**
     * Возвращает все столбцы по порядку.
     *
     * @return неизменяемый список из семи столбцов
     */
    public List<Tableau> tableaus() {
        return List.copyOf(tableaus);
    }

    /**
     * Возвращает дом заданной масти.
     *
     * @param suit масть
     * @return дом этой масти
     */
    public Foundation foundation(Suit suit) {
        return foundations.get(suit);
    }

    /**
     * Возвращает все дома.
     *
     * @return дома в порядке мастей
     */
    public Collection<Foundation> foundations() {
        return List.copyOf(foundations.values());
    }

    /**
     * Возвращает все стопки раскладки одним списком: запас, сброс, столбцы, дома.
     *
     * @return неизменяемый список из 13 стопок
     */
    public List<Pile> allPiles() {
        List<Pile> piles = new ArrayList<>();
        piles.add(stock);
        piles.add(waste);
        piles.addAll(tableaus);
        piles.addAll(foundations.values());
        return List.copyOf(piles);
    }

    /**
     * Считает все карты на столе.
     *
     * @return число карт во всех стопках; в корректной партии всегда 52
     */
    public int cardCount() {
        return allPiles().stream().mapToInt(Pile::size).sum();
    }

    /**
     * Проверяет победу: все четыре дома собраны.
     *
     * @return {@code true}, если все карты в домах
     */
    public boolean isWon() {
        return foundations.values().stream().allMatch(Foundation::isComplete);
    }
}
