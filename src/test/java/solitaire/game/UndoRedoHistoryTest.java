package solitaire.game;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class UndoRedoHistoryTest {

    @Test
    void emptyHistoryCannotUndoOrRedo() {
        UndoRedoHistory<String> history = new UndoRedoHistory<>();
        assertFalse(history.canUndo());
        assertFalse(history.canRedo());
        assertEquals(Optional.empty(), history.popForUndo());
        assertEquals(Optional.empty(), history.popForRedo());
    }

    @Test
    void undoAndRedoFollowLifoOrder() {
        UndoRedoHistory<String> history = new UndoRedoHistory<>();
        history.record("first");
        history.record("second");

        assertEquals(List.of("first", "second"), history.appliedActions());
        assertEquals(Optional.of("second"), history.popForUndo());
        assertEquals(Optional.of("first"), history.popForUndo());
        assertFalse(history.canUndo());
        assertTrue(history.canRedo());

        assertEquals(Optional.of("first"), history.popForRedo());
        assertEquals(Optional.of("second"), history.popForRedo());
        assertFalse(history.canRedo());
    }

    @Test
    void recordingNewActionClearsRedoBranch() {
        UndoRedoHistory<String> history = new UndoRedoHistory<>();
        history.record("a");
        history.record("b");
        history.popForUndo();
        assertTrue(history.canRedo());

        history.record("c");
        assertFalse(history.canRedo());
        assertEquals(0, history.redoSize());
        assertEquals(List.of("a", "c"), history.appliedActions());
    }

    @Test
    void clearEmptiesBothStacks() {
        UndoRedoHistory<String> history = new UndoRedoHistory<>();
        history.record("a");
        history.popForUndo();
        history.clear();
        assertEquals(0, history.undoSize());
        assertEquals(0, history.redoSize());
    }
}