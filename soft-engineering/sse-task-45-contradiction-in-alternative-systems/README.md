# SSE Task 45 — Contradiction in Alternative Systems

**Subject:** Soft Engineering · **Course:** 2026 HR S5 Soft Engineering

## Task

Choose an architecture trade-off from practice, define the main useful function, identify
alternatives A and B with one key strength and one key weakness each, and formulate the
contradiction with the given template.

---

## The system and the main function

The **self-service book-loan kiosk** from Tasks 1–44 (city public library). The trade-off is
about how the terminal talks to the loan service — the decision I would have to make in the
first sprint of the project.

> **Main function:** register a borrow or return and confirm it to the reader, with a record
> that the whole branch can trust.

## 1. The two alternatives

**Alternative A — thin online client.** The kiosk is a terminal with almost no local logic: it
reads the card and the copy, sends the transaction to the loan service, and shows whatever the
service returns. The catalogue, the limits and the loan state live only on the server.

**Alternative B — offline-first node.** The kiosk keeps a local cache of the catalogue and the
reader's loans, records transactions locally when the network is unavailable, and synchronises
them with the loan service when the connection returns.

| | Key strength | Key weakness |
|---|---|---|
| **A — thin online client** | one source of truth: every terminal sees the same loan state at the same moment, so a copy cannot be lent twice | the network or the loan service is a single point of failure — when it is down, the whole self-service channel stops |
| **B — offline-first node** | the branch keeps lending during an outage, and the screen responds instantly because it does not wait for the server | the local state can be stale: two terminals may lend the same copy, and the reader can leave with a loan that is not yet in the shared record |

## 2. Why this is a real trade-off here

Both weaknesses are concrete in this system, not theoretical. In A, the failure is visible on
the worst day: a network cut at 17:40 turns the kiosk into a black screen and pushes the whole
queue to the desk — the same single point of failure Task 40 found in the power supply. In B,
the failure is quieter but worse for trust: a reader returns a book at the outdoor drop point,
the terminal queues the return locally, and until the sync the loan still looks open — which is
exactly the "was my return registered?" pain from Tasks 17 and 18. A duplicate loan created by
two terminals syncing the same copy is the kind of error that takes a librarian an hour to
untangle and a reader a year to forget.

The choice is not about technology preference; it is about which failure the branch prefers to
explain. A fails loudly and once; B fails silently and later.

## 3. The contradiction

> **If the system is implemented as A (thin online client), it provides one immediately
> consistent loan record and a single place to support, but it creates a total stop of the
> self-service channel whenever the network or the loan service is unavailable.**
>
> **If the system is implemented as B (offline-first node), it eliminates that stop, but it
> loses immediate consistency — two terminals can lend the same copy, and a return can sit
> unconfirmed in a local queue while the reader believes it is closed.**

Compressed: *consistency without availability, or availability without consistency.*

## 4. How I would soften it

Not a third alternative, just a boundary on B: allow offline mode only for a short window
(fifteen minutes of cached catalogue), make every queued operation idempotent with a terminal
id and a local sequence number, and stop accepting new borrows once the queue exceeds a small
limit. Returns can be queued more generously than borrows, because a queued return only delays
confirmation, while a queued borrow can create a duplicate. That keeps A's guarantee for the
operation where it matters and B's uptime for the operation where it is cheap.

---

## Conclusion

A is simple and consistent but dies with the network; B survives the network but can lie for a
while. For this kiosk the contradiction is real, and the practical answer is a thin client with
a narrow, idempotent offline window — availability for returns, consistency for borrows.
