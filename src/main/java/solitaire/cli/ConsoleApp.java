package solitaire.cli;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import solitaire.game.DrawOneStrategy;
import solitaire.game.DrawStrategy;
import solitaire.game.DrawThreeStrategy;
import solitaire.game.GameEvent;
import solitaire.game.GameStatus;
import solitaire.game.GreedyBot;
import solitaire.game.MoveCommand;
import solitaire.game.SolitaireGame;
import solitaire.model.IllegalMoveException;
import solitaire.model.Suit;

/**
 * Консольное приложение для игры в «Косынку» и автоматического прогона партии ботом.
 * Взаимодействует с моделью исключительно через публичный API {@link SolitaireGame}.
 */
public final class ConsoleApp {

    private static final long DEFAULT_SEED = 42L;
    private static final int DEFAULT_MAX_BOT_MOVES = 500;

    private final BufferedReader in;
    private final PrintStream out;
    private final ConsoleRenderer renderer;
    private final GreedyBot bot;

    /**
     * Создаёт консольное приложение с заданными потоками ввода и вывода.
     *
     * @param in  поток ввода команд
     * @param out поток вывода доски и журнала
     */
    public ConsoleApp(BufferedReader in, PrintStream out) {
        this.in = Objects.requireNonNull(in, "in");
        this.out = Objects.requireNonNull(out, "out");
        this.renderer = new ConsoleRenderer();
        this.bot = new GreedyBot();
    }

    /**
     * Точка входа консольного приложения.
     * Поддерживаемые аргументы: {@code --seed <число>}, {@code --draw <1|3>},
     * {@code --bot}, {@code --max-moves <число>}, {@code --help}.
     *
     * @param args аргументы командной строки
     * @throws IOException при ошибке чтения стандартного ввода
     */
    public static void main(String[] args) throws IOException {
        long seed = DEFAULT_SEED;
        int drawCount = 1;
        boolean botMode = false;
        int maxBotMoves = DEFAULT_MAX_BOT_MOVES;

        try {
            for (int i = 0; i < args.length; i++) {
                switch (args[i]) {
                    case "--seed" -> seed = Long.parseLong(requireArgValue(args, ++i, "--seed"));
                    case "--draw" -> drawCount = Integer.parseInt(requireArgValue(args, ++i, "--draw"));
                    case "--bot" -> botMode = true;
                    case "--max-moves" -> maxBotMoves = Integer.parseInt(
                            requireArgValue(args, ++i, "--max-moves"));
                    case "--help", "-h" -> {
                        printCliUsage(System.out);
                        return;
                    }
                    default -> throw new IllegalArgumentException("Неизвестный аргумент: " + args[i]);
                }
            }
        } catch (IllegalArgumentException ex) {
            System.err.println("Ошибка параметров запуска: " + ex.getMessage());
            printCliUsage(System.err);
            return;
        }

        DrawStrategy strategy;
        if (drawCount == 1) {
            strategy = new DrawOneStrategy();
        } else if (drawCount == 3) {
            strategy = new DrawThreeStrategy();
        } else {
            System.err.println("Режим --draw поддерживает только значения 1 или 3");
            return;
        }

        SolitaireGame game = SolitaireGame.newGame(seed, strategy);
        BufferedReader reader = new BufferedReader(
                new InputStreamReader(System.in, StandardCharsets.UTF_8));
        ConsoleApp app = new ConsoleApp(reader, System.out);

        if (botMode) {
            app.runBot(game, maxBotMoves);
        } else {
            app.runInteractive(game);
        }
    }

    /**
     * Прогоняет партию встроенным ботом и печатает стартовый стол, журнал событий и итог.
     *
     * @param game     партия
     * @param maxMoves максимальное число ходов бота
     */
    public void runBot(SolitaireGame game, int maxMoves) {
        Objects.requireNonNull(game, "game");
        out.println(renderer.renderBoard(game));
        out.println("--- Автопрогон ботом (лимит ходов: " + maxMoves + ") ---");

        List<GameEvent> events = bot.play(game, maxMoves);
        if (events.isEmpty()) {
            out.println("Бот не смог выполнить ни одного хода.");
        } else {
            out.println(renderer.formatEvents(events));
        }
        out.println();
        out.println(renderer.renderBoard(game));
    }

