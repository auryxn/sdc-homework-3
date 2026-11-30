package org.threads.stockboard;

/**
 * Part 3, version B: the writer is protected, the readers are NOT.
 */
class QuoteBoardB extends QuoteBoard {
    private int bid = 0;
    private int ask = SPREAD;

    @Override
    synchronized void publish(int p) {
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
