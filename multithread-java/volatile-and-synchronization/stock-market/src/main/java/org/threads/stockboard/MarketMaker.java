package org.threads.stockboard;

/** Part 2: a thread that performs many price updates (given). */
class MarketMaker extends Thread {
    private final PriceBoard board;
    private final int updates;

    MarketMaker(int id, PriceBoard board, int updates) {
        super("MarketMaker-" + id);
        this.board = board;
        this.updates = updates;
    }

    @Override
    public void run() {
        for (int i = 0; i < updates; i++) {
            board.update(1);
        }
    }
}
