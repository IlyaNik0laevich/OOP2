package solitaire.cli;

import static org.junit.jupiter.api.Assertions.*;
import static solitaire.model.Rank.*;
import static solitaire.model.Suit.*;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import solitaire.game.GameEvent;
import solitaire.game.PileRef;
import solitaire.game.SolitaireGame;
import solitaire.model.Card;

class ConsoleAppTest {

    @Test
    void rendererFormatsAllGameEventsAndBoard() {
        ConsoleRenderer renderer = new ConsoleRenderer();
        SolitaireGame game = SolitaireGame.newGame(42L);

        String boardText = renderer.renderBoard(game);
        assertTrue(boardText.contains("посев: 42"));
        assertTrue(boardText.contains("Запас: [##] (24)"));
        assertTrue(boardText.contains("[1]"));
        assertTrue(boardText.contains("[7]"));

        List<GameEvent> allEvents = List.of(
                new GameEvent.StockDrawn(List.of(new Card(ACE, SPADES))),
                new GameEvent.StockRecycled(5),
                new GameEvent.CardsMoved(PileRef.waste(), PileRef.tableau(0), List.of(new Card(KING, HEARTS))),
                new GameEvent.CardFlipped(2, new Card(QUEEN, CLUBS)),
                new GameEvent.AutoCollectCompleted(3),
                new GameEvent.MoveUndone("Добор"),
                new GameEvent.MoveRedone("Добор"),
                new GameEvent.GameWon(100),
                new GameEvent.GameStuck(40));

        String formatted = renderer.formatEvents(allEvents);
        assertTrue(formatted.contains("A♠"));
        assertTrue(formatted.contains("Пересборка"));
        assertTrue(formatted.contains("K♥"));
        assertTrue(formatted.contains("Вскрыта карта в столбце 3"));
        assertTrue(formatted.contains("Автосбор завершён"));
        assertTrue(formatted.contains("Отмена хода"));
        assertTrue(formatted.contains("Повтор хода"));
        assertTrue(formatted.contains("ПОБЕДА"));
        assertTrue(formatted.contains("ТУПИК"));
    }

    @Test
    void interactiveSessionHandlesCommandsErrorsUndoRedoAndQuit() throws IOException {
        String script = String.join("\n",
                "help",
                "draw",
                "undo",
                "redo",
                "hint",
                "unknown_cmd",
                "tf 99",
                "log",
                "quit") + "\n";

        ByteArrayOutputStream outBytes = new ByteArrayOutputStream();
        ConsoleApp app = new ConsoleApp(
                new BufferedReader(new StringReader(script)),
                new PrintStream(outBytes, true, StandardCharsets.UTF_8));

        SolitaireGame game = SolitaireGame.newGame(42L);
        app.runInteractive(game);

        String output = outBytes.toString(StandardCharsets.UTF_8);
        assertEquals(1, game.moveCount());
        assertEquals(1, game.board().waste().size());
        assertTrue(output.contains("Добор из запаса"));
        assertTrue(output.contains("Отмена хода"));
        assertTrue(output.contains("Повтор хода"));
        assertTrue(output.contains("Неизвестная команда"));
        assertTrue(output.contains("Ошибка:"));
        assertTrue(output.contains("Журнал событий"));
        assertTrue(output.contains("Выход из партии."));
    }

    @Test
    void botModeRunsAndLogsEvents() {
        ByteArrayOutputStream outBytes = new ByteArrayOutputStream();
        ConsoleApp app = new ConsoleApp(
                new BufferedReader(new StringReader("")),
                new PrintStream(outBytes, true, StandardCharsets.UTF_8));

        SolitaireGame game = SolitaireGame.newGame(42L);
        app.runBot(game, 200);

        String output = outBytes.toString(StandardCharsets.UTF_8);
        assertTrue(game.moveCount() > 0);
        assertTrue(output.contains("Автопрогон ботом"));
        assertTrue(output.contains("посев: 42"));
    }
}