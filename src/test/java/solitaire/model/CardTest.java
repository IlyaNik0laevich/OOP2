package solitaire.model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class CardTest {

    @Test
    void suitColors() {
        assertEquals(Color.BLACK, Suit.CLUBS.color());
        assertEquals(Color.BLACK, Suit.SPADES.color());
        assertEquals(Color.RED, Suit.DIAMONDS.color());
        assertEquals(Color.RED, Suit.HEARTS.color());
    }

    @Test
    void oppositeColor() {
        Card redSix = new Card(Rank.SIX, Suit.HEARTS);
        Card blackSeven = new Card(Rank.SEVEN, Suit.SPADES);
        Card redSeven = new Card(Rank.SEVEN, Suit.DIAMONDS);
        assertTrue(redSix.isOppositeColorTo(blackSeven));
        assertFalse(redSix.isOppositeColorTo(redSeven));
    }

    @Test
    void rankDirectlyBelow() {
        assertTrue(Rank.SIX.isDirectlyBelow(Rank.SEVEN));
        assertFalse(Rank.SEVEN.isDirectlyBelow(Rank.SIX));
        assertFalse(Rank.SIX.isDirectlyBelow(Rank.EIGHT));
        assertTrue(Rank.QUEEN.isDirectlyBelow(Rank.KING));
    }

    @Test
    void nextRank() {
        assertEquals(Rank.TWO, Rank.ACE.next().orElseThrow());
        assertEquals(Rank.KING, Rank.QUEEN.next().orElseThrow());
        assertTrue(Rank.KING.next().isEmpty());
    }

    @Test
    void comparesByRankThenSuit() {
        Card aceSpades = new Card(Rank.ACE, Suit.SPADES);
        Card twoClubs = new Card(Rank.TWO, Suit.CLUBS);
        Card twoHearts = new Card(Rank.TWO, Suit.HEARTS);
        assertTrue(aceSpades.compareTo(twoClubs) < 0);
        assertTrue(twoClubs.compareTo(twoHearts) < 0);
        assertEquals(0, twoHearts.compareTo(new Card(Rank.TWO, Suit.HEARTS)));
    }

    @Test
    void sortingUsesNaturalOrder() {
        List<Card> cards = new ArrayList<>(Deck.ordered());
        Collections.reverse(cards);
        Collections.sort(cards);
        assertEquals(new Card(Rank.ACE, Suit.CLUBS), cards.get(0));
        assertEquals(new Card(Rank.KING, Suit.SPADES), cards.get(51));
    }

    @Test
    void nullArgumentsRejected() {
        assertThrows(NullPointerException.class, () -> new Card(null, Suit.CLUBS));
        assertThrows(NullPointerException.class, () -> new Card(Rank.ACE, null));
    }

    @Test
    void toStringShowsRankAndSuit() {
        assertEquals("10♥", new Card(Rank.TEN, Suit.HEARTS).toString());
        assertEquals("A♠", new Card(Rank.ACE, Suit.SPADES).toString());
    }
}
