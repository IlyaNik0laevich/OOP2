package solitaire.game;

import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import solitaire.model.Board;
import solitaire.model.Card;

/** Стратегия добора по одной карте: при прокрутке достижима любая карта запаса и сброса. */
public final class DrawOneStrategy implements DrawStrategy {

    @Override
    public int drawCount() {
        return 1;
    }

    @Override
    public String name() {
        return "по 1 карте";
    }

    @Override
    public Set<Card> reachableStockWasteCards(Board board) {
        return Stream.concat(board.stock().cards().stream(), board.waste().cards().stream())
                .collect(Collectors.toUnmodifiableSet());
    }
}