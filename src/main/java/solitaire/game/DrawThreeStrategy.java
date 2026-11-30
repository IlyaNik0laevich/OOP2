package solitaire.game;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import solitaire.model.Board;
import solitaire.model.Card;

/**
 * Стратегия добора по три карты.
 * При прокрутке без изменения остальных стопок достижимы только те карты,
 * которые оказываются наверху сброса на одном из шагов цикла.
 */
public final class DrawThreeStrategy implements DrawStrategy {

    private static final int DRAW_COUNT = 3;

    @Override
    public int drawCount() {
        return DRAW_COUNT;
    }

    @Override
    public String name() {
        return "по 3 карты";
    }

    @Override
    public Set<Card> reachableStockWasteCards(Board board) {
        Deque<Card> simStock = new ArrayDeque<>();
        board.stock().cards().forEach(simStock::push);
        Deque<Card> simWaste = new ArrayDeque<>();
        board.waste().cards().forEach(simWaste::push);

        if (simStock.isEmpty() && simWaste.isEmpty()) {
            return Set.of();
        }

        record CycleState(int stockSize, Card wasteTop) {
        }

        Set<Card> reachable = new HashSet<>();
        Set<CycleState> visited = new HashSet<>();

        while (true) {
            Card wasteTop = simWaste.peek();
            if (wasteTop != null) {
                reachable.add(wasteTop);
            }
            if (!visited.add(new CycleState(simStock.size(), wasteTop))) {
                break;
            }
            if (!simStock.isEmpty()) {
                int toDraw = Math.min(DRAW_COUNT, simStock.size());
                for (int i = 0; i < toDraw; i++) {
                    simWaste.push(simStock.pop());
                }
            } else {
                while (!simWaste.isEmpty()) {
                    simStock.push(simWaste.pop());
                }
            }
        }
        return Set.copyOf(reachable);
    }
}