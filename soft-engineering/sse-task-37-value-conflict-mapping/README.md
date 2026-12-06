# SSE Task 37 — Value-Conflict Mapping

**Subject:** Soft Engineering · **Course:** 2026 HR S5 Soft Engineering

## Task

For each design element in the traceability matrix, define the property and the value that
implement a stakeholder requirement; invert the value; find the stakeholder requirement that the
opposite value would serve; output the table
*Stakeholder requirement | Design component | Property | Value | Opposite value | Stakeholder requirement*.

---

## The system

The **self-service book-loan kiosk** from Tasks 1–18. There is no separate traceability file in
the repository, so I use the design elements already traced through Tasks 6–18: the reader
identification step, the session, the error screen, the confirmation, the record retention, the
catalogue view and the offline behaviour of the terminal. Each element below is one that a
stakeholder requirement from Task 12 actually lands on.

## 1. Traceability base

| # | Design element | Requirement it implements | Stakeholder |
|---|---|---|---|
| E1 | reader identification step | loan completed in under a minute | reader |
| E2 | session idle timeout | reader with limited mobility can finish | reader |
| E3 | error screen content | fault can be diagnosed remotely | IT |
| E4 | confirmation medium | due date is provable after leaving | reader |
| E5 | loan history retention | multi-year usage statistics | management |
| E6 | catalogue scope at the terminal | any copy in the city is visible | reader |
| E7 | offline transaction queue | returns accepted during an outage | reader |

## 2. Value-conflict table

| Stakeholder requirement | Design component | Property | Value | Opposite value | Stakeholder requirement |
|---|---|---|---|---|---|
| R1 — Reader: complete a loan in under a minute | E1 reader identification | strength of the identity check | card only, no PIN | card + PIN | R2 — Library security: a found card must not lend books |
| R3 — Reader with a stroller: park it and still finish the session | E2 session timeout | idle time before reset | 120 seconds | 10 seconds | R4 — Next reader: must not see the previous reader's account, and the queue must move |
| R5 — IT: diagnose a fault without visiting the branch | E3 error screen | amount of technical detail | error code + failing component | plain next action only | R6 — Reader: must be told what to do, not what broke |
| R7 — Reader: proof of the due date after leaving the branch | E4 confirmation | confirmation medium | printed slip | no paper, screen/account only | R8 — Branch management: paper cost and printer jams must go down |
| R9 — Management: multi-year usage statistics for the municipality | E5 loan history | retention of personal loan data | keep 5 years | purge 30 days after return | R10 — Data protection: reading history must not be kept longer than necessary |
| R11 — Reader: see and reserve any copy in the city | E6 catalogue scope | scope of availability shown | city-wide, live | branch-local only | R12 — IT: the terminal must keep working when the city network is down |
| R13 — Reader: return a book during a network outage | E7 offline queue | offline transaction scope | all operations queued | online only | R14 — Librarian: no copy may be lent twice |

## 3. What the map shows

Every row is the same pattern: one property, two stakeholders pulling it in opposite
directions. None of the conflicts is a mistake in the design — each is a value judgement about
whose requirement wins at the default setting. What matters is that the dial is *chosen*, not
inherited from whichever team wrote the screen.

Three of the seven conflicts can be dissolved rather than decided:

- **Retention (E5):** the two requirements do not actually need the same data — management
  needs aggregates, the regulator wants personal history deleted. Keeping counts and purging
  names satisfies both, so the property should be split instead of set.
- **Confirmation (E4):** print on request, not by default; the reader who needs the slip gets
  it, the branch stops paying for the ones who throw it away.
- **Error detail (E3):** show the next action and hide the code behind a "details" tap — the
  reader sees the path, IT sees the cause.

The other four are real trade-offs and must be set by policy: identity strength, timeout length,
catalogue scope, offline scope. For these, Task 46 already showed the shape of the answer — take
the safe value as the default and make the opposite reachable through an explicit, bounded mode.

---

## Conclusion

The map turns "usability vs security" or "privacy vs reporting" into concrete properties with two
named owners. Seven elements, seven opposing pairs: three can be split so that both requirements
survive, and four have to be decided — which is exactly the list a design review should start
from.
