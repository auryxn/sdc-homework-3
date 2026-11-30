package org.threads.stockboard;

/**
 * Part 2, version B: the price is updated correctly, no update is ever lost.
 */
class PriceBoardB extends PriceBoard {
    private int price = 0;

    private final boolean widenWindow;

    /** @param widenWindow if true, yield between the read and the write (given) */
    PriceBoardB(boolean widenWindow) {
        this.widenWindow = widenWindow;
    }

    @Override
    synchronized void update(int delta) {
        int current = price;
        if (widenWindow) Thread.yield();
        int updated = current + delta;
        price = updated;
    }

    @Override
    synchronized int get() {
        return price;
    }
}
