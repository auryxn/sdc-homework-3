package org.threads.stockboard;

/** Part 3: takes snapshots until the writer is done and counts broken ones (given). */
class QuoteReader extends Thread {
    private final QuoteBoard board;
    /** Private counters, read by main after join(). */
    long observations;
    long broken;

    QuoteReader(int id, QuoteBoard board) {
        super(String.format("QuoteReader-%02d", id));
        this.board = board;
    }

    @Override
    public void run() {
        long obs = 0;
        long bad = 0;
        while (!board.done) {
            obs++;
            if (!board.snapshotConsistent()) bad++;
        }
        observations = obs;
        broken = bad;
    }
}
