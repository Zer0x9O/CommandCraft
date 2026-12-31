package io.github.zer0x9o.commandcraft.simulation;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Reproduce payment rules without loading Minecraft or a world. */
class ProductionQueueTest {
    /** An idle line must leave the treasury untouched. */
    @Test
    void idle() {
        assertEquals(42, new ProductionQueue().step(42));
    }

    /** Missing funds freeze progress until a deposit covers the next installment. */
    @Test
    void resume() {
        var q = new ProductionQueue();
        q.add(1000, 10);
        long money = 500;
        for (int i = 0; i < 7; i++) money = q.step(money);
        assertEquals(0, money);
        assertEquals(5, q.elapsed());
        money += 500;
        for (int i = 0; i < 5; i++) money = q.step(money);
        assertEquals(0, money);
        assertEquals(1, q.completed());
        assertEquals(0, q.pending());
    }

    /** Fractional installments cannot erase the final credit. */
    @Test
    void rounding() {
        var q = new ProductionQueue();
        q.add(100, 3);
        assertEquals(67, q.step(100));
        assertEquals(34, q.step(67));
        assertEquals(33, q.step(33));
        assertEquals(0, q.step(34));
    }

    /** Finish only the oldest order, even with surplus credits. */
    @Test
    void fifo() {
        var q = new ProductionQueue();
        q.add(5, 1);
        q.add(11, 1);
        assertEquals(11, q.step(16));
        assertEquals(1, q.pending());
        assertEquals(0, q.step(11));
    }

    /** Multiplying the maximum price by elapsed steps requires a long. */
    @Test
    void largeOrder() {
        var q = new ProductionQueue();
        q.add(Integer.MAX_VALUE, 2);
        assertEquals(0, q.step(q.step(Integer.MAX_VALUE)));
    }

    /** Reject invalid orders before mutating the line. */
    @Test
    void invalidInputs() {
        var q = new ProductionQueue();
        assertThrows(IllegalArgumentException.class, () -> q.add(0, 1));
        assertThrows(IllegalArgumentException.class, () -> q.add(1, -1));
        assertThrows(IllegalArgumentException.class, () -> q.step(-1));
        assertEquals(0, q.pending());
    }
}
