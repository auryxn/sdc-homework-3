# SSE Task 44 — Evolution Forecast Canvas

**Subject:** Soft Engineering · **Course:** 2026 HR S5 Soft Engineering

## Task

For the final analysis: state the main function, name the current limitation, pick the most
relevant evolution law or line, place the system on it, forecast the next state, define the
contradiction it creates, and propose one solution direction.

---

## The system and its main function

The **self-service book-loan system** from Tasks 1–43 (city public library): terminals, desk,
web catalogue, mobile app and drop point over one catalogue and loan service.

> **Main function:** lend a copy to a registered reader and take it back, with a true record
> and without staff involvement.

## 1. Current limitation — development bottleneck

The system does not lack channels, features or data. It lacks **truth about the physical
copy**: the record says a returned book is available while the book is still in the sorting
room, and the catalogue offers a copy that is not on the shelf (Tasks 40 and 42). That is a
development bottleneck rather than a usability defect, because every next step — more
branches, more channels, inter-branch transit — multiplies the number of copies in a state
nobody observes.

| Candidate limitation | Evidence | Verdict |
|---|---|---|
| performance | peak-hour queue at one terminal | real, but solved by adding terminals (Task 10) |
| cost | one terminal per branch | acceptable and falling |
| complexity | five channels on one backend | managed, not limiting |
| poor usability | error screens, small queue friction | fixed by copy, not by architecture |
| **development bottleneck** | every new channel assumes "available = on shelf", and that assumption is false | **the one that blocks the next step** |

## 2. The most relevant evolution line — irregular development of parts

The information part of the system evolved fast: paper cards → digital records → shared
catalogue → poly-channel access. The material part did not evolve at all: a human still walks
the shelf, and a returned copy is invisible until someone re-shelves it. The gap between the
two parts is the system's real position.

I considered the other lines and rejected them for this analysis: dynamicity and the
micro-level were already the subject of Task 41, controllability of Task 42, and the
mono–bi–poly / super-system / deployment lines of Tasks 10 and 43. **Irregular development of
parts** is the law that explains *why* those transitions keep hitting the same wall.

## 3. Position on the line

| Part | Level today | Consequence |
|---|---|---|
| information (records, channels, reporting) | poly, digital, near platform level | fast, cheap, shared |
| material (copies, shelf, sorting) | manual, batch, unobserved | slow, local, blind |
| control (kiosk app, LMS rules) | jointed (Task 41) | follows the record, not the shelf |

The system is therefore **unbalanced at a high level**: it is not a primitive system that
needs to grow, but an advanced system dragged by one backward part.

## 4. Forecast — the material part catches up

The next state is an **even system at the level of the information part**: every copy has a
state that changes on evidence — on loan, in sorting, on shelf, missing — and all channels read
that one state. Practically: a scan at the return point and at sorting, a periodic shelf audit,
and a copy-state service that the kiosk, web and app all query.

```mermaid
flowchart LR
    I["Information part<br/>poly, digital"] --> S["Copy-state service<br/>(the seam)"]
    M["Material part<br/>manual shelf"] --> S
    S --> E["Even system<br/>record = shelf"]
```

The useful effect: "available" becomes true, returns become provable, and the poly-system can
grow into a super-system or a deployment without multiplying errors.

## 5. The contradiction

> **If we make every copy continuously observable, then the record and the shelf finally agree,
> but the cost and the effort scale with the size of the collection rather than with the number
> of loans — and staff spend time scanning books nobody is borrowing.**

The deeper form: *the more accurate the model, the more of the physical world it has to
instrument.* Full tracking means a tag on every copy, a reader at every shelf and a process for
every move; partial tracking keeps the gap. And the information side does not wait — each new
channel adds assumptions that the material side must then satisfy.

## 6. Solution direction

**Instrument the seams, not the shelves.** Track the copy only where its state actually
changes — return, sorting check-in, shelving, and a monthly audit sweep — and expose that as
one copy-state service. Continuous shelf tracking is bought only for the high-value or
high-theft part of the collection.

This resolves the contradiction in time and place: the expensive measurement happens at a few
points instead of everywhere, and the scans that staff already perform (return, sorting) become
the data the whole system uses. The system becomes even where it matters, without paying for
observability it does not need.

---

## Conclusion

The kiosk system's limitation is not its software but the unevenness of its parts: a digital
record on a manual shelf. The forecast is that the material part catches up at the points where
state changes, which turns the record into a true model of the collection — the condition for
every further evolution step in Tasks 41–43.
