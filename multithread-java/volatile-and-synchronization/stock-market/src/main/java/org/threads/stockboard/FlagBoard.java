package org.threads.stockboard;

/**
 * Part 1: the "market open" flag, declared twice so both versions can be compared
 * in one program run.
 */
class FlagBoard {
    /** Version A (given): a plain field. */
    boolean flagA = true;

    /**
     * Version B: volatile guarantees that the write performed by the main
     * thread becomes visible to the traders' tight loops.
     */
    volatile boolean flagB = true;

    /** Closes the market (given). */
    void close() {
        flagA = false;
        flagB = false;
    }
}
