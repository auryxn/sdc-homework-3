# SSE Task 40 — System Completeness and Flows

**Subject:** Soft Engineering · **Course:** 2026 HR S5 Soft Engineering

## Task

Select a system for analysis; define its main function; identify its mandatory parts (object,
working organ, resources / energy source, transmission / mechanism, control unit) and its main
flows (material, energy, information); detect parts or flows that are missing, weak,
overloaded, blocked, delayed or distorted. Output in table format.

---

## The system

The **self-service book-loan kiosk** from Tasks 1–18 (city public library): the terminal at the
branch entrance, the kiosk app, the loan service and the catalogue/loan database behind it.
The system boundary is the terminal plus everything the terminal needs to complete a loan.

## 1. Main function

> **Register the transfer of a library copy from the collection to a registered reader and
> back, without staff involvement, and keep the loan record true.**

The physical movement of the book is done by the reader; the system's job is the *registration*
and the *confirmation* of that movement. That distinction matters for the rest of the analysis.

## 2. Mandatory parts

| Part | What it is in this system | State |
|---|---|---|
| **Object / processed object** | the book copy (physical) and the **Loan record** (informational) | present |
| **Working organ** | the scan unit (RFID/barcode + card reader) together with the loan service that performs the state change | present |
| **Resources / energy source** | mains power, the reader's card credentials, the catalogue data | present, single source of power |
| **Transmission / mechanism** | the branch LAN and the API between kiosk app and loan service; the printer link for the slip | present |
| **Control unit** | the kiosk application (session flow, rules) with the library system's policy settings | present, but blind to the shelf |

```mermaid
flowchart LR
    R([Reader]) -->|"card, book"| W["Working organ<br/>scanner + loan service"]
    W -->|"Loan record"| C["Control unit<br/>kiosk app + LMS rules"]
    C -->|"due date, status"| R
    E["Mains power"] --> W
    E --> C
    D[(Catalogue +<br/>loan DB)] <-->|"availability, records"| W
    C -.->|"feedback from shelf?<br/>missing"| D
```

## 3. Main flows

| Flow | What moves | Where it goes |
|---|---|---|
| **Material** | book copies, the membership card, the printed slip | reader ↔ terminal ↔ branch; returned copies go on to the sorting room |
| **Energy** | mains electricity; the RFID reader field | power point → terminal → scanner |
| **Information** | card id, copy id, due date, loan state, error events, statistics | card/scanner → kiosk app → loan service → database, and back to the screen/slip |

The information flow is the one that carries the whole function: the material flow is done by
the reader, and the energy flow only has to be present.

## 4. Weak, missing and delayed elements

| Element | Problem | Evidence |
|---|---|---|
| **Control unit** | the control loop is **open**: it controls the loan record, not the physical copy. Nothing tells it that a returned book is still in the sorting room or that an "available" copy is not on the shelf | Task 17, P2 |
| **Information flow (catalogue → kiosk)** | **delayed / distorted**: availability is updated at loan level, shelf level is not observed | a reader finds an empty slot |
| **Information flow (kiosk → reader)** | **cut off at the branch door**: the return confirmation is not delivered after the reader leaves; reminders depend on a separate service | Task 17, P4 / Task 18 |
| **Information flow (kiosk → IT)** | **missing feedback**: the terminal does not report its own health, so the first sensor is a reader | Task 15, J8 |
| **Material flow (return)** | **delayed**: the copy leaves the kiosk and waits for sorting; the record closes before the book is back on the shelf | return → sorting queue |
| **Material flow (slip)** | **blocked** when the printer is out of paper — the loan succeeds, the confirmation does not | M6 depends on the printer |
| **Energy source** | **weak**: one power point, no UPS; a power cut takes the terminal and the network down together | single point of failure |
| **Working organ** | **overloaded** at peak hours: one terminal serves the whole queue, and every exception (bad scan, fine, limit) occupies it longer | Task 11 |

## 5. Output table

| System | Main function | Mandatory parts | Flows | Weak / missing elements |
|---|---|---|---|---|
| Self-service book-loan kiosk (terminal + loan service + catalogue DB) | register the loan and return of a copy without staff, and keep the record true | object: copy + Loan record; working organ: scanner + loan service; energy: mains, card, catalogue data; transmission: LAN/API + printer; control: kiosk app + LMS rules | material: copies, card, slip; energy: power, RFID field; information: ids, due date, loan state, errors | open control loop (no shelf feedback); delayed catalogue→kiosk availability; confirmation cut off after the visit; no health feedback to IT; sorting delay; printer as blocker; single power point; one terminal at peak |

## 6. Answer to the diagnostic question

The essential element that is **missing** is the *feedback* part of the control loop: the
information flow from the physical copy back to the control unit. Everything the system knows
comes from scans at the terminal, so it is complete as a *record-keeping* system and incomplete
as a *book-tracking* system. The **delayed** flow is the catalogue availability update; the
**blocked** one is the confirmation when the printer fails; the **overloaded** part is the
single working organ at peak hours.

---

## Conclusion

The kiosk has all five mandatory parts, but its control unit is blind where the physical
collection is concerned: the loan record is closed correctly while the book is still in the
sorting room. The cheapest completeness fix is not a new terminal but a feedback flow — a scan
at the sorting room and a health heartbeat — so the control unit finally sees what the reader
sees.
