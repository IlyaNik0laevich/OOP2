package solitaire.game;

import static org.junit.jupiter.api.Assertions.*;
import static solitaire.model.Rank.*;
import static solitaire.model.Suit.*;

import java.util.List;
import org.junit.jupiter.api.Test;
import solitaire.model.Board;
import solitaire.model.Card;
import solitaire.model.IllegalMoveException;
import solitaire.model.Pile;
import solitaire.model.Rank;
import solitaire.model.Suit;

class SolitaireGameTest {

    private static Card c(Rank rank, Suit suit) {
        return new Card(rank, suit);
    }

    private static List<List<Card>> snapshot(Board board) {
        return board.allPiles().stream().map(Pile::cards).toList();
    }

    @Test
    void autoCollectsChainInRankOrderAndUndoesInOneStep() {
        Board board = Board.empty();
        board.tableau(0).dealFaceDown(c(TWO, HEARTS));
        board.tableau(0).placeRun(List.of(c(ACE, HEARTS)));
        board.waste().place(c(THREE, HEARTS));
        board.tableau(1).placeRun(List.of(c(ACE, CLUBS)));
        List<List<Card>> before = snapshot(board);

        SolitaireGame game = SolitaireGame.fromBoard(board, new DrawOneStrategy());
        List<GameEvent> events = game.autoCollect();

        assertEquals(1, game.moveCount());
        assertEquals(3, board.foundation(HEARTS).size());
        assertEquals(1, board.foundation(CLUBS).size());
        assertTrue(events.contains(new GameEvent.AutoCollectCompleted(4)));

        // Первым из тузов уходит A♣ (CLUBS раньше HEARTS по Card.BY_RANK_THEN_SUIT)
        GameEvent.CardsMoved firstMove = (GameEvent.CardsMoved) events.get(0);
        assertEquals(List.of(c(ACE, CLUBS)), firstMove.cards());

        game.undo();
        assertEquals(0, game.moveCount());
        assertEquals(before, snapshot(board));
        assertEquals(1, board.tableau(0).hiddenCount());

        game.redo();
        assertEquals(3, board.foundation(HEARTS).size());
        assertEquals(1, board.foundation(CLUBS).size());
    }

    @Test
    void autoCollectWithNoEligibleCardsDoesNotPolluteHistory() {
        Board board = Board.empty();
        board.tableau(0).placeRun(List.of(c(SEVEN, SPADES)));
        SolitaireGame game = SolitaireGame.fromBoard(board, new DrawOneStrategy());

        List<GameEvent> events = game.autoCollect();
        assertEquals(List.of(new GameEvent.AutoCollectCompleted(0)), events);
        assertEquals(0, game.moveCount());
        assertFalse(game.canUndo());
    }

    @Test
    void winningLastCardTriggersGameWonAndBlocksFurtherMoves() {
        Board board = Board.empty();
        for (Suit suit : Suit.values()) {
            for (Rank rank : Rank.values()) {
                if (suit == SPADES && rank == KING) {
                    continue;
                }
                board.foundation(suit).place(c(rank, suit));
            }
        }
        board.tableau(0).placeRun(List.of(c(KING, SPADES)));

        SolitaireGame game = SolitaireGame.fromBoard(board, new DrawOneStrategy());
        List<GameEvent> events = game.moveTableauToFoundation(0);

        assertEquals(GameStatus.WON, game.status());
        assertTrue(events.stream().anyMatch(e -> e instanceof GameEvent.GameWon));
        assertThrows(IllegalMoveException.class, game::autoCollect);

        // Откат из выигранного состояния возвращает партию в игру
        game.undo();
        assertEquals(GameStatus.IN_PROGRESS, game.status());
    }

    @Test
    void detectsStuckWhenOnlyKingLoopAndUnplayableStockRemain() {
        Board board = Board.empty();
        board.tableau(0).placeRun(List.of(c(KING, SPADES)));
        board.stock().place(c(FOUR, HEARTS));
        board.waste().place(c(NINE, CLUBS));

        SolitaireGame game = SolitaireGame.fromBoard(board, new DrawOneStrategy());
        assertTrue(game.isStuck());
        assertEquals(GameStatus.STUCK, game.status());
    }

    @Test
    void notStuckWhenPartialTableauMoveExposesCardForFoundation() {
        Board board = Board.empty();
        board.tableau(0).placeRun(List.of(c(ACE, HEARTS), c(SIX, SPADES)));
        board.tableau(1).placeRun(List.of(c(SEVEN, DIAMONDS)));

        SolitaireGame game = SolitaireGame.fromBoard(board, new DrawOneStrategy());
        assertFalse(game.isStuck());
    }

    @Test
    void drawThreeDetectsStuckWhenPlayableCardIsUnreachableInStock() {
        Board board = Board.empty();
        // В режиме по 3 карты наверху сброса окажется только 5♣; A♥ недостижим
        board.stock().place(c(FIVE, CLUBS));
        board.stock().place(c(ACE, HEARTS));
        board.stock().place(c(EIGHT, DIAMONDS));

        SolitaireGame drawThree = SolitaireGame.fromBoard(board, new DrawThreeStrategy());
        assertTrue(drawThree.isStuck());

        SolitaireGame drawOne = SolitaireGame.fromBoard(board, new DrawOneStrategy());
        assertFalse(drawOne.isStuck());
    }

    @Test
    void undoAndRedoOnEmptyHistoryThrowIllegalMoveException() {
        SolitaireGame game = SolitaireGame.newGame(42);
        assertThrows(IllegalMoveException.class, game::undo);
        assertThrows(IllegalMoveException.class, game::redo);
    }

    @Test
    void availableMovesIncludesLegalMovesForDealtGame() {
        SolitaireGame game = SolitaireGame.newGame(42);
        List<MoveCommand> moves = game.availableMoves();
        assertFalse(moves.isEmpty());
        assertTrue(moves.stream().allMatch(m -> m.canExecute(game.board())));
    }
}