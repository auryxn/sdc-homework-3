package org.threads.stockboard;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Stock Price Board: experiment driver (given, do not change; for experiments
 * you may temporarily change the constants, but submit results with the originals).
 *
 * Arguments (any combination, default = all parts):
 *   part1 | part2 | part3   run only the listed parts
 *   widen                   yield between read and write in Part 2 (for machines with few cores)
 *
 * Note: if traders get stuck in Part 1, they keep spinning until the program exits and
 * take CPU time from later experiments. Therefore Part 1 runs LAST by default.
 */
public class StockBoard {

    static final int TRADERS = 4;
    static final int MARKET_MAKERS = 4;
    static final int UPDATES = 1_000_000;
    static final int READERS = 3;
    static final int QUOTE_UPDATES = 1_000_000;
    static final int REPEATS = 10;
    static final long OPEN_MS = 500;
    static final long JOIN_TIMEOUT_MS = 2000;

    static void main(String[] args) throws Exception {
        Set<String> a = Set.of(args);
        boolean widen = a.contains("widen");
        boolean any = a.contains("part1") || a.contains("part2") || a.contains("part3");

        System.out.printf("Processors: %d%n", Runtime.getRuntime().availableProcessors());

        if (!any || a.contains("part2")) part2(widen);
        if (!any || a.contains("part3")) part3();
        if (!any || a.contains("part1")) part1();
    }

    // ------------------------------------------------------------------
    // Part 1
    // ------------------------------------------------------------------
    static void part1() throws Exception {
        runPart1("Part 1, version B: your fixed flag", Trader.Mode.B);
        runPart1("Part 1, experiment: version A with a 1 ms wait in the loop", Trader.Mode.A_WITH_SLEEP);
        runPart1("Part 1, version A: plain flag", Trader.Mode.A);
    }

    static void runPart1(String title, Trader.Mode mode) throws Exception {
        System.out.printf("%n=== %s ===", title);
        int totalStuck = 0;
        for (int rep = 1; rep <= REPEATS; rep++) {
            int stuck = closeMarket(mode, rep == 1);
            System.out.printf("Repetition %2d: stuck traders = %d%n", rep, stuck);
            totalStuck += stuck;
        }
        System.out.printf("Total stuck traders: %d of %d%n", totalStuck, TRADERS * REPEATS);
    }

    /** One experiment: returns the number of traders that did not notice the closing. */
    static int closeMarket(Trader.Mode mode, boolean verbose) throws InterruptedException {
        FlagBoard board = new FlagBoard();
        List<Trader> traders = new ArrayList<>();
        for (int i = 1; i <= TRADERS; i++) {
            Trader t = new Trader(i, board, mode, verbose);
            traders.add(t);
            t.start();
        }

        Thread.sleep(OPEN_MS);
        board.close();
        if (verbose) System.out.println("Market closed");

        long deadline = System.currentTimeMillis() + JOIN_TIMEOUT_MS;
        for (Trader t : traders) {
            t.join(Math.max(1, deadline - System.currentTimeMillis()));
        }
        int stuck = 0;
        for (Trader t : traders) {
            if (t.isAlive()) {
                stuck++;
                if (verbose) System.out.println(t.getName() + " did NOT notice the closing");
            }
        }
        return stuck;
    }

    // ------------------------------------------------------------------
    // Part 2
    // ------------------------------------------------------------------
    static void part2(boolean widen) throws Exception {
        System.out.printf("%n=== Part 2: price updates %s ===", widen ? " (widened window)" : "");
        double[] a = runPart2("A: protected as in Part 1", () -> new PriceBoardA(widen));
        double[] b = runPart2("B: correct update", () -> new PriceBoardB(widen));

        System.out.printf("%n--- Part 2 summary (average over %d runs) ---", REPEATS);
        System.out.printf("%-10s | %-18s | %-12s | %s%n", "Version", "Final price", "Lost updates", "Time, ms");
        System.out.printf("%-10s | %-18.0f | %-12.0f | %.0f%n", "A", a[0], a[1], a[2]);
        System.out.printf("%-10s | %-18.0f | %-12.0f | %.0f%n", "B", b[0], b[1], b[2]);
    }

