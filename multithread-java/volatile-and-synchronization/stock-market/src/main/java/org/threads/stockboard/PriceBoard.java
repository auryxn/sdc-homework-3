package org.threads.stockboard;

/**
 * Part 2: a shared price that several market makers update concurrently (given).
 */
abstract class PriceBoard {
    /** Adds {@code delta} to the price. */
    abstract void update(int delta);

    /** Returns the current price. */
    abstract int get();
}
