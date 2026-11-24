package solitaire.model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DeckTest {

    @Test
    void orderedDeckHas52UniqueCards() {
        List<Card> deck = Deck.ordered();
        assertEquals(Deck.SIZE, deck.size());
        assertEquals(Deck.SIZE, new HashSet<>(deck).size());
    }

    @Test
    void orderedDeckHas13CardsOfEachSuit() {
        List<Card> deck = Deck.ordered();
        for (Suit suit : Suit.values()) {
            assertEquals(13, deck.stream().filter(c -> c.suit() == suit).count());
        }
    }

    @Test
    void shuffledDeckKeepsAllCards() {
        List<Card> deck = Deck.shuffled(new Random(42));
        Set<Card> unique = new HashSet<>(deck);
        assertEquals(Deck.SIZE, deck.size());
        assertEquals(new HashSet<>(Deck.ordered()), unique);
    }

    @Test
    void sameSeedGivesSameDeck() {
        assertEquals(Deck.shuffled(new Random(42)), Deck.shuffled(new Random(42)));
    }

    @Test
    void differentSeedsGiveDifferentDecks() {
        assertNotEquals(Deck.shuffled(new Random(1)), Deck.shuffled(new Random(2)));
    }

    @Test
    void shuffleActuallyChangesOrder() {
        assertNotEquals(Deck.ordered(), Deck.shuffled(new Random(42)));
    }

    @Test
    void returnedDecksAreImmutable() {
        assertThrows(UnsupportedOperationException.class, () -> Deck.ordered().remove(0));
        assertThrows(UnsupportedOperationException.class,
                () -> Deck.shuffled(new Random(1)).remove(0));
    }
}