    /** Returns {avg final price, avg lost updates, avg time ms}. */
    static double[] runPart2(String title, Supplier<PriceBoard> factory) throws InterruptedException {
        System.out.printf("%nVersion %s", title);
        long expected = (long) MARKET_MAKERS * UPDATES;
        double sumPrice = 0, sumLost = 0, sumTime = 0;
        for (int rep = 1; rep <= REPEATS; rep++) {
            PriceBoard board = factory.get();
            List<MarketMaker> makers = new ArrayList<>();
            for (int i = 1; i <= MARKET_MAKERS; i++) makers.add(new MarketMaker(i, board, UPDATES));

            long start = System.nanoTime();
            for (MarketMaker m : makers) m.start();
            for (MarketMaker m : makers) m.join();
            long millis = (System.nanoTime() - start) / 1_000_000;

            int actual = board.get();
            long lost = expected - actual;
            System.out.printf("Run %2d: expected=%d actual=%d lost=%d time=%d ms %s%n",
                    rep, expected, actual, lost, millis, lost == 0 ? "OK" : "INCORRECT");
            sumPrice += actual;
            sumLost += lost;
            sumTime += millis;
        }
        return new double[]{sumPrice / REPEATS, sumLost / REPEATS, sumTime / REPEATS};
    }

    // ------------------------------------------------------------------
    // Part 3 (extension)
    // ------------------------------------------------------------------
    static void part3() throws Exception {
        System.out.printf("%n=== Part 3: quotes (invariant ask == bid + %d) ===", QuoteBoard.SPREAD);
        double[] a = runPart3("A", QuoteBoardA::new);
        double[] b = runPart3("B", QuoteBoardB::new);
        double[] c = runPart3("C", QuoteBoardC::new);

        System.out.printf("%n--- Part 3 summary (average over %d runs) ---", REPEATS);
        System.out.printf("%-10s | %-14s | %-10s | %s%n", "Version", "Observations", "Broken", "Broken, %");
        printPart3Row("A", a);
        printPart3Row("B", b);
        printPart3Row("C", c);
    }

    static void printPart3Row(String name, double[] r) {
        double pct = r[0] == 0 ? 0 : 100.0 * r[1] / r[0];
        System.out.printf("%-10s | %-14.0f | %-10.1f | %.4f%n", name, r[0], r[1], pct);
    }

    /** Returns {avg observations, avg broken snapshots}. */
    static double[] runPart3(String title, Supplier<QuoteBoard> factory) throws InterruptedException {
        System.out.printf("%nVersion %s", title);
        double sumObs = 0, sumBroken = 0;
        for (int rep = 1; rep <= REPEATS; rep++) {
            QuoteBoard board = factory.get();
            List<QuoteReader> readers = new ArrayList<>();
            for (int i = 1; i <= READERS; i++) readers.add(new QuoteReader(i, board));
            QuoteWriter writer = new QuoteWriter(board, QUOTE_UPDATES);

            for (QuoteReader r : readers) r.start();
            writer.start();
            writer.join();
            for (QuoteReader r : readers) r.join();

            long obs = 0, broken = 0;
            for (QuoteReader r : readers) {
                obs += r.observations;
                broken += r.broken;
            }
            double pct = obs == 0 ? 0 : 100.0 * broken / obs;
            System.out.printf("Run %2d: observations=%d broken=%d (%.4f%%) %s%n",
                    rep, obs, broken, pct, broken == 0 ? "OK" : "INCONSISTENT");
            sumObs += obs;
            sumBroken += broken;
        }
        return new double[]{sumObs / REPEATS, sumBroken / REPEATS};
    }

    /** Sleeps and preserves the interrupt flag (given). */
    static void sleepMs(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
