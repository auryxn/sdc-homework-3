package org.threads.stockboard;

/**
 * Part 3 (extension): a quote consists of two fields, bid and ask (given).
 * Invariant: {@code ask == bid + SPREAD} in every snapshot a reader takes.
 */
abstract class QuoteBoard {
    static final int SPREAD = 2;

    /** Set by the writer after the last quote. Given: do not change. */
    volatile boolean done;

    /** Publishes a new quote: bid = p and ask = p + SPREAD (two separate assignments). */
    abstract void publish(int p);

    /** Takes a snapshot (reads bid, then ask) and reports whether the invariant holds. */
    abstract boolean snapshotConsistent();
}
