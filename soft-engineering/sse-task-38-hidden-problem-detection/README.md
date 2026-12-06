# SSE Task 38 — Hidden Problem Detection

**Subject:** Soft Engineering · **Course:** 2026 HR S5 Soft Engineering

## Task

For the product/system/process: define one undesirable effect that exists now but is not openly
discussed, find the weak point where component + resource + condition coincide, explain why the
problem stays hidden (people, complexity or time), and propose one action that reveals it
earlier. Output: *object — hidden problem — weak point — reason it is hidden — revealing action*.

---

## The object

The **self-service book-loan kiosk** from Tasks 1–18 and 37, at its busiest hour: the terminal
at the branch entrance between 17:30 and 18:30, when the queue is longest and the desk is
closing.

## 1. The hidden problem

**Abandoned sessions.** A reader starts a loan, reaches the confirmation step, meets a small
obstacle — the printer is out of paper, the card is not recognised, the loan limit is reached —
and walks away with the book in hand. The session times out, the screen returns to the welcome
state, and the system keeps no trace of what just happened. The copy is physically out of the
branch and still marked **available** in the catalogue; the loan was never registered, so it is
not overdue, not fined, and not counted as a failure.

Nobody calls this a bug. At the desk it looks like a missing book; at the inventory it looks
like a loss; to the reader it looks like a successful loan that will be "somewhere in the
system". Each explanation is locally reasonable, which is why the real pattern is never named.

## 2. Weak point — where component, resource and condition coincide

| Element | What is there |
|---|---|
| **Component** | the confirmation step (M6): printer + on-screen summary, and the session reset that follows it |
| **Resource** | a 60-second idle timer and the welcome screen — the terminal's only recovery path is to forget |
| **Condition** | peak-hour queue, closing time, and a reader in a hurry who will not queue again for a slip |

The three coincide exactly at the most fragile moment: the loan is already physically decided,
the record is not yet written, and the system's design response to any delay is to erase the
context. The reset exists to protect the *next* reader's privacy (Task 17, P7) — and that is
precisely what destroys the evidence of the previous reader's unfinished loan.

## 3. Why it stays hidden

| Reason | How it works here |
|---|---|
| **People** | the reader either believes the loan went through or is embarrassed to say they walked off mid-screen; the librarian sees one missing copy and classifies it as theft or a shelving error, not as a failed session |
| **Complexity** | the failure produces no error: the timeout is a normal, designed event, and the logs record a clean reset. There is no exception to count, only an absence |
| **Time** | the record and the shelf disagree only until the next inventory or the next reservation of that copy — weeks or months later, when the session data is long gone and nobody connects the two events |

This is the classic shape of a hidden problem: every individual signal is explainable, and the
explanation is cheaper than the investigation.

## 4. Revealing action

**Log the unfinished session instead of erasing it.** When the idle timer fires, write a
short, redacted record to the exception queue: the last step reached, the reason the session
stopped (paper out, card rejected, limit), the copy id if it was already scanned, and the
timestamp — no reader identity. Before resetting, show a ten-second "finish / cancel" prompt so
the reader has one chance to react.

That turns an absence into a counted event. A weekly ratio of **aborted sessions at the
confirmation step per 100 loans** becomes the leading indicator: it rises before the inventory
notices anything, and it separates "the printer is failing" from "the limits confuse people"
from "the queue is too long at closing time".

---

## Output

| Object | Hidden problem | Weak point | Why hidden | Revealing action |
|---|---|---|---|---|
| Self-service book-loan kiosk at peak hour | abandoned sessions: the reader leaves with the book after an unfinished confirmation, and the loan is never registered | M6 confirmation (printer + reset) × 60-second timeout / welcome screen × queue at closing time | people (reader assumes success, staff assume theft), complexity (timeout is a normal event, no error is raised), time (mismatch surfaces only at inventory) | log a redacted unfinished-session record on timeout + a 10-second finish/cancel prompt; track aborted sessions per 100 loans weekly |

---

## Conclusion

The kiosk's most damaging failure is not the one that shows an error — it is the one that
politely resets. Counting the sessions that never finish turns a quiet loss into a signal the
branch can act on, before the shelf and the catalogue have to tell the story for it.
