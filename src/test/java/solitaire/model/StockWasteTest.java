package solitaire.model;

import static org.junit.jupiter.api.Assertions.*;
import static solitaire.model.Rank.*;
import static solitaire.model.Suit.*;

import org.junit.jupiter.api.Test;

class StockWasteTest {

    @Test
    void stockDrawsLastPlacedCardFirst() {
        Stock stock = new Stock();
        stock.place(new Card(ACE, CLUBS));
        stock.place(new Card(TWO, CLUBS));
        assertEquals(new Card(TWO, CLUBS), stock.draw());
        assertEquals(new Card(ACE, CLUBS), stock.draw());
        assertTrue(stock.isEmpty());
    }

    @Test
    void drawFromEmptyStockThrows() {
        assertThrows(IllegalMoveException.class, () -> new Stock().draw());
    }

    @Test
    void wasteRemovesLastPlacedCardFirst() {
        Waste waste = new Waste();
        waste.place(new Card(ACE, HEARTS));
        waste.place(new Card(KING, SPADES));
        assertEquals(new Card(KING, SPADES), waste.top().orElseThrow());
        assertEquals(new Card(KING, SPADES), waste.removeTop());
        assertEquals(1, waste.size());
    }

    @Test
    void removeTopFromEmptyWasteThrows() {
        assertThrows(IllegalMoveException.class, () -> new Waste().removeTop());
    }
}
