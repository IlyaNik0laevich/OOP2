package solitaire.model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class BoardTest {

    private static Board dealt(long seed) {
        return Board.deal(new Random(seed));
    }

    private static List<List<Card>> layoutOf(Board board) {
        return board.allPiles().stream().map(Pile::cards).toList();
    }

    @Test
    void columnsHoldOneToSevenCards() {
        Board board = dealt(42);
        for (int i = 0; i < Board.TABLEAU_COUNT; i++) {
            assertEquals(i + 1, board.tableau(i).size());
        }
    }

    @Test
    void eachColumnHasOnlyTopCardFaceUp() {
        Board board = dealt(42);
        for (int i = 0; i < Board.TABLEAU_COUNT; i++) {
            assertEquals(i, board.tableau(i).hiddenCount());
            assertEquals(1, board.tableau(i).faceUpCount());
            assertFalse(board.tableau(i).needsFlip());
        }
    }

    @Test
    void stockGetsRemaining24Cards() {
        assertEquals(24, dealt(42).stock().size());
    }

    @Test
    void wasteAndFoundationsAreEmptyAfterDeal() {
        Board board = dealt(42);
        assertTrue(board.waste().isEmpty());
        for (Foundation foundation : board.foundations()) {
            assertTrue(foundation.isEmpty());
        }
    }

    @Test
    void boardHas13Piles() {
        assertEquals(13, dealt(42).allPiles().size());
    }

    @Test
    void dealtBoardHasAll52DistinctCards() {
        Board board = dealt(7);
        Set<Card> unique = new HashSet<>();
        board.allPiles().forEach(pile -> unique.addAll(pile.cards()));
        assertEquals(Deck.SIZE, board.cardCount());
        assertEquals(new HashSet<>(Deck.ordered()), unique);
    }

    @Test
    void layoutFollowsShuffledDeckOrder() {
        List<Card> deck = Deck.shuffled(new Random(42));
        Board board = dealt(42);
        assertEquals(deck.get(0), board.tableau(0).top().orElseThrow());
        assertEquals(deck.get(27), board.tableau(6).top().orElseThrow());
        assertEquals(deck.get(51), board.stock().top().orElseThrow());
    }

    @Test
    void sameSeedGivesSameLayout() {
        assertEquals(layoutOf(dealt(42)), layoutOf(dealt(42)));
    }

    @Test
    void differentSeedsGiveDifferentLayouts() {
        assertNotEquals(layoutOf(dealt(1)), layoutOf(dealt(2)));
    }

    @Test
    void newGameIsNotWon() {
        assertFalse(dealt(42).isWon());
        assertFalse(Board.empty().isWon());
    }

    @Test
    void boardWithAllFoundationsCompleteIsWon() {
        Board board = Board.empty();
        for (Suit suit : Suit.values()) {
            for (Rank rank : Rank.values()) {
                board.foundation(suit).place(new Card(rank, suit));
            }
        }
        assertTrue(board.isWon());
        assertEquals(Deck.SIZE, board.cardCount());
    }

    @Test
    void oneIncompleteFoundationMeansNotWon() {
        Board board = Board.empty();
        Stream.of(Suit.CLUBS, Suit.DIAMONDS, Suit.HEARTS).forEach(suit -> {
            for (Rank rank : Rank.values()) {
                board.foundation(suit).place(new Card(rank, suit));
            }
        });
        assertFalse(board.isWon());
    }

    @Test
    void emptyBoardHasNoCards() {
        assertEquals(0, Board.empty().cardCount());
    }

    @Test
    void tableauIndexOutOfRangeThrows() {
        Board board = dealt(42);
        assertThrows(IndexOutOfBoundsException.class, () -> board.tableau(7));
        assertThrows(IndexOutOfBoundsException.class, () -> board.tableau(-1));
    }
}
