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

class MoveCommandTest {

    private static Card c(solitaire.model.Rank rank, solitaire.model.Suit suit) {
        return new Card(rank, suit);
    }

    private static List<List<Card>> snapshot(Board board) {
        return board.allPiles().stream().map(Pile::cards).toList();
    }

    @Test
    void drawCommandDrawsUpToRequestedCountAndUndoesExactly() {
        Board board = Board.empty();
        board.stock().place(c(ACE, CLUBS));
        board.stock().place(c(TWO, CLUBS));
        List<List<Card>> before = snapshot(board);

        DrawCommand cmd = new DrawCommand(3);
        List<GameEvent> events = cmd.execute(board);

        assertEquals(List.of(new GameEvent.StockDrawn(List.of(c(TWO, CLUBS), c(ACE, CLUBS)))), events);
        assertTrue(board.stock().isEmpty());
        assertEquals(List.of(c(TWO, CLUBS), c(ACE, CLUBS)), board.waste().cards());

        cmd.undo(board);
        assertEquals(before, snapshot(board));

        // Повторное выполнение (redo) даёт тот же результат
        cmd.execute(board);
        assertTrue(board.stock().isEmpty());
        assertEquals(2, board.waste().size());
    }

    @Test
    void drawFromEmptyStockThrows() {
        Board board = Board.empty();
        assertThrows(IllegalMoveException.class, () -> new DrawCommand(1).execute(board));
    }

    @Test
    void recycleStockPreservesOrderAndIsReversible() {
        Board board = Board.empty();
        board.waste().place(c(ACE, HEARTS));
        board.waste().place(c(TWO, HEARTS));
        board.waste().place(c(THREE, HEARTS));
        List<List<Card>> before = snapshot(board);

        RecycleStockCommand recycle = new RecycleStockCommand();
        List<GameEvent> events = recycle.execute(board);

        assertEquals(List.of(new GameEvent.StockRecycled(3)), events);
        assertTrue(board.waste().isEmpty());
        assertEquals(c(ACE, HEARTS), board.stock().top().orElseThrow());

        recycle.undo(board);
        assertEquals(before, snapshot(board));
    }

    @Test
    void recycleFailsWhenStockNotEmptyOrWasteEmpty() {
        Board empty = Board.empty();
        assertThrows(IllegalMoveException.class, () -> new RecycleStockCommand().execute(empty));

        Board withStock = Board.empty();
        withStock.stock().place(c(ACE, SPADES));
        withStock.waste().place(c(TWO, SPADES));
        assertThrows(IllegalMoveException.class, () -> new RecycleStockCommand().execute(withStock));
    }

    @Test
    void wasteToTableauMovesCardAndUndoes() {
        Board board = Board.empty();
        board.waste().place(c(SIX, HEARTS));
        board.tableau(0).placeRun(List.of(c(SEVEN, SPADES)));
        List<List<Card>> before = snapshot(board);

        WasteToTableauCommand cmd = new WasteToTableauCommand(0);
        List<GameEvent> events = cmd.execute(board);

        assertEquals(1, events.size());
        assertInstanceOf(GameEvent.CardsMoved.class, events.get(0));
        assertTrue(board.waste().isEmpty());
        assertEquals(c(SIX, HEARTS), board.tableau(0).top().orElseThrow());

        cmd.undo(board);
        assertEquals(before, snapshot(board));
    }

    @Test
    void wasteToFoundationMovesCardAndUndoes() {
        Board board = Board.empty();
        board.waste().place(c(ACE, DIAMONDS));
        List<List<Card>> before = snapshot(board);

        WasteToFoundationCommand cmd = new WasteToFoundationCommand();
        cmd.execute(board);

        assertTrue(board.waste().isEmpty());
        assertEquals(c(ACE, DIAMONDS), board.foundation(DIAMONDS).top().orElseThrow());

        cmd.undo(board);
        assertEquals(before, snapshot(board));
    }

