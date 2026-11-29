package solitaire.model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

import org.junit.jupiter.api.Test;

class StreamPracticeTest {
    private final List<Card> deck = Deck.ordered();

    @Test
    void task1() {
        long blackCount = deck.stream().filter(c -> c.color() == Color.BLACK).count();
        assertEquals(26, blackCount);
    }
    @Test
    void task2() {
        List<Card> sevList = deck.stream().filter(c -> c.rank() == Rank.SEVEN).toList();
        assertEquals(4, sevList.size());
    }
    @Test
    void task3() {
        List<String> sevList = deck.stream().filter(c -> c.suit() == Suit.HEARTS).map(Card::toString).toList();
        assertEquals(13, sevList.size());
    }
    @Test
    void task4() {
        boolean allInRange = deck.stream().allMatch(c -> c.rank().value() >= 1 && c.rank().value() <= 13);
        assertTrue(allInRange);
    }
    @Test
    void task5() {
        boolean above = deck.stream().noneMatch(c -> c.rank().value() > 13);
        assertTrue(above);
    }
    @Test
    void task6() {
        Card King = deck.stream().filter(c -> c.color() == Color.RED).max(Card.BY_RANK_THEN_SUIT).orElseThrow();
        assertEquals(King,new Card(Rank.KING,Suit.HEARTS));
    }
    @Test
    void task7() {
        Card King = deck.stream().filter(c -> c.color() == Color.RED).max(Card.BY_RANK_THEN_SUIT).orElseThrow();
        assertEquals(King,new Card(Rank.KING,Suit.HEARTS));
    }



}