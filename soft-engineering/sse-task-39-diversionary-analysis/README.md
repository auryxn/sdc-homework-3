# SSE Task 39 — Diversionary Analysis

**Subject:** Soft Engineering · **Course:** 2026 HR S5 Soft Engineering

## Task

Select a system, define one undesirable effect to prevent, ask the inverted question ("how could
this effect be caused?"), list 2–3 harmful scenarios, build the harm triangle for one of them
(component — resource — condition), and propose one action that breaks the triangle.

---

## The system and the undesirable effect

The **self-service book-loan kiosk** from Tasks 1–18 and 37–38 (city public library).

> **Undesirable effect:** a copy leaves the branch without a loan record — the library loses the
> book, and the next reader who reserved it is told it is available.

## 1. The inverted question

Not "how do we stop theft?" but **"how could a copy get out unregistered?"** — the answer is a
list of paths, and each path tells us which part of the system is doing the work for the thief.

## 2. Harmful scenarios

**S1 — the shielded book.** A reader puts the book in a foil-lined bag and walks past the exit
gate. RFID reads through paper and plastic but not through a conductive layer, so the gate sees
nothing and no alarm sounds.

**S2 — the cancelled scan.** A reader scans the book at the kiosk and then presses *cancel*
before the loan is registered. The session closes, the copy stays "available", and the reader
walks out with a book the terminal has already seen. If the exit gate suppresses alarms for tags
read in the last few minutes (a common anti-false-alarm setting), the gate stays silent too.

**S3 — the borrowed card.** A reader uses a card found in the street or lent by a friend,
borrows at the kiosk and leaves. The book is registered — but to a person who never had it, so
the loss surfaces later as an unpaid fine on an innocent account.

## 3. Harm triangle — scenario S2

| Corner | What is involved |
|---|---|
| **Component** | the kiosk's **cancel path** after a copy has been identified: it releases the copy back to "available" with no record of the scan, and the exit gate's **alarm suppression window** for recently read tags |
| **Resource** | nothing but the reader's finger and the book already in the bag — the cancel control is one tap away, and the kiosk prints nothing on cancel, so there is no paper trail to carry or destroy |
| **Condition** | the kiosk stands next to the exit, the gate is unattended at peak hour, and the cancel button is available before the eligibility check finishes — the exact window when the queue pushes people to "just cancel and go" |

The triangle is tight: remove the finger from the cancel button and the scenario still works
with a timed-out session; remove the suppression window and the gate catches the book. That is
why S2 is more dangerous than S1 — it needs no tool, only a missed tap and an ordinary queue.

## 4. Protection that breaks the triangle

**A copy that was identified but not lent must never be silent.** Requirement: after a copy is
scanned (M2), cancelling or timing out must not return it to a clean "available" state. The
kiosk writes a *scan-without-loan* event (copy id, time, terminal, reason) and keeps the copy
flagged for the next 24 hours; the exit gate's suppression window applies only to tags with a
**completed** loan, never to a scanned-and-cancelled one; and the event lands in the same weekly
exception queue as the abandoned sessions from Task 38.

This breaks the component corner twice — the cancel path leaves a trace, and the gate stops
trusting the scan — while leaving the resource and condition untouched, which is what makes it
cheap: no new hardware, one rule and one log.

---

## Output

| Undesirable effect | Harmful scenario | Harm triangle | Protection idea |
|---|---|---|---|
| A copy leaves the branch without a loan record | Reader scans the book, taps *cancel* before the loan registers, and walks out; the gate suppresses the alarm because the tag was recently read | **Component:** cancel path after M2 + gate suppression window · **Resource:** one tap, no paper trail · **Condition:** kiosk by the exit, unattended gate, peak-hour queue | No silent release: scan-without-loan event, 24-hour flag on the copy, suppression only for completed loans, event goes to the weekly exception queue |

---

## Conclusion

The inversion shows that the kiosk's most convenient control — cancel — is also its best exit
route, because it produces no evidence and teaches the gate to ignore the tag. Requiring a trace
for every identified copy costs one rule and closes the path that needs no tool at all.