    /**
     * Запускает интерактивный цикл управления партией с консоли.
     *
     * @param game партия
     * @throws IOException при ошибке чтения из входного потока
     */
    public void runInteractive(SolitaireGame game) throws IOException {
        Objects.requireNonNull(game, "game");
        out.println("Добро пожаловать в «Косынку»! Введите 'help' для списка команд.");
        out.println();
        out.println(renderer.renderBoard(game));

        while (true) {
            out.print("> ");
            out.flush();
            String line = in.readLine();
            if (line == null) {
                break;
            }
            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (!handleCommand(game, trimmed)) {
                break;
            }
        }
        out.println("Выход из партии.");
    }

    private boolean handleCommand(SolitaireGame game, String input) {
        String[] parts = input.split("\\s+");
        String cmd = parts[0].toLowerCase(Locale.ROOT);
        try {
            switch (cmd) {
                case "quit", "q", "exit" -> {
                    return false;
                }
                case "help", "?" -> printHelp();
                case "board", "b" -> out.println(renderer.renderBoard(game));
                case "log" -> printLog(game);
                case "hint" -> printHint(game);
                case "draw", "d" -> printEventsAndBoard(game, game.drawOrRecycle());
                case "auto", "a" -> printEventsAndBoard(game, game.autoCollect());
                case "undo", "u" -> printEventsAndBoard(game, game.undo());
                case "redo", "r" -> printEventsAndBoard(game, game.redo());
                case "wf" -> printEventsAndBoard(game, game.moveWasteToFoundation());
                case "wt" -> {
                    requireArgCount(parts, 2, "wt <столбец 1..7>");
                    int to = parseColumnIndex(parts[1]);
                    printEventsAndBoard(game, game.moveWasteToTableau(to));
                }
                case "tf" -> {
                    requireArgCount(parts, 2, "tf <столбец 1..7>");
                    int from = parseColumnIndex(parts[1]);
                    printEventsAndBoard(game, game.moveTableauToFoundation(from));
                }
                case "tt" -> {
                    if (parts.length < 3 || parts.length > 4) {
                        throw new IllegalArgumentException("Формат: tt <откуда 1..7> <куда 1..7> [кол-во]");
                    }
                    int from = parseColumnIndex(parts[1]);
                    int to = parseColumnIndex(parts[2]);
                    int count = parts.length == 4 ? parsePositiveInt(parts[3], "кол-во") : 1;
                    printEventsAndBoard(game, game.moveTableauToTableau(from, to, count));
                }
                case "ft" -> {
                    requireArgCount(parts, 3, "ft <масть c|d|h|s> <столбец 1..7>");
                    Suit suit = parseSuit(parts[1]);
                    int to = parseColumnIndex(parts[2]);
                    printEventsAndBoard(game, game.moveFoundationToTableau(suit, to));
                }
                case "bot" -> handleBotCommand(game, parts);
                default -> out.println("Неизвестная команда: '" + cmd + "'. Введите 'help' для справки.");
            }
        } catch (IllegalMoveException | IllegalArgumentException ex) {
            out.println("Ошибка: " + ex.getMessage());
        }
        return true;
    }

    private void handleBotCommand(SolitaireGame game, String[] parts) {
        if (game.status() != GameStatus.IN_PROGRESS) {
            out.println("Партия уже завершена (статус: " + game.status() + ").");
            return;
        }
        if (parts.length == 1) {
            Optional<MoveCommand> move = bot.chooseMove(game);
            if (move.isEmpty()) {
                out.println("Бот не нашёл доступного хода.");
                return;
            }
            printEventsAndBoard(game, game.apply(move.get()));
            return;
        }
        int steps = "all".equalsIgnoreCase(parts[1])
                ? DEFAULT_MAX_BOT_MOVES
                : parsePositiveInt(parts[1], "число шагов");
        printEventsAndBoard(game, bot.play(game, steps));
    }

