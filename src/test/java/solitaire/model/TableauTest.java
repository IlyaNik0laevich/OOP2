package solitaire.model;

import static org.junit.jupiter.api.Assertions.*;
import static solitaire.model.Rank.*;
import static solitaire.model.Suit.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class TableauTest {

    private static Card c(Rank rank, Suit suit) {
        return new Card(rank, suit);
    }

    /** Столбец без закрытых карт: сверху лежит переданная стопка. */
    private static Tableau faceUpColumn(Card... cards) {
        Tableau column = new Tableau();
        column.placeRun(List.of(cards));
        return column;
    }

    @Test
    void emptyColumnAcceptsOnlyKing() {
        Tableau column = new Tableau();
        assertTrue(column.canAccept(List.of(c(KING, SPADES))));
        assertFalse(column.canAccept(List.of(c(QUEEN, HEARTS))));
        assertFalse(column.canAccept(List.of(c(ACE, CLUBS))));
    }

    @Test
    void emptyColumnAcceptsRunStartingWithKing() {
        Tableau column = new Tableau();
        assertTrue(column.canAccept(List.of(c(KING, SPADES), c(QUEEN, HEARTS))));
    }

    @Test
    void emptyRunIsNeverAccepted() {
        assertFalse(new Tableau().canAccept(List.of()));
        assertFalse(faceUpColumn(c(SEVEN, SPADES)).canAccept(List.of()));
    }

    @Test
    void acceptsCardOneLowerOfOppositeColor() {
        Tableau column = faceUpColumn(c(SEVEN, SPADES));
        assertTrue(column.canAccept(List.of(c(SIX, HEARTS))));
        assertTrue(column.canAccept(List.of(c(SIX, DIAMONDS))));
    }

    @Test
    void rejectsSameColor() {
        Tableau column = faceUpColumn(c(SEVEN, SPADES));
        assertFalse(column.canAccept(List.of(c(SIX, CLUBS))));
        assertFalse(column.canAccept(List.of(c(SIX, SPADES))));
    }

    @Test
    void rejectsWrongRank() {
        Tableau column = faceUpColumn(c(SEVEN, SPADES));
        assertFalse(column.canAccept(List.of(c(FIVE, HEARTS))));
        assertFalse(column.canAccept(List.of(c(SEVEN, HEARTS))));
        assertFalse(column.canAccept(List.of(c(EIGHT, HEARTS))));
    }

    @Test
    void acceptsRunByItsBottomCard() {
        Tableau column = faceUpColumn(c(SEVEN, SPADES));
        assertTrue(column.canAccept(List.of(c(SIX, HEARTS), c(FIVE, SPADES))));
        assertFalse(column.canAccept(List.of(c(FIVE, HEARTS), c(FOUR, SPADES))));
    }

    @Test
    void faceDownTopRejectsCards() {
        Tableau column = new Tableau();
        column.dealFaceDown(c(SEVEN, SPADES));
        assertTrue(column.needsFlip());
        assertFalse(column.canAccept(List.of(c(SIX, HEARTS))));
    }

    @Test
    void dealtColumnCountsHiddenAndFaceUpCards() {
        Tableau column = new Tableau();
        column.dealFaceDown(c(TWO, CLUBS));
        column.dealFaceDown(c(NINE, HEARTS));
        column.placeRun(List.of(c(SEVEN, SPADES)));
        assertEquals(3, column.size());
        assertEquals(2, column.hiddenCount());
        assertEquals(1, column.faceUpCount());
        assertFalse(column.needsFlip());
    }

    @Test
    void faceUpCardsAreSeparatedFromHidden() {
        Tableau column = new Tableau();
        column.dealFaceDown(c(TWO, CLUBS));
        column.placeRun(List.of(c(SEVEN, SPADES), c(SIX, HEARTS)));
        assertEquals(List.of(c(TWO, CLUBS), c(SEVEN, SPADES), c(SIX, HEARTS)), column.cards());
        assertEquals(List.of(c(SEVEN, SPADES), c(SIX, HEARTS)), column.faceUpCards());
    }

    @Test
    void removeRunTakesTopCardsKeepingOrder() {
        Tableau column = new Tableau();
        column.dealFaceDown(c(TWO, CLUBS));
        column.placeRun(List.of(c(SEVEN, SPADES), c(SIX, HEARTS), c(FIVE, SPADES)));
        List<Card> run = column.removeRun(2);
        assertEquals(List.of(c(SIX, HEARTS), c(FIVE, SPADES)), run);
        assertEquals(c(SEVEN, SPADES), column.top().orElseThrow());
        assertEquals(1, column.faceUpCount());
    }

    @Test
    void removeRunCannotTakeFaceDownCardsOrInvalidCount() {
        Tableau column = new Tableau();
        column.dealFaceDown(c(TWO, CLUBS));
        column.placeRun(List.of(c(SEVEN, SPADES), c(SIX, HEARTS), c(FIVE, SPADES)));
        assertThrows(IllegalMoveException.class, () -> column.removeRun(4));
        assertThrows(IllegalMoveException.class, () -> column.removeRun(0));
        assertThrows(IllegalMoveException.class, () -> column.removeRun(-1));
        assertEquals(4, column.size());
    }

    @Test
    void removeRunFromEmptyColumnThrows() {
        assertThrows(IllegalMoveException.class, () -> new Tableau().removeRun(1));
    }

    @Test
    void removingAllFaceUpCardsRequiresFlip() {
        Tableau column = new Tableau();
        column.dealFaceDown(c(TWO, CLUBS));
        column.placeRun(List.of(c(SEVEN, SPADES)));
        column.removeRun(1);
        assertTrue(column.needsFlip());

        column.flipTop();
        assertFalse(column.needsFlip());
        assertEquals(0, column.hiddenCount());
        assertEquals(c(TWO, CLUBS), column.top().orElseThrow());
        assertEquals(1, column.faceUpCount());
    }

    @Test
    void emptiedColumnDoesNotNeedFlip() {
        Tableau column = faceUpColumn(c(KING, SPADES));
        column.removeRun(1);
        assertTrue(column.isEmpty());
        assertFalse(column.needsFlip());
    }

    @Test
    void flipTopWhenTopIsFaceUpThrows() {
        Tableau column = faceUpColumn(c(SEVEN, SPADES));
        assertThrows(IllegalMoveException.class, column::flipTop);
    }

    @Test
    void unflipTopUndoesFlip() {
        Tableau column = new Tableau();
        column.dealFaceDown(c(TWO, CLUBS));
        column.placeRun(List.of(c(SEVEN, SPADES)));
        column.removeRun(1);
        column.flipTop();

        column.unflipTop();
        assertTrue(column.needsFlip());
        assertEquals(1, column.hiddenCount());
    }

    @Test
    void unflipTopInWrongStateThrows() {
        assertThrows(IllegalMoveException.class, () -> new Tableau().unflipTop());
        Tableau column = faceUpColumn(c(SEVEN, SPADES), c(SIX, HEARTS));
        assertThrows(IllegalMoveException.class, column::unflipTop);
    }
    @Test
    void rejectsInternallyInvalidRun() {
        Tableau column = faceUpColumn(c(SEVEN, SPADES));
        assertFalse(column.canAccept(List.of(c(SIX, HEARTS), c(FIVE, DIAMONDS))));
        assertFalse(column.canAccept(List.of(c(SIX, HEARTS), c(FOUR, SPADES))));
    }

    @Test
    void dealFaceDownAfterFaceUpThrows() {
        Tableau column = faceUpColumn(c(SEVEN, SPADES));
        assertThrows(IllegalMoveException.class, () -> column.dealFaceDown(c(TWO, CLUBS)));
    }
}
