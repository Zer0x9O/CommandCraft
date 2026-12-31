package io.github.zer0x9o.commandcraft.simulation;

import java.util.ArrayDeque;

/** Single category FIFO. Only the simulation thread may mutate its orders. */
public final class ProductionQueue {
    /** Immutable total cost and number of successful payment steps. */
    private record Order(int cost, int duration) {}

    private final ArrayDeque<Order> orders = new ArrayDeque<>();
    // Progress belongs only to the head order. Completion resets it before the next step.
    private int elapsed;
    private int completed;

    /** Create an idle production line. */
    public ProductionQueue() {}

    /**
     * Enqueue without reserving money. The caller owns the shared treasury.
     *
     * @param cost total whole credits
     * @param duration number of funded steps
     * @throws IllegalArgumentException if either input is nonpositive
     */
    public void add(int cost, int duration) {
        if (cost <= 0 || duration <= 0) throw new IllegalArgumentException("Invalid order");
        orders.addLast(new Order(cost, duration));
    }

    /**
     * Advance at most one order. A failed payment leaves its progress intact.
     *
     * @param credits available whole credits
     * @return remaining treasury after this step
     * @throws IllegalArgumentException for a negative balance
     */
    public long step(long credits) {
        if (credits < 0) throw new IllegalArgumentException("Negative treasury");
        Order order = orders.peekFirst();
        if (order == null) return credits;
        // Cumulative rounding makes 100 credits over 3 ticks cost 33, 33, 34.
        long price = order.cost();
        long due = price * (elapsed + 1) / order.duration() - price * elapsed / order.duration();
        // A failed step must not consume credits or advance the queue.
        if (due > credits) return credits;
        if (++elapsed == order.duration()) {
            completed++;
            orders.removeFirst();
            elapsed = 0;
        }
        return credits - due;
    }

    /**
     * @return funded steps for the current order
     */
    public int elapsed() {
        return elapsed;
    }

    /**
     * @return orders still waiting or in progress
     */
    public int pending() {
        return orders.size();
    }

    /**
     * @return total finished orders since creation
     */
    public int completed() {
        return completed;
    }
}
