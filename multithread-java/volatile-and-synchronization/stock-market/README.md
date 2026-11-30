# Stock Price Board: student skeleton

Package `org.threads.stockboard`, JDK 17 or later.

## Build and run

    javac -d out $(find src -name '*.java')
    java -cp out org.threads.stockboard.StockBoard                 # all parts
    java -cp out org.threads.stockboard.StockBoard part2 part3     # selected parts
    java -cp out org.threads.stockboard.StockBoard part2 widen     # if you see no problem in Part 2

The project compiles as it is, but the results are meaningless until you fill in the TODOs.

## Files

| File | Status |
|---|---|
| `StockBoard` | given: runs the experiments, repeats them, prints the tables |
| `FlagBoard` | **TODO**: declaration of flag B (Part 1) |
| `Trader` | **TODO**: three watching loops (Part 1) |
| `PriceBoard`, `MarketMaker` | given (Part 2) |
| `PriceBoardA`, `PriceBoardB` | **TODO** (Part 2) |
| `QuoteBoard`, `QuoteWriter`, `QuoteReader` | given (Part 3) |
| `QuoteBoardA`, `QuoteBoardB`, `QuoteBoardC` | **TODO** (Part 3, extension) |

## Rules

- Change only the files and places marked TODO.
- Run every experiment at least 10 times; the driver does that for you.
- Part 1: stuck traders keep spinning until the program ends; run `part1` in a separate run.
- Parts 2 and 3 need at least 2 CPU cores to show problems reliably; report your core count.
