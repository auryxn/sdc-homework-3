# SSE Task 42 — Controllability Assessment

**Subject:** Soft Engineering · **Course:** 2026 HR S5 Soft Engineering

## Task

For a chosen system or process: describe how the operator gets information today (observation,
indicators, reports, dashboards, logs, alerts), list the information channels that exist, say
which information model exists and which is missing, and propose the next step that would make
the system more controllable.

---

## The system and the operator

The **self-service loan process** at one branch from Tasks 1–41: the kiosk terminal, the loan
service and the catalogue. The operators are the **librarian** (owns the collection and the
records) and **IT** (owns the terminal). The reader is a sensor as well, but an involuntary one.

## 1. How the operator gets information now

| Information need | Channel today | Quality |
|---|---|---|
| what was borrowed and returned | loan records in the library system | exact, but only what the kiosk scanned |
| what is happening right now | direct observation of the terminal from the desk | only when someone looks |
| did today go wrong | reader complaints at the desk | late, filtered, and only the loud ones |
| is the terminal alive | "the screen is black" call to IT | after the first reader is already waiting |
| monthly numbers | manual export, rebuilt in Excel | once a month, after the fact |
| is the copy on the shelf | shelf walk | periodic, manual, incomplete |

So the operator has a good **record** view and almost no **state** view. The record says the
loan is closed; nothing says the book is back on the shelf.

## 2. Existing information channels

- **Sensors:** card reader, RFID/barcode scanner, printer paper sensor, door/locker contacts.
- **User feedback:** complaints and questions at the desk; the reader is the first to notice a
  failed return or a missing copy.
- **System logs:** local terminal log, loan-service log — written, rarely read.
- **Telemetry:** none from the terminal; no heartbeat, no uptime data.
- **Analytics:** monthly loan counts from the export, no exception or failure data.
- **Manual reports:** the closing checklist and the damaged-copy paper notes (Task 18, P8).
- **External data:** the catalogue and the municipality's reporting format.

The channels exist, but they are not connected: the log does not reach IT, the complaint does
not reach the log, and the export does not contain the exceptions.

## 3. Information model

| Model level | Exists? | In this system |
|---|---|---|
| **descriptive** | yes | the Loan record: copy, reader, dates, state — a good description of what was registered |
| **rule-based** | yes, partly | limits, due dates, fines, "reader blocked" rules in the library system |
| **predictive** | no | nothing forecasts demand, queue length or terminal failure |
| **operational** | no | there is no model of the physical collection (what is on the shelf, in sorting, missing) |
| **digital twin** | no | the record is not a twin of the shelf: it describes transactions, not copies |

The gap is one level down from the model: the system has a **record model** but no
**observation model**. A digital twin would be overkill for one branch; a simple copy-state
model (on shelf / on loan / in sorting / missing) would already be enough.

## 4. Next step

**Add the missing measurement and close the feedback loop** — in this order:

1. **Sorting-room scan:** every returned copy is scanned when it goes back on the shelf, so the
   copy state changes from "returned" to "available" on evidence, not on assumption.
2. **Terminal heartbeat:** the kiosk reports every minute with its last error class and printer
   state; a missed heartbeat raises an alert to IT before opening.
3. **One exception queue:** failed scans, unpaid fines, damaged copies and offline periods in
   one list the librarian closes at the end of the day.

A model or a dashboard makes sense only after 1 and 2: without the measurement, any model is a
model of the record, which the branch already has. Prediction (queue length, demand) is the
step after that, and it is a nice-to-have, not a controllability fix.

```mermaid
flowchart LR
    M["Measure<br/>sorting scan, heartbeat"] --> D["Describe<br/>copy state, health"]
    D --> A["Alert<br/>exceptions to staff"]
    A --> Act["Act<br/>fix, re-shelve, dispatch"]
    Act --> M
```

## 5. Answer to the diagnostic question

The important state that is **not visible** is the physical state of the collection: whether a
copy is on the shelf, in sorting, or missing, and whether the terminal is healthy. Both are
invisible because the only sensor is the terminal at the moment of a transaction. To control
them, the branch needs one more measurement (the sorting scan) and one more channel (the
heartbeat), plus a descriptive copy-state model — not a predictive one. With that, the rule
"available means on the shelf" becomes true, and the operator finally sees the same thing the
reader sees.

---

## Conclusion

The branch is well informed about transactions and poorly informed about state. The next step
in controllability is not a dashboard but two cheap sensors and a loop: measure the copy, report
the terminal, alert the human, and let the human's action feed the measurement again.
