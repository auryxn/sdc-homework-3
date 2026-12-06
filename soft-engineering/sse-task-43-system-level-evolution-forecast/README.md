# SSE Task 43 — System-Level Evolution Forecast

**Subject:** Soft Engineering · **Course:** 2026 HR S5 Soft Engineering

## Task

Define the current evolution mode of the system (mono / bi / poly / transition to super-system /
deployment / collapse), name the subsystem that lags and limits further development, and
forecast two possible next transformations with their useful effect and their contradiction or
risk.

---

## The system

The **self-service book-loan system** from Tasks 1–42, now read at the level of the whole
branch network: kiosk terminals, the librarian desk, the web catalogue, the mobile app and the
outside drop point, all working against one catalogue and loan service.

## 1. Current evolution mode — poly-system, at the edge of a super-system

Task 10 already walked the mono → bi → poly path. Today the system is **poly**: several
heterogeneous channels (terminal, desk, browser, phone, drop point) serve the same loan
function over one backend. It is *not yet* a super-system, because the shared part stops at the
branch: the card, the catalogue rules and the reporting are still local, and the neighbouring
systems it talks to (payment provider, municipality, e-government identity) are integrations,
not members of one system.

## 2. The lagging subsystem

**The copy-state and feedback subsystem** — the part that knows where a physical copy actually
is (Task 40's open control loop, Task 42's missing measurement). Everything else has grown: the
channels multiplied, the record is digital, the reporting is automated. The physical side did
not: a returned book leaves the terminal and is invisible until someone shelves it, and the
catalogue still says "available" on the strength of a transaction, not a shelf check.

That is what limits the next step. Every new channel and every new site multiplies the number
of copies in transit, and each one is another chance for the record and the shelf to disagree.
A super-system with inter-branch transit cannot be built on a subsystem that only knows what
was scanned at a desk.

## 3. Forecast A — transition to a super-system

The branch system joins a **city library platform**: one reader identity (with e-government
login), one catalogue, holds and reservations across branches, returns accepted anywhere,
fines paid through the existing payment provider, one reporting feed to the municipality.

**Useful effect:** the reader stops belonging to a branch and starts belonging to the library
service. A copy can be reserved in one place and collected in another; the branch becomes a
pickup and service point instead of a silo; the city gets one set of numbers instead of
fourteen spreadsheets.

**Contradiction / risk:** *the more the system is shared, the less any single branch can
control it.* A city-wide outage now stops every branch at once — the fault tolerance the
bi-system bought in Task 10 is spent on integration. Local rules (loan periods, local
collections, local exceptions) collide with one platform policy, and the data-protection scope
grows from "one branch's readers" to "every resident", which is a different legal conversation.

## 4. Forecast B — deployment

Instead of integrating upward, the system spreads outward: **self-service points outside the
branches** — metro stations, a campus, a 24/7 outdoor wall unit — each a small terminal with
the same loan API, serving a smaller collection.

**Useful effect:** access stops depending on a building and its opening hours. The load spreads
across many small points, the queue at the main branch drops, and the service reaches readers
who never come to the centre.

**Contradiction / risk:** *the cheaper each point is, the more expensive the whole network
becomes to keep true.* Books now travel between sites, so the lagging copy-state subsystem
becomes critical: a copy returned at the metro must be checked in, transported and re-shelved,
and until then it is "available" to nobody or to everybody. Theft and damage rise with
unattended sites, maintenance cost scales with the number of locations, and the branch loses
the informal control that comes from staff seeing the shelf every day.

## 5. Which one is realistic

Both transformations need the same prerequisite: a copy-state model with a sorting scan and a
terminal heartbeat (Tasks 40 and 42). Without it, Forecast B makes the record worse, and
Forecast A makes the damage city-wide. With it, B is the cheaper next step — it reuses the
existing API and does not require fourteen branches to agree on one policy — and A becomes the
step after that.

```mermaid
flowchart LR
    P["Poly<br/>(today)"] --> S["Super-system<br/>city platform"]
    P --> D["Deployment<br/>out-of-branch points"]
    P -.->|"copy state never fixed"| C["Collapse<br/>back to the desk"]
```

---

## Conclusion

The system has grown in channels but not in feedback: it is a poly-system whose physical side
still lags. The next transformation is either upward into a city platform or outward into
unattended points — and both are safe only after the copy-state subsystem catches up, otherwise
the poly-system collapses back into the desk it was meant to replace.
