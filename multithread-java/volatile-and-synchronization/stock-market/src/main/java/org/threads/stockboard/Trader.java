package org.threads.stockboard;

/**
 * Part 1: a trader that watches the board until the market closes.
 */
class Trader extends Thread {

    /** Which flag/loop variant this trader uses (given). */
    enum Mode {
        /** Watches flagA in a tight loop. */
        A,
        /** Watches flagB in a tight loop. */
        B,
        /** Watches flagA, but waits 1 ms in every iteration. */
        A_WITH_SLEEP
    }

    private final FlagBoard board;
    private final Mode mode;
    private final boolean verbose;
    /** Written by this thread, read by main after join(). */
    long ticks;

    Trader(int id, FlagBoard board, Mode mode, boolean verbose) {
        super("Trader-" + id);
        this.board = board;
        this.mode = mode;
        this.verbose = verbose;
        setDaemon(true); // a stuck trader must not keep the program alive
    }

    @Override
    public void run() {
        long t = 0; // local tick counter
        switch (mode) {
            case A -> {
                while (board.flagA) {
                    t++;
                }
            }
            case B -> {
                while (board.flagB) {
                    t++;
                }
            }
            case A_WITH_SLEEP -> {
                while (board.flagA) {
                    t++;
                    StockBoard.sleepMs(1);
                }
            }
        }
        ticks = t;
        if (verbose) {
            System.out.printf("[%s] market closed after %d ticks%n", getName(), ticks);
        }
    }
}