    private void printEventsAndBoard(SolitaireGame game, List<GameEvent> events) {
        if (!events.isEmpty()) {
            out.println(renderer.formatEvents(events));
        }
        out.println();
        out.println(renderer.renderBoard(game));
    }

    private void printHint(SolitaireGame game) {
        List<MoveCommand> moves = game.availableMoves();
        if (moves.isEmpty()) {
            out.println("Доступных ходов нет.");
            return;
        }
        out.println("Доступные ходы (" + moves.size() + "):");
        for (int i = 0; i < moves.size(); i++) {
            out.println("  " + (i + 1) + ". " + moves.get(i).describe());
        }
        bot.chooseMove(game).ifPresent(
                recommended -> out.println("Рекомендация бота: " + recommended.describe()));
    }

    private void printLog(SolitaireGame game) {
        List<GameEvent> log = game.eventLog();
        if (log.isEmpty()) {
            out.println("Журнал событий пока пуст.");
            return;
        }
        out.println("--- Журнал событий (" + log.size() + ") ---");
        for (int i = 0; i < log.size(); i++) {
            out.println((i + 1) + ". " + renderer.formatEvent(log.get(i)));
        }
    }

    private void printHelp() {
        out.println("""
                Команды:
                  draw | d                    — добрать из запаса или пересобрать сброс
                  wt <col>                    — из сброса в столбец (1..7)
                  wf                          — из сброса в дом
                  tt <from> <to> [count]      — из столбца в столбец (по умолчанию 1 карта)
                  tf <col>                    — из столбца в дом
                  ft <c|d|h|s> <col>          — из дома (♣|♦|♥|♠) обратно в столбец
                  auto | a                    — автосбор доступных карт в дом
                  undo | u                    — отменить последний ход
                  redo | r                    — повторить отменённый ход
                  hint                        — список доступных ходов и совет бота
                  bot [N|all]                 — 1 ход бота, N ходов или до конца партии
                  log                         — показать журнал событий
                  board | b                   — показать раскладку
                  help | ?                    — справка
                  quit | q                    — выход""");
    }

    private static void printCliUsage(PrintStream stream) {
        stream.println("""
                Использование: java -cp target/classes solitaire.cli.ConsoleApp [опции]
                  --seed <число>       зерно генератора случайных чисел (по умолчанию 42)
                  --draw <1|3>         добор из запаса по 1 или по 3 карты (по умолчанию 1)
                  --bot                автоматический прогон партии встроенным ботом
                  --max-moves <число>  лимит ходов для режима --bot (по умолчанию 500)
                  --help               показать эту справку""");
    }

    private static String requireArgValue(String[] args, int index, String flag) {
        if (index >= args.length) {
            throw new IllegalArgumentException("Не указано значение для " + flag);
        }
        return args[index];
    }

    private static void requireArgCount(String[] parts, int expected, String usage) {
        if (parts.length != expected) {
            throw new IllegalArgumentException("Формат: " + usage);
        }
    }

    private static int parseColumnIndex(String token) {
        int col = parsePositiveInt(token, "номер столбца");
        return col - 1;
    }

    private static int parsePositiveInt(String token, String fieldName) {
        try {
            int value = Integer.parseInt(token);
            if (value < 1) {
                throw new IllegalArgumentException(fieldName + " должен быть не меньше 1: " + token);
            }
            return value;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Ожидалось целое число (" + fieldName + "): " + token);
        }
    }

    private static Suit parseSuit(String token) {
        return switch (token.toLowerCase(Locale.ROOT)) {
            case "c", "clubs", "♣" -> Suit.CLUBS;
            case "d", "diamonds", "♦" -> Suit.DIAMONDS;
            case "h", "hearts", "♥" -> Suit.HEARTS;
            case "s", "spades", "♠" -> Suit.SPADES;
            default -> throw new IllegalArgumentException(
                    "Неизвестная масть: '" + token + "'. Используйте c, d, h или s.");
        };
    }
}