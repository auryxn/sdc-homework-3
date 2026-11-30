# Visibility and Atomicity: Stock Price Board

*Methodical instructions for students*

## 1. Purpose of the work

The purpose of this work is to study what can go wrong when several threads read and write the same data, using a simulation of an electronic stock price board.

After completing the work you will be able to:

- explain the difference between **visibility** and **atomicity** of shared data;
- reproduce a visibility problem and a lost-update problem in a real program;
- choose the tool that is sufficient for each situation and explain why a lighter tool is not enough for another one;
- recognize a compound-state problem, where every single field is handled correctly but the pair of fields is not;
- evaluate a concurrent program by repeated experiments and an independent check of the results.

## 2. Theoretical background

Read the lecture notes on threads, the Java memory model and synchronization before starting. Make sure you can explain the following terms:

- **shared mutable state**: data that several threads read and modify;
- **visibility**: when a write by one thread becomes visible to reads by other threads;
- **atomicity**: an operation is seen by other threads either as not started or as completed;
- **lost update**: two threads read the same old value, and one result overwrites the other;
- **invariant**: a relation between fields that must hold whenever a thread looks at them (for example, `ask == bid + 2`);
- **compound state**: several fields that must be changed and read together;
- **busy waiting**: a loop that repeatedly tests a condition;
- **safety vs. liveness**: "nothing bad happens" vs. "something good eventually happens" (a stuck thread is a liveness failure, a wrong value is a safety failure).

Use only the thread-management and synchronization tools introduced in the course so far. If you are not sure that a tool is allowed, ask the instructor.

## 3. Problem statement

A stock exchange shows prices on an electronic board. One part of the system (the market) updates the data, and many other parts (traders, price feeds, analysts) read it at the same time. Each of them is a separate thread.

You will build three small experiments, each of which shows a different problem:

| Part | Situation | Problem to observe |
| --- | --- | --- |
| 1 | Traders watch the board until the market closes | Traders may never notice that the market has closed |
| 2 | Several market makers update one price | Updates are lost, the final price is wrong |
| 3 (extension) | A writer publishes a quote of two fields (bid, ask); readers check it | Readers see a quote that was never published |

In every part you first run the **broken** version and observe the failure, and then fix it and verify the fix with repeated runs.

## 4. Project structure

The project is the package `org.threads.stockboard`. Files marked **given** must not be changed (except for experiments with the constants, see section 6). Files marked **to implement** contain `TODO` comments.

| File | Status | Purpose |
| --- | --- | --- |
| `StockBoard` | given | Entry point. Holds the constants (`TRADERS`, `MARKET_MAKERS`, `UPDATES`, `READERS`, `QUOTE_UPDATES`, `REPEATS`), runs every experiment `REPEATS = 10` times, prints per-run lines and summary tables. |
| `FlagBoard` | **to implement** | Part 1. Holds two flags, `flagA` and `flagB`, which tell the traders whether the market is open. Flag A is declared for you; flag B is yours to fix. |
| `Trader` | **to implement** | Part 1. A thread that watches a flag until the market closes. It works in one of three modes (`A`, `B`, `A_WITH_SLEEP`). You write the three loops. |
| `PriceBoard` | given | Part 2. Abstract shared price with `update(delta)` and `get()`. |
| `PriceBoardA` | **to implement** | Part 2, version A. |
| `PriceBoardB` | **to implement** | Part 2, version B. |
| `MarketMaker` | given | Part 2. A thread that calls `update(1)` many times. |
| `QuoteBoard` | given | Part 3. Abstract quote with `publish(p)` and `snapshotConsistent()`; defines the invariant `ask == bid + SPREAD`. |
| `QuoteBoardA`, `QuoteBoardB`, `QuoteBoardC` | **to implement** | Part 3, versions A, B and C. |
| `QuoteWriter` | given | Part 3. Publishes quotes 1, 2, 3, … and then signals that it has finished. |
| `QuoteReader` | given | Part 3. Repeatedly takes snapshots until the writer has finished and counts broken ones. |

### How the experiments work

**Part 1.** The driver starts 4 traders, sleeps 500 ms, closes the market, and waits for each trader for at most 2 seconds. A trader that is still running after that has *not noticed* the closing and is reported as stuck. The traders are daemon threads, so stuck traders do not prevent the program from ending, but they keep consuming CPU time until the program exits.

**Part 2.** The driver starts 4 market makers, each calling `update(1)` 1,000,000 times. If no update is lost, the final price must be exactly 4,000,000. The driver prints how many updates were lost and how long it took.

**Part 3.** The driver starts one writer, which publishes quotes `(bid, ask) = (p, p + 2)` for `p = 1 … 1,000,000`, and 3 readers. Each reader takes snapshots in a loop: it reads `bid`, then `ask`, and checks `ask - bid == 2`. The driver reports the number of snapshots and the number of broken ones.

## 5. Order of work

### Step 0. Run the project

Compile and run the project (see section 7). Before you implement anything, the program runs, but the results are meaningless: the traders finish immediately, nothing is updated, and no snapshot is ever broken. This is normal.

Write down the number of processors printed at the start of the program. You will have to report it.

### Part 1. The market closes

**Step 1. The watching loops (`Trader`).** Implement the three `case` blocks of `run()`:

- mode `A`: while the market is open (flag A), count a tick (`t++`);
- mode `B`: the same loop for flag B;
- mode `A_WITH_SLEEP`: the loop of mode A, but with `StockBoard.sleepMs(1)` in every iteration.

The loops for `A` and `B` must be **tight**: the body contains only `t++`. Do not call `println`, `sleep` or any other method inside them.

**Step 2. Observe version A.** Run `part1`. Flag B is still declared in the same way as flag A, so both versions have the same problem. Look at the repetitions: how many traders get stuck? Are all repetitions the same? Which one differs, and why might it differ?

**Step 3. Fix version B (`FlagBoard`).** Change the declaration of `flagB` so that traders in mode B always notice the closing. Run again and check that no trader is ever stuck. Do not change anything else.

**Step 4. The experiment with a wait.** Look at the output of the third block (version A with a 1 ms wait in the loop). Explain why it behaves differently from version A, and why this is **not** an acceptable way to fix the problem.

### Part 2. Lost updates

**Step 5. Version A (`PriceBoardA`).** Declare the price field and write `update()` in four explicit steps: read the current price into a local variable; `if (widenWindow) Thread.yield();`; compute `current + delta`; write the result back. Protect the field only in the way you fixed flag B in Part 1. Implement `get()`.

**Step 6. Observe version A.** Run `part2`. Compare the expected price (4,000,000) with the actual one. Run the experiment several times. If you see no lost updates, run `part2 widen` and say in the report what you changed and why it helps.

**Step 7. Version B (`PriceBoardB`).** Write the same four steps, but make the update correct for any number of threads. Keep the `Thread.yield()`: your solution must survive it. Implement `get()` so that every thread sees the latest price. Check that all 10 runs are correct, both normally and with `widen`.

**Step 8. Compare.** The program prints the summary table. Copy it to the report and explain: why is the result of version A never greater than 4,000,000? Is the time of version B what you expected?

### Part 3 (extension). Compound state

**Step 9. Versions A, B and C (`QuoteBoardA`, `QuoteBoardB`, `QuoteBoardC`).** In every class declare `bid` (initial value 0) and `ask` (initial value `SPREAD`), then implement:

- `publish(p)`: `bid = p;` and then `ask = p + SPREAD;` as two separate assignments;
- `snapshotConsistent()`: read `bid` into a local variable, then read `ask` into another one, and return `ask - bid == SPREAD`.

The versions differ in what is protected:

- **A:** every field is protected individually, the same way as in Part 1 version B; nothing else is protected;
- **B:** the writer (`publish`) is protected, the readers are not;
- **C:** both the writer and the readers are protected.

**Step 10. Observe and explain.** Run `part3`. Look at the number of broken snapshots and at the number of snapshots taken. Explain for each version why it does or does not keep the invariant. In version C, compare the number of snapshots with versions A and B and explain the difference.

## 6. Rules and restrictions

1. Change only the files and places marked `TODO`. The driver and all *given* classes must stay as they are. For experiments you may temporarily change the constants in `StockBoard`, but the submitted results must be obtained with the original values.
2. Do not add output (`println`), `sleep`, `yield` or any other call to the tight loops of Part 1, except where the task says so.
3. Do not "fix" a problem by hiding it: delays and retries that merely make the failure rarer are not fixes. Your solution must be correct for any thread interleaving, not only for the ones you observed.
4. In every part, the broken version must really be broken in your program and the fixed version must really be fixed. Run each experiment at least 10 times (the driver does it for you).
5. Do not change the thread counts or the number of updates to make a problem disappear.
6. Parts 2 and 3 show the problems reliably only on a machine with at least 2 CPU cores. Report the number of cores that you used.

## 7. Environment

- JDK 25 or later. Any IDE or the command line.
- Build and run from the project folder:

```
javac -d out $(find src -name '*.java')
java -cp out org.threads.stockboard.StockBoard
```

- Arguments (any combination): `part1`, `part2`, `part3` run only the listed parts (without arguments the program runs all of them, Part 1 last); `widen` makes the update in Part 2 yield between the read and the write.
- Run Part 1 in a **separate** program run: stuck traders keep spinning until the program ends and slow down later experiments.
- Absolute numbers depend on your machine. The *relations* between the versions are what matters.

## 8. Expected output (illustrative)

```
Processors: 8

=== Part 2: price updates ===
...
--- Part 2 summary (average over 10 runs) ---
Version    | Final price        | Lost updates | Time, ms
A          | 1523874            | 2476126      | 290
B          | 4000000            | 0            | 180

=== Part 3: quotes (invariant ask == bid + 2) ===
...
Version    | Observations   | Broken     | Broken, %
A          | 8421773        | 4210.0     | 0.0500
B          | 9210334        | 1190.0     | 0.0129
C          | 2210555        | 0.0        | 0.0000

=== Part 1, version A: plain flag ===
Trader-1 did NOT notice the closing
...
Total stuck traders: 40 of 40
```

*The numbers are illustrative; yours will differ.* Use the following as a self-check:

- Part 1: version A leaves traders stuck, version B never does, and the version with a wait does not get stuck either;
- Part 2: version A loses updates, version B always gives exactly 4,000,000;
- Part 3: version A has broken snapshots; version C has none; version B is better than A, but you should be able to explain why it is not reliable.

## 9. Report

The report must contain:

1. the purpose of the work;
2. the problem statement;
3. the number of processors of the machine and the JDK version;
4. the source code of the classes you implemented, with comments on the important places;
5. console output of every experiment, including the summary tables;
6. for every part: a description of what you observed in the broken version and an explanation of the cause;
7. for every fix: an explanation of why it works, and why a weaker fix would not be enough;
8. answers to the control questions;
9. conclusions.

## 10. Grading

| Item | Points |
| --- | --- |
| Part 1: loops implemented, the problem reproduced and explained | 1 |
| Part 1: version B correct in all repetitions | 1 |
| Part 1: the experiment with a wait explained | 1 |
| Part 2: version A implemented, lost updates reproduced and explained | 2 |
| Part 2: version B correct in all runs, with the table and explanation | 2 |
| **Total for Parts 1 and 2** | **7** |
| Part 3: versions A, B and C implemented, results explained | 3 |
| **Total** | **10** |

Points are reduced if the program is correct only by chance, if given files were modified, or if the report contains no explanation of the observed results.

## 11. Control questions

1. Why can a thread keep reading an old value of a field forever? Which two causes do you know (hardware caches and compiler/JIT optimizations)?
2. What does the tool you used in Part 1 guarantee, and what does it **not** guarantee?
3. Why does a wait or a `println` inside the loop make Part 1 seem to work? Does it mean that the program is correct?
4. Why can the first repetition in Part 1 behave differently from the following ones?
5. Which steps does an increment consist of? Show a sequence of two threads that loses one update.
6. Why is the final price never greater than the expected one?
7. Does the fix from Part 1 solve Part 2? Why not?
8. Besides mutual exclusion, what else does the tool in Part 2 version B guarantee for the next thread that uses it (visibility)?
9. Compare the times of the two versions in Part 2. Are the results what you expected? Why can the "heavier" tool sometimes be the faster one?
10. *(Extension)* How can a reader see a new `bid` together with an old `ask`, if every field is individually handled correctly?
11. *(Extension)* Why must the **readers** take part in the protection as well (version B vs. C)? Why must they use the *same* protecting object as the writer?
12. Give two examples where a single protected field is enough, and state the conditions (for example, one writer, an independent value).
13. Testing can only show that a bug exists. How could you convince yourself that your fixed versions are correct?

## 12. Hints on debugging

- If all numbers in Part 2 are zero, check that `update()` really writes the new price, and that `get()` returns the price field.
- If Part 2 version A shows no lost updates, run with `widen`, and make sure that the machine has more than one core.
- If a trader in Part 1 version B is stuck, look at the declaration of `flagB` again, and compare it with the tight loop in your code.
- If the whole program does not end after Part 1, a stuck trader is spinning; this is expected for version A. Close the program with Ctrl+C.
- In Part 3, the number of broken snapshots varies a lot from run to run, so compare percentages and averages, not single runs.
