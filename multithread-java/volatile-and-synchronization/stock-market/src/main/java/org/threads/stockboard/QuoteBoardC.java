package org.threads.stockboard;

/**
 * Part 3, version C: both the writer and the readers are protected.
 */
class QuoteBoardC extends QuoteBoard {
    private int bid = 0;
    private int ask = SPREAD;

    @Override
    synchronized void publish(int p) {
        bid = p;
        ask = p + SPREAD;
    }

    @Override
    synchronized boolean snapshotConsistent() {
        int seenBid = bid;
        int seenAsk = ask;
        return seenAsk - seenBid == SPREAD;
    }
}