    @Test
    void tableauToTableauMovesRunFlipsHiddenCardAndUndoesCleanly() {
        Board board = Board.empty();
        board.tableau(0).dealFaceDown(c(NINE, CLUBS));
        board.tableau(0).placeRun(List.of(c(SIX, HEARTS), c(FIVE, SPADES)));
        board.tableau(1).placeRun(List.of(c(SEVEN, CLUBS)));
        List<List<Card>> before = snapshot(board);

        TableauToTableauCommand cmd = new TableauToTableauCommand(0, 1, 2);
        List<GameEvent> events = cmd.execute(board);

        assertEquals(2, events.size());
        assertEquals(new GameEvent.CardFlipped(0, c(NINE, CLUBS)), events.get(1));
        assertEquals(0, board.tableau(0).hiddenCount());
        assertEquals(3, board.tableau(1).size());

        cmd.undo(board);
        assertEquals(before, snapshot(board));
        assertEquals(1, board.tableau(0).hiddenCount());
        assertEquals(2, board.tableau(0).faceUpCount());
    }

    @Test
    void tableauToFoundationFlipsHiddenCardAndUndoesCleanly() {
        Board board = Board.empty();
        board.tableau(2).dealFaceDown(c(KING, HEARTS));
        board.tableau(2).placeRun(List.of(c(ACE, SPADES)));
        List<List<Card>> before = snapshot(board);

        TableauToFoundationCommand cmd = new TableauToFoundationCommand(2);
        List<GameEvent> events = cmd.execute(board);

        assertEquals(2, events.size());
        assertEquals(c(ACE, SPADES), board.foundation(SPADES).top().orElseThrow());
        assertEquals(0, board.tableau(2).hiddenCount());

        cmd.undo(board);
        assertEquals(before, snapshot(board));
        assertEquals(1, board.tableau(2).hiddenCount());
    }

    @Test
    void foundationToTableauReturnsCardAndUndoes() {
        Board board = Board.empty();
        board.foundation(HEARTS).place(c(ACE, HEARTS));
        board.foundation(HEARTS).place(c(TWO, HEARTS));
        board.tableau(3).placeRun(List.of(c(THREE, SPADES)));
        List<List<Card>> before = snapshot(board);

        FoundationToTableauCommand cmd = new FoundationToTableauCommand(HEARTS, 3);
        cmd.execute(board);

        assertEquals(1, board.foundation(HEARTS).size());
        assertEquals(c(TWO, HEARTS), board.tableau(3).top().orElseThrow());

        cmd.undo(board);
        assertEquals(before, snapshot(board));
    }

    @Test
    void compositeCommandExecutesAndUndoesInReverseOrder() {
        Board board = Board.empty();
        board.tableau(0).placeRun(List.of(c(TWO, CLUBS), c(ACE, CLUBS)));
        List<List<Card>> before = snapshot(board);

        CompositeCommand macro = new CompositeCommand(
                "Автосбор (2)",
                List.of(new TableauToFoundationCommand(0), new TableauToFoundationCommand(0)));
        macro.execute(board);

        assertTrue(board.tableau(0).isEmpty());
        assertEquals(2, board.foundation(CLUBS).size());

        macro.undo(board);
        assertEquals(before, snapshot(board));
    }

    @Test
    void compositeCommandRollsBackOnPartialFailure() {
        Board board = Board.empty();
        board.tableau(0).placeRun(List.of(c(FIVE, HEARTS), c(ACE, CLUBS)));
        List<List<Card>> before = snapshot(board);

        CompositeCommand failing = new CompositeCommand(
                "Некорректный макрос",
                List.of(new TableauToFoundationCommand(0), new TableauToFoundationCommand(0)));

        assertThrows(IllegalMoveException.class, () -> failing.execute(board));
        assertEquals(before, snapshot(board));
    }

    @Test
    void invalidCommandArgumentsThrowIllegalMoveException() {
        assertThrows(IllegalMoveException.class, () -> new DrawCommand(0));
        assertThrows(IllegalMoveException.class, () -> new WasteToTableauCommand(7));
        assertThrows(IllegalMoveException.class, () -> new TableauToTableauCommand(1, 1, 1));
        assertThrows(IllegalMoveException.class, () -> new TableauToTableauCommand(0, 1, 0));
    }
}