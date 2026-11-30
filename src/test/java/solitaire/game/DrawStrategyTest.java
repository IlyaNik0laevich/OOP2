package solitaire.game;

import static org.junit.jupiter.api.Assertions.*;
import static solitaire.model.Rank.*;
import static solitaire.model.Suit.*;

import java.util.Set;
import org.junit.jupiter.api.Test;
import solitaire.model.Board;
import solitaire.model.Card;

class DrawStrategyTest {

    private static Card c(solitaire.model.Rank rank, solitaire.model.Suit suit) {
        return new Card(rank, suit);
    }

    @Test
    void drawOneReachesEveryCardInStockAndWaste() {
        Board board = Board.empty();
        board.stock().place(c(ACE, HEARTS));
        board.stock().place(c(TWO, CLUBS));
        board.stock().place(c(THREE, DIAMONDS));
        board.waste().place(c(FOUR, SPADES));

        Set<Card> reachable = new DrawOneStrategy().reachableStockWasteCards(board);
        assertEquals(
                Set.of(c(ACE, HEARTS), c(TWO, CLUBS), c(THREE, DIAMONDS), c(FOUR, SPADES)),
                reachable);
    }

    @Test
    void drawThreeOnlyReachesCardsLandingOnTopOfWaste() {
        Board board = Board.empty();
        // При доборе 3 карт сверху снимаются 3♦, 2♣, A♥ — наверху сброса оказывается A♥
        board.stock().place(c(ACE, HEARTS));
        board.stock().place(c(TWO, CLUBS));
        board.stock().place(c(THREE, DIAMONDS));

        Set<Card> reachable = new DrawThreeStrategy().reachableStockWasteCards(board);
        assertEquals(Set.of(c(ACE, HEARTS)), reachable);
    }

    @Test
    void drawThreeWithFourCardsReachesSecondAndLastCards() {
        Board board = Board.empty();
        // Порядок снятия: 4♠, 3♦, 2♣ (верх сброса 2♣), затем 1 карта A♥ (верх сброса A♥)
        board.stock().place(c(ACE, HEARTS));
        board.stock().place(c(TWO, CLUBS));
        board.stock().place(c(THREE, DIAMONDS));
        board.stock().place(c(FOUR, SPADES));

        Set<Card> reachable = new DrawThreeStrategy().reachableStockWasteCards(board);
        assertEquals(Set.of(c(TWO, CLUBS), c(ACE, HEARTS)), reachable);
    }

    @Test
    void nextStockCommandChoosesDrawRecycleOrEmpty() {
        DrawStrategy strategy = new DrawThreeStrategy();
        Board board = Board.empty();
        assertTrue(strategy.nextStockCommand(board).isEmpty());

        board.waste().place(c(ACE, SPADES));
        assertInstanceOf(RecycleStockCommand.class, strategy.nextStockCommand(board).orElseThrow());

        board.stock().place(c(TWO, SPADES));
        MoveCommand cmd = strategy.nextStockCommand(board).orElseThrow();
        assertInstanceOf(DrawCommand.class, cmd);
        assertEquals(3, ((DrawCommand) cmd).count());
    }
}