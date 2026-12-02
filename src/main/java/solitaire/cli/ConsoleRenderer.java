package solitaire.cli;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import solitaire.game.GameEvent;
import solitaire.game.GameStatus;
import solitaire.game.SolitaireGame;
import solitaire.model.Board;
import solitaire.model.Card;
import solitaire.model.Foundation;
import solitaire.model.Pile;
import solitaire.model.Suit;
import solitaire.model.Tableau;

/**
 * Форматирует состояние раскладки и события партии в текстовый вид для консоли.
 * Не выполняет вывод напрямую — возвращает готовые строки.
 */
public final class ConsoleRenderer {

    private static final String COLUMN_FORMAT = "%-6s";

    /**
     * Форматирует текущее состояние партии и раскладку стола.
     *
     * @param game партия
     * @return многострочное представление стола
     */
    public String renderBoard(SolitaireGame game) {
        Objects.requireNonNull(game, "game");
        Board board = game.board();
        StringBuilder sb = new StringBuilder();

        sb.append("=== Косынка | ");
        game.seed().ifPresentOrElse(
                s -> sb.append("посев: ").append(s),
                () -> sb.append("пользовательская раскладка"));
        sb.append(" | добор: ").append(game.drawStrategy().name());
        sb.append(" | ходов: ").append(game.moveCount());
        sb.append(" | статус: ").append(formatStatus(game.status()));
        sb.append(" ===\n");

        String stockView = board.stock().isEmpty()
                ? "[  ] (0)"
                : "[##] (" + board.stock().size() + ")";
        String wasteView = formatWaste(board.waste());
        sb.append("Запас: ").append(stockView)
                .append("   Сброс: ").append(wasteView).append('\n');

        sb.append("Дома:  ");
        for (Suit suit : Suit.values()) {
            Foundation f = board.foundation(suit);
            String top = f.top().map(Card::toString).orElse("--");
            sb.append(suit.symbol()).append(':').append(String.format("%-4s", top)).append("  ");
        }
        sb.append("\n\n");

        for (int col = 1; col <= Board.TABLEAU_COUNT; col++) {
            sb.append(String.format(COLUMN_FORMAT, "[" + col + "]"));
        }
        sb.append('\n');

        List<Tableau> tableaus = board.tableaus();
        List<List<Card>> columnCards = tableaus.stream().map(Pile::cards).toList();
        int maxRows = tableaus.stream().mapToInt(Pile::size).max().orElse(0);

        if (maxRows == 0) {
            sb.append("(все столбцы пусты)\n");
            return sb.toString();
        }

        for (int row = 0; row < maxRows; row++) {
            for (int col = 0; col < Board.TABLEAU_COUNT; col++) {
                Tableau tableau = tableaus.get(col);
                List<Card> cards = columnCards.get(col);
                String cell;
                if (row >= cards.size()) {
                    cell = "";
                } else if (row < tableau.hiddenCount()) {
                    cell = "[##]";
                } else {
                    cell = cards.get(row).toString();
                }
                sb.append(String.format(COLUMN_FORMAT, cell));
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    /**
     * Форматирует одно событие партии в строку журнала.
     *
     * @param event событие партии
     * @return текстовое описание события
     */
    public String formatEvent(GameEvent event) {
        Objects.requireNonNull(event, "event");
        return switch (event) {
            case GameEvent.StockDrawn(var cards) ->
                    "Добор из запаса: " + formatCards(cards);
            case GameEvent.StockRecycled(var count) ->
                    "Пересборка сброса в запас (" + count + " карт)";
            case GameEvent.CardsMoved(var from, var to, var cards) ->
                    "Перенос " + formatCards(cards) + ": " + from.label() + " -> " + to.label();
            case GameEvent.CardFlipped(var tableauIndex, var card) ->
                    "Вскрыта карта в столбце " + (tableauIndex + 1) + ": " + card;
            case GameEvent.AutoCollectCompleted(var movedCount) ->
                    movedCount == 0
                            ? "Автосбор: нет карт для отправки в дом"
                            : "Автосбор завершён: в дом отправлено карт — " + movedCount;
            case GameEvent.MoveUndone(var description) ->
                    "Отмена хода: " + description;
            case GameEvent.MoveRedone(var description) ->
                    "Повтор хода: " + description;
            case GameEvent.GameWon(var moveCount) ->
                    "ПОБЕДА! Все четыре дома собраны за ходов: " + moveCount;
            case GameEvent.GameStuck(var moveCount) ->
                    "ТУПИК: полезных ходов не осталось (выполнено ходов: " + moveCount + ")";
        };
    }

    /**
     * Форматирует список событий, по одному на строку.
     *
     * @param events список событий
     * @return отформатированный фрагмент журнала
     */
    public String formatEvents(List<GameEvent> events) {
        Objects.requireNonNull(events, "events");
        return events.stream()
                .map(this::formatEvent)
                .collect(Collectors.joining("\n"));
    }

    private String formatWaste(Pile waste) {
        if (waste.isEmpty()) {
            return "[  ] (0)";
        }
        List<Card> cards = waste.cards();
        int from = Math.max(0, cards.size() - 3);
        String visible = cards.subList(from, cards.size()).stream()
                .map(Card::toString)
                .collect(Collectors.joining(" "));
        return visible + " (верх: " + waste.top().orElseThrow() + ", всего: " + cards.size() + ")";
    }

    private String formatCards(List<Card> cards) {
        return cards.stream().map(Card::toString).collect(Collectors.joining(" "));
    }

    private String formatStatus(GameStatus status) {
        return switch (status) {
            case IN_PROGRESS -> "в игре";
            case WON -> "победа";
            case STUCK -> "тупик";
        };
    }
}