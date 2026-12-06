# SSE Task 41 — Dynamicity and Micro-Level Forecast

**Subject:** Soft Engineering · **Course:** 2026 HR S5 Soft Engineering

## Task

Take one key component of the system, place it on the dynamicity line (rigid → jointed →
flexible → field-based / adaptive), name its previous state and possible next states, say
whether a transition to the micro-level is possible, what problem it would solve, and what new
risk or contradiction it would create.

---

## The component

The **session and loan flow of the kiosk application** — the control unit from Task 40: the
code that decides which step comes next (identify → scan → validate → register → confirm,
M1–M6 in Task 6). I pick it because it is where every change request lands: a new fine rule, a
branch-specific limit, an accessibility mode.

## 1. Current state — jointed

The flow is not one block: it is a fixed chain of modules with rules between them. Each branch
can set its own loan period and limit in the library system, and the accessibility settings
change text size and timeout. But the *order* of the steps and the set of branches are compiled
into the app: a new kind of exception means a new release.

**Previous state — rigid.** The first version was one screen script per transaction: borrow,
return, check, each with a hard-coded sequence. Anything outside it — a fine, a damaged copy,
a reader over the limit — ended the session with "please contact the desk". That is the state
the kiosk had before the rules were separated from the screens.

| State | What it means here | Example |
|---|---|---|
| rigid | one fixed script, no variation | v1: any exception ends the session |
| **jointed (now)** | fixed modules, configurable parameters | branch sets loan period; M1–M6 always in the same order |
| flexible | flow assembled from a rule set at run time | a branch adds a step without a release |
| field-based / adaptive | the flow reacts to context continuously | the terminal changes its own sequence for a reader in a hurry or with a stroller |

## 2. Possible next states

**Flexible (the realistic next step).** Move the flow definition out of the code into a
configuration: steps, conditions and messages as data, one engine that executes them. A branch
can add "ask for consent to the newsletter" or "check the reservation shelf" without a
developer.

**Field-based / adaptive (the far end of the line).** The terminal builds the session from
context: card type, accessibility profile, queue length, history of failed scans. Same reader,
different flow on a quiet Tuesday and at 17:40 on Friday.

## 3. Transition to the micro-level — yes

The component can be split further without changing what the reader sees:

| Level | What is split | Result |
|---|---|---|
| finer structure | one session module → separate step handlers | a step can be tested and replaced alone |
| smaller modules | identity / catalogue / loan / notification as separate modules | a failure in notification no longer stops a loan |
| microservices | loan service and catalogue as services with their own stores | independent deployment, one branch can be upgraded first |
| functions / agents | each screen step as a function; a terminal agent that schedules sessions | steps become composable, the terminal can pace itself |
| algorithmic mechanism | queue-aware scheduling instead of a fixed "next reader" | peak-hour load is handled by an algorithm, not by a second terminal |

```mermaid
flowchart LR
    A["Monolith<br/>kiosk app"] --> B["Session engine<br/>+ step functions"]
    B --> C["Identity"]
    B --> D["Catalogue"]
    B --> E["Loan"]
    B --> F["Notification"]
```

## 4. What problem the next state solves

Today every change is a release, and a release is a risk for a terminal that must work on a
Monday morning. With a flexible flow the branch changes its own rules as configuration, and
with the micro-level split a broken notification service stops reminders, not borrowing. It
also fixes the Task 40 finding from the other side: if the terminal is a set of small services,
adding the missing feedback flow (sorting scan, health heartbeat) is one new module instead of
a rewrite.

## 5. New risk / contradiction

> **If we split the flow into small modules and services, then each part can change and fail
> independently, but the loan record stops being one thing in one place — and the kiosk can no
> longer guarantee that "returned" on the screen means "returned" in every service.**

The concrete risks: a network partition between the kiosk and the loan service leaves a book
issued but unconfirmed; a retry after a timeout can register the same copy twice; and IT, who
today reads one log on one terminal, has to trace a loan across five services. The monolith was
rigid but debuggable. So the transition is worth it only with an idempotent loan operation, a
single loan record as the source of truth and one correlation id across the services — otherwise
the cure is worse than the disease.

---

## Conclusion

The kiosk flow moved from rigid scripts to a jointed chain of modules, and the next step is
flexible configuration, with a micro-level split behind it. It buys independent change and
contained failure, at the price of distributed consistency — which is exactly the contradiction
to design for, not to discover in production.
