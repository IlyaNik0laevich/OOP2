package solitaire.model;

import static org.junit.jupiter.api.Assertions.*;
import static solitaire.model.Rank.*;
import static solitaire.model.Suit.*;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class FoundationTest {

    private static Card c(Rank rank, Suit suit) {
        return new Card(rank, suit);
    }

    @Test
    void emptyFoundationAcceptsOnlyAceOfItsSuit() {
        Foundation hearts = new Foundation(HEARTS);
        assertTrue(hearts.canAccept(c(ACE, HEARTS)));
        assertFalse(hearts.canAccept(c(TWO, HEARTS)));
        assertFalse(hearts.canAccept(c(ACE, SPADES)));
    }

    @Test
    void acceptsNextRankOfSameSuit() {
        Foundation hearts = new Foundation(HEARTS);
        hearts.place(c(ACE, HEARTS));
        assertTrue(hearts.canAccept(c(TWO, HEARTS)));
        assertFalse(hearts.canAccept(c(THREE, HEARTS)));
        assertFalse(hearts.canAccept(c(TWO, SPADES)));
        assertFalse(hearts.canAccept(c(ACE, HEARTS)));
    }

    @Test
    void nextCardIsAceWhenEmpty() {
        assertEquals(Optional.of(c(ACE, CLUBS)), new Foundation(CLUBS).nextCard());
    }

    @Test
    void nextCardAdvancesWithPlacedCards() {
        Foundation clubs = new Foundation(CLUBS);
        clubs.place(c(ACE, CLUBS));
        clubs.place(c(TWO, CLUBS));
        assertEquals(Optional.of(c(THREE, CLUBS)), clubs.nextCard());
    }

    @Test
    void fullFoundationIsCompleteAndAcceptsNothing() {
        Foundation hearts = new Foundation(HEARTS);
        for (Rank rank : Rank.values()) {
            assertTrue(hearts.canAccept(c(rank, HEARTS)));
            hearts.place(c(rank, HEARTS));
        }
        assertTrue(hearts.isComplete());
        assertTrue(hearts.nextCard().isEmpty());
        assertFalse(hearts.canAccept(c(KING, HEARTS)));
    }

    @Test
    void notCompleteUntilKingPlaced() {
        Foundation spades = new Foundation(SPADES);
        spades.place(c(ACE, SPADES));
        assertFalse(spades.isComplete());
    }

    @Test
    void removeTopReturnsLastPlacedCard() {
        Foundation hearts = new Foundation(HEARTS);
        hearts.place(c(ACE, HEARTS));
        hearts.place(c(TWO, HEARTS));
        assertEquals(c(TWO, HEARTS), hearts.removeTop());
        assertEquals(1, hearts.size());
        assertEquals(Optional.of(c(TWO, HEARTS)), hearts.nextCard());
    }

    @Test
    void removeTopFromEmptyFoundationThrows() {
        assertThrows(IllegalMoveException.class, () -> new Foundation(HEARTS).removeTop());
    }

    @Test
    void cardsAreListedBottomToTop() {
        Foundation hearts = new Foundation(HEARTS);
        hearts.place(c(ACE, HEARTS));
        hearts.place(c(TWO, HEARTS));
        assertEquals(List.of(c(ACE, HEARTS), c(TWO, HEARTS)), hearts.cards());
    }

    @Test
    void nullSuitRejected() {
        assertThrows(NullPointerException.class, () -> new Foundation(null));
    }
}
