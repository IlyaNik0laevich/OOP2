package solitaire.game;

import static org.junit.jupiter.api.Assertions.*;
import static solitaire.model.Rank.*;
import static solitaire.model.Suit.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import solitaire.model.Board;
import solitaire.model.Card;
import solitaire.model.Deck;
import solitaire.model.IllegalMoveException;
import solitaire.model.Pile;
import solitaire.model.Rank;
import solitaire.model.Suit;
import solitaire.model.Tableau;

class FullGameIntegrationTest {

    private record FullSnapshot(List<List<Card>> piles, List<Integer> hiddenCounts) {
        static FullSnapshot of(Board board) {
            return new FullSnapshot(
                    board.allPiles().stream().map(Pile::cards).toList(),
                    board.tableaus().stream().map(Tableau::hiddenCount).toList());
        }
    }

    @Test
    void fullGameFromFixedSeedRunsSilentlyAndSupportsFullUndoRedo() {
        PrintStream originalOut = System.out;
        PrintStream originalErr = System.err;
        ByteArrayOutputStream capturedOut = new ByteArrayOutputStream();
        ByteArrayOutputStream capturedErr = new ByteArrayOutputStream();

        System.setOut(new PrintStream(capturedOut, true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(capturedErr, true, StandardCharsets.UTF_8));
        try {
            SolitaireGame game = SolitaireGame.newGame(42L);
            FullSnapshot initial = FullSnapshot.of(game.board());

            List<GameEvent> events = new GreedyBot().play(game, 500);
            FullSnapshot finished = FullSnapshot.of(game.board());
            GameStatus finalStatus = game.status();

            assertFalse(events.isEmpty());
            assertTrue(game.moveCount() > 0);
            assertEquals(Deck.SIZE, game.board().cardCount());
            assertEquals(0, capturedOut.size(), "Механика не должна печатать в System.out");
            assertEquals(0, capturedErr.size(), "Механика не должна печатать в System.err");

            // Полный откат до стартовой раскладки
            while (game.canUndo()) {
                game.undo();
            }
            assertEquals(0, game.moveCount());
            assertEquals(initial, FullSnapshot.of(game.board()));

            // Полный повтор обратно до финального состояния
            while (game.canRedo()) {
                game.redo();
            }
            assertEquals(finished, FullSnapshot.of(game.board()));
            assertEquals(finalStatus, game.status());
        } finally {
            System.setOut(originalOut);
            System.setErr(originalErr);
        }
    }

    @Test
    void sameSeedProducesIdenticalFullGameRun() {
        SolitaireGame first = SolitaireGame.newGame(12345L);
        SolitaireGame second = SolitaireGame.newGame(12345L);

        List<GameEvent> firstEvents = new GreedyBot().play(first, 500);
        List<GameEvent> secondEvents = new GreedyBot().play(second, 500);

        assertEquals(FullSnapshot.of(first.board()), FullSnapshot.of(second.board()));
        assertEquals(first.moveCount(), second.moveCount());
        assertEquals(first.status(), second.status());
        assertEquals(firstEvents, secondEvents);
    }

    @Test
    void differentSeedsProduceDifferentGameRuns() {
        SolitaireGame first = SolitaireGame.newGame(1L);
        SolitaireGame second = SolitaireGame.newGame(2L);

        new GreedyBot().play(first, 500);
        new GreedyBot().play(second, 500);

        assertNotEquals(FullSnapshot.of(first.board()), FullSnapshot.of(second.board()));
    }

    @Test
    void drawThreeFullRunIsDeterministic() {
        SolitaireGame first = SolitaireGame.newGame(42L, new DrawThreeStrategy());
        SolitaireGame second = SolitaireGame.newGame(42L, new DrawThreeStrategy());

        List<GameEvent> firstEvents = new GreedyBot().play(first, 500);
        List<GameEvent> secondEvents = new GreedyBot().play(second, 500);

        assertEquals(FullSnapshot.of(first.board()), FullSnapshot.of(second.board()));
        assertEquals(firstEvents, secondEvents);
        assertEquals(Deck.SIZE, first.board().cardCount());
    }

    @Test
    void botCompletesEndgameToVictoryWithFlipAndDraw() {
        Board board = Board.empty();
        for (Suit suit : Suit.values()) {
            for (Rank rank : Rank.values()) {
                if (rank != QUEEN && rank != KING) {
                    board.foundation(suit).place(new Card(rank, suit));
                }
            }
        }
        board.tableau(0).dealFaceDown(new Card(KING, CLUBS));
        board.tableau(0).placeRun(List.of(new Card(QUEEN, CLUBS)));
        board.tableau(1).dealFaceDown(new Card(KING, DIAMONDS));
        board.tableau(1).placeRun(List.of(new Card(QUEEN, DIAMONDS)));
        board.tableau(2).placeRun(List.of(new Card(KING, HEARTS), new Card(QUEEN, SPADES)));
        board.stock().place(new Card(KING, SPADES));
        board.stock().place(new Card(QUEEN, HEARTS));

        SolitaireGame game = SolitaireGame.fromBoard(board, new DrawOneStrategy());
        FullSnapshot initial = FullSnapshot.of(game.board());

        List<GameEvent> events = new GreedyBot().play(game, 50);

        assertEquals(GameStatus.WON, game.status());
        assertEquals(Deck.SIZE, game.board().cardCount());
        assertTrue(events.stream().anyMatch(e -> e instanceof GameEvent.CardFlipped));
        assertTrue(events.stream().anyMatch(e -> e instanceof GameEvent.StockDrawn));
        assertTrue(events.stream().anyMatch(e -> e instanceof GameEvent.GameWon));

        while (game.canUndo()) {
            game.undo();
        }
        assertEquals(initial, FullSnapshot.of(game.board()));
        assertEquals(GameStatus.IN_PROGRESS, game.status());
    }

    @Test
    void gameTransitionsToStuckAfterLastUsefulMove() {
        Board board = Board.empty();
        board.tableau(0).placeRun(List.of(new Card(ACE, CLUBS)));
        board.tableau(1).placeRun(List.of(new Card(KING, SPADES)));
        board.stock().place(new Card(FOUR, HEARTS));

        SolitaireGame game = SolitaireGame.fromBoard(board, new DrawOneStrategy());
        assertEquals(GameStatus.IN_PROGRESS, game.status());

        List<GameEvent> events = game.moveTableauToFoundation(0);
        assertEquals(GameStatus.STUCK, game.status());
        assertTrue(events.stream().anyMatch(e -> e instanceof GameEvent.GameStuck));
        assertThrows(IllegalMoveException.class, () -> game.moveTableauToFoundation(1));
    }
}