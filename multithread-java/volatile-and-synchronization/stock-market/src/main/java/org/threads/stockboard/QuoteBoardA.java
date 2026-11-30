package org.threads.stockboard;

/**
 * Part 3, version A: all fields are protected individually (the same way as in Part 1 version B); nothing else is protected.
 */
class QuoteBoardA extends QuoteBoard {
    private volatile int bid = 0;
    private volatile int ask = SPREAD;

    @Override
    void publish(int p) {
        bid = p;
        ask = p + SPREAD;
    }

    @Override
    boolean snapshotConsistent() {
        int seenBid = bid;
        int seenAsk = ask;
        return seenAsk - seenBid == SPREAD;
    }
}
