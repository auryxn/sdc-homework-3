package org.threads.stockboard;

/** Part 3: publishes quotes 1..updates, then raises the done flag (given). */
class QuoteWriter extends Thread {
    private final QuoteBoard board;
    private final int updates;

    QuoteWriter(QuoteBoard board, int updates) {
        super("QuoteWriter");
        this.board = board;
        this.updates = updates;
    }

    @Override
    public void run() {
        for (int p = 1; p <= updates; p++) {
            board.publish(p);
        }
        board.done = true;
    }
}
