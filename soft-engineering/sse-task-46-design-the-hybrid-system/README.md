# SSE Task 46 — Design the Hybrid System

**Subject:** Soft Engineering · **Course:** 2026 HR S5 Soft Engineering

## Task

Take the contradiction from Task 45, select the base system, define the feature transferred from
the alternative, draw the hybrid boundary / integration point, name one key risk, and define
three success metrics.

---

## 1. The contradiction, in one line

From Task 45: a thin online client gives one consistent loan record but stops when the network
is down; an offline-first node survives the outage but can lend the same copy twice. *Consistency
without availability, or availability without consistency.*

## 2. Base system and transferred feature

**Base: Alternative A — the thin online client.** It stays the base because the loan record is
the branch's core asset; the server remains the only source of truth, and the terminal keeps no
authoritative state.

**Feature transferred from B — a bounded offline window.** The terminal gets two small local
pieces: a **cache** of the catalogue slice it needs (copies in this branch, the reader's open
loans and limits, valid for fifteen minutes) and an **outbox** of transactions that could not
reach the loan service. Nothing else moves into the terminal: no local rules engine, no local
catalogue editing, no peer-to-peer sync between terminals.

## 3. Hybrid boundary and integration point

The integration point is a single **edge transaction adapter** between the UI and the loan API.
The UI calls the same method online and offline; the adapter decides the route and writes to the
outbox when the call fails. A sync worker replays the outbox when the heartbeat returns.

```mermaid
flowchart LR
    UI["Kiosk UI<br/>(M1–M6)"] --> AD["Edge adapter<br/>(boundary)"]
    AD -->|"online"| API["Loan service<br/>source of truth"]
    AD -->|"offline: borrow/return"| OB["Local outbox<br/>+ 15-min cache"]
    OB -->|"replay, idempotent"| API
    API -->|"conflict"| IN["Desk conflict inbox"]
```

Rules at the boundary:

| Operation | Offline allowed? | Condition |
|---|---|---|
| return | yes, generously | copy is in the local collection; queue limit 50 |
| borrow | yes, narrowly | copy marked available in the cache, reader under limit, cache younger than 15 min, queue limit 10 |
| new reader registration, fines, reservations | no | stop and send to the desk — the kiosk must not invent a person |

## 4. Key risk

**Stale availability → a double loan.** Two terminals can both hold "available" for the same
copy in their caches and both queue a borrow while offline; after sync, one reader holds a book
the record assigned to someone else. The secondary risk is queue overflow: a long outage fills
the outbox with borrows that the branch cannot honour.

Mitigation: offline borrows are restricted to copies last seen in this branch, the cache TTL is
short, each queued operation carries a terminal id and a local sequence number (idempotent
replay), and any conflict goes to the desk inbox instead of being auto-resolved by the terminal.
The kiosk never deletes a queued transaction — it reports it.

## 5. Three success metrics

| # | Metric | Definition | Target |
|---|---|---|---|
| 1 | **Self-service availability** | share of opening hours in which a borrow or return can be completed, measured by synthetic probes plus real sessions | ≥ 99.5% per month |
| 2 | **Sync latency** | p95 time from an offline transaction to its confirmation in the loan service | ≤ 2 minutes after reconnect |
| 3 | **Conflict rate** | duplicate or contradictory loans created by offline borrows per 1,000 loans; unresolved items older than one day | 0 duplicates; < 0.1% pending over a day |

The first metric protects the reason for the hybrid; the second protects the reader's trust in
the confirmation; the third is the guardrail that tells us the offline window is too wide.

---

## Conclusion

The hybrid keeps A as the base and borrows only B's local outbox, behind one adapter and a
fifteen-minute cache. It buys uptime for returns and a narrow safety valve for borrows, pays for
it with a conflict path to the desk, and is judged by availability, sync latency and duplicate
rate — the three numbers that show whether the boundary is in the right place.
