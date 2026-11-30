package org.threads.stockboard;

/**
 * Part 2, version A: the price is protected only in the way you fixed Part 1.
 */
class PriceBoardA extends PriceBoard {
    // volatile gives visibility, but an increment is still not atomic.
    private volatile int price = 0;

    private final boolean widenWindow;

    /** @param widenWindow if true, yield between the read and the write (given) */
    PriceBoardA(boolean widenWindow) {
        this.widenWindow = widenWindow;
    }

    @Override
    void update(int delta) {
        int current = price;
        if (widenWindow) Thread.yield();
        int updated = current + delta;
        price = updated;
    }

    @Override
    int get() {
        return price;
    }
}
