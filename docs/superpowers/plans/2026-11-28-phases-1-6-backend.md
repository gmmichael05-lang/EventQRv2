# Phases 1 to 6: Extension Backend Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans. Steps use checkbox (`- [ ]`) syntax.

**Goal:** All 14 extension features (UC-M01 to UC-M14) as REST endpoints over the 20 SDD tables, with an exported OpenAPI contract for the Android app.

**Architecture:** One Spring Boot service. The extension packages `milestone`, `participation`, `certificate`, `pause` and `evaluation` reach the base only through `com.eventqr.integration`. Class names follow the SDD class diagrams.

**Tech Stack:** As Phase 0, plus springdoc-openapi (contract export) and OpenPDF (PDF reports).

**Spec:** `docs/superpowers/specs/2026-11-25-eventqr-v2-design.md` (sections 8 and 13 are binding).

## Global Constraints

- Everything in Phase 0's Global Constraints.
- Rejections that must be logged commit their log entry although the request fails.
- `pause_activity_log` rejects update, delete and truncate in the database.
- A paused attendee cannot open or complete a milestone by any route, including a linked booth scan.
- Participation: when a percentage is set it replaces the one-milestone rule (design section 13).
- Excellence needs at least one minimum score set, every set score met, and 100% unless the rule turns that off.
- The Android app is not changed by this plan; a separate session builds it from `docs/api/`.

## Review Focus

1. A pause and a completion arriving together for one attendee: the completion either lands before the pause or is refused; progress never moves after the pause.
2. Two marshals typing wrong codes at the same time: each marshal's own count is exact and the block holds.
3. The event's schedule edited after milestones exist: a window outside the new schedule is refused.
4. A staff member removed from the event while a marshal: marshal actions fail at once.
5. A quiz answer that is not one of the choices, or a question ID from another quiz: counted wrong, never a crash.

---

### Task 1: Schema and test support
`V2__milestone_extension.sql` with the 20 tables, partial unique indexes (one open pause, one active code, one active marshal assignment), the append-only trigger and RLS. `ExtensionTest` builds a running event with three weighted milestones, a marshal and an event code.
- [ ] Write all module API tests; run; expect failures. Commit.

### Task 2: Module 1 (UC-M01 to UC-M04)
Settings, milestones with quiz questions, weight validation (422 over 100%), schedule guard, progress, marshal assignment.

### Task 3: Module 2.1 (UC-M05)
Activation from entry or attendance, completions (in-app, quiz, file, linked scan), locked attempts, progress.

### Task 4: Module 4 (UC-M09 to UC-M11)
Pause, marshal lookup and check, secret code, resume with the log-derived wrong-code limiter, exit without pause, pause history.

### Task 5: Module 3 (UC-M07, UC-M08)
Rules, rule engine, preview, finalize with per-attendee send, retry.

### Task 6: Module 2.2 and Module 5 (UC-M06, UC-M12 to UC-M14)
Dashboard, timeline, CSV and PDF report, baseline, sample, manual verification, metrics, questionnaire.

### Task 7: Contract and live check
`OpenApiExportTest` writes `docs/api/openapi.json`; `docs/api/README.md` lists flows, error codes and the screens each endpoint serves; live run against the local server.
