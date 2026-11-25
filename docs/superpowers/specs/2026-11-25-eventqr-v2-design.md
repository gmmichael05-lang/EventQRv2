# EventQR V2: Backend and Android App Design

Date: 2026-11-25
Status: approved 2026-11-25
Sources: Project Proposal (FinalRevised), SRS v0.2, SDD v0.2 (the PDFs in the project root)

How to read this document: anything marked **[Doc]** comes from your documents. **[You]** is something
you decided in our conversation. **[Call]** is my decision where the documents are silent or disagree;
change any of them.

---

## 1. Intent

Certificates in the existing EventQR app depend on attendance alone, so someone who left early gets the
same certificate as someone who stayed. An attendee who has left can also complete activities using
information passed on by people inside. EventQR V2 lets an organizer define weighted milestones, locks
those milestones while an attendee is paused, requires a marshal to resume them, and issues one of four
certificate types from what each attendee actually did. [Doc]

Users: organizers, marshals (staff with a marshal assignment), attendees. [Doc]

## 2. Goals, non-goals, anti-goals

**Goals** [Doc]
- All 14 features, UC-M01 to UC-M14, in five modules, on a REST backend and an Android app.
- The 20 extension tables in the SDD.
- The measurable targets: weights total exactly 100%; progress accuracy at least 90%; certificate
  agreement at least 95%; relay prevention at least 95%; questionnaire mean at least 4.0.

The app computes and reports the last four targets. Meeting them depends on your pilot event.

**Goal added by you**
- A small EventQR base (login, events, registration and QR, check-in, staff, certificates), because the
  existing source code is not available. [You]

**Non-goals**
- Biometric verification and third-party integrations. [Doc] Supabase is used only to host the central
  database, not as a feature integration.
- Points, rewards, exit logging, and event-approval workflow of the original EventQR. [Call]
- iOS, web, push notifications, email, offline recording. [Call]
- Organizer viewing of uploaded submission files; no document specifies it. [Call]
- Rebuilding the original EventQR's look or code. Only what the extension needs is built. [Call]

**Anti-goals** (failure even if it runs)
- A paused attendee can open or submit a milestone by any route, including a direct API request or a
  linked booth scan.
- Anyone except an assigned marshal with the right code can resume an attendee.
- A pause or resume is saved without its log entry, or a log entry can be changed or deleted.
- The secret code or a quiz answer key reaches an attendee's device.
- Events with milestones off behave differently because of the extension.
- Anyone can read or change event data through Supabase directly, bypassing the backend's role checks.

## 3. Constraints

- Android: Kotlin, Jetpack Compose, Material 3. Backend: layered services behind REST/JSON. [Doc]
- HTTPS outside local development. Debug builds may use HTTP to the local machine only. [Call]
- A connection is required to record completions, pauses and resumes. [Doc]
- Up to 300 attendees per event. [Doc]
- The base must be replaceable: extension code reaches it only through the interfaces in section 6. [Call]
- Builds download libraries from Maven Central and Google Maven.

## 4. Approaches

| Approach | Trade-off | Result |
|---|---|---|
| A. Small base plus the extension | Runs end to end; the base is extra work and is replaceable later | **Picked** [You] |
| B. Build inside the existing EventQR code | Closest to the documents | Ruled out: no source code [You] |
| C. Extension only, with mocks | Least work | Dropped: no login or check-in, so no pilot |

## 5. Technology

| Part | Choice |
|---|---|
| Backend | Java 17, Spring Boot 3.5.x, Maven wrapper, Spring Security with JWT, Spring Data JPA [Call; Spring types appear in the SDD] |
| Database | Supabase [You]: hosted PostgreSQL, reached by the backend over JDBC; Flyway migrations, all times in UTC [Call] |
| Hashing | BCrypt for passwords and secret codes [Doc assumption] |
| Reports | Plain CSV writer; OpenPDF for PDF [Call] |
| Mobile | Kotlin, Compose, ViewModel + StateFlow [Doc]; Navigation Compose, Retrofit/OkHttp, CameraX + bundled ML Kit barcode scanning, ZXing core for showing QR codes [Call] |
| Mobile SDK | minSdk 26, target and compile SDK 35 [Call; SDK 35 is installed] |
| Tests | JUnit 5 and MockMvc against a throwaway embedded PostgreSQL, never against Supabase; JUnit and Compose UI tests on Android [Call] |

**How Supabase is used** [Call unless marked]
- The app talks only to the Spring Boot backend, and only the backend talks to Supabase. This keeps the SDD's
  layers: app, API, services, central database. Supabase Auth, Data API, Realtime and Edge Functions are not used.
- All tables live in a private schema named `eventqr` that is not exposed through Supabase's Data API, with
  row-level security on and no public policies. No Supabase key is placed in the Android app.
- ERD types map directly: bigint stays bigint (identity), varchar/text/boolean/int/decimal stay the same,
  datetime becomes timestamptz, json becomes jsonb. Table and column names are kept in lower case.
- The backend connects through the Supabase session pooler (port 5432, SSL required) with a small pool.
  The transaction pooler is avoided because it does not suit row locks with prepared statements.
- You create the Supabase project and put its connection values in `backend/.env`, which is git-ignored.
  Nobody types the password into chat, and it is never committed.
- Uploaded submissions stay on the backend's disk behind `SubmissionStorageService`, so they can move to
  Supabase Storage later.
- Supabase free projects pause when idle; wake the project before a demo or the pilot.

```
EvenQrV2/
├─ docs/
├─ backend/     com.eventqr
│   ├─ core/            base app (replaceable)
│   ├─ integration/     interfaces between base and extension
│   ├─ milestone/       Module 1
│   ├─ participation/   Module 2
│   ├─ certificate/     Module 3
│   ├─ pause/           Module 4
│   └─ evaluation/      Module 5
└─ mobile/      com.eventqr.app
    ├─ core/            theme, network, session, navigation, shared components
    └─ feature/         auth, attendee, organizer, staff, marshal, evaluation
```

## 6. EventQR base

Everything here is a [Call], kept to what the extension needs.

**Accounts.** One role per account: ORGANIZER, STAFF or ATTENDEE. Attendees register themselves in the app.
Organizer and staff accounts come from local sample data. Login returns an 8-hour JWT. Roles and
assignments are read from the database on every request, so removing a marshal takes effect at once.

**Events.** An organizer creates and edits their own events (name, venue, start, end). Events are approved
automatically. "Started" and "ended" are decided from server time. An event can be edited until it starts,
and a schedule change is refused if a milestone window would fall outside it. Registration closes when the
event ends.

**Registration and QR.** An attendee registers for an event and receives a random QR value that is not
derived from any ID.

**Scanning.** Assigned staff choose a scan purpose (Entry, Attendance, or a booth/session) and scan a QR
code. Duplicate and invalid scans are rejected with a reason.

**Certificates.** One certificate per registration, shown in the attendee app with its type.
Milestones off: an attended attendee can get the plain Attendance certificate after the event ends.
Milestones on: only the extension's finalized decision creates it.

**Tables:** USER_ACCOUNT, EVENT, EVENT_REGISTRATION, QR_CREDENTIAL, STAFF_ASSIGNMENT, SCAN_PURPOSE,
ENTRY_TRANSACTION, ATTENDANCE_TRANSACTION, VISIT_TRANSACTION, TRANSACTION_LOG, CERTIFICATE. Names and the
columns shown follow the SDD ERDs. `TransactionLogMirror` copies PAUSE and RESUME entries to TRANSACTION_LOG,
as the 4.3 class diagram and ERD show.

**Interfaces the extension uses:** current user and role, event lookup and ownership, staff assignment
reader, registration lookup and QR verification, attendance record reader, scan purpose reader, visit
recorded event, `CertificateGenerationAdapter.send(attendeeId, eventId, type)`.

**Base endpoints:** `POST /auth/register`, `POST /auth/login`, `GET /me`, `GET|POST /events`,
`GET|PUT /events/{id}`, `GET|POST /events/{id}/registrations`, `GET /me/registrations`,
`GET /registrations/{id}/qr`, `GET|POST|DELETE /events/{id}/staff`,
`GET|POST /events/{id}/scan-purposes`, `POST /events/{id}/scans`, `GET /registrations/{id}/certificate`.

## 7. Roles

| Action | Organizer of the event | Marshal of the event | Attendee |
|---|---|---|---|
| Milestones, rules, code, marshals, dashboard, history, finalize, evaluation | Yes | No | No |
| Look up attendee, check pause, resume, log exit without pause | No | Yes | No |
| Own milestones, progress, pause, certificate | No | No | Own only |
| Questionnaire, after it opens | Yes | Yes | If attended |

A marshal keeps the base app's normal staff scanning. Because an account has one role, a marshal
can never be the attendee they resume.

## 8. Behavior by module

**The diagrams are the contract.** [You, by asking that they be followed] Class names, public methods, fields and
enum values come from the SDD class diagrams; tables, columns and relationships from the ERDs; call order,
endpoints and status codes from the sequence diagrams; decision order and messages from the SRS activity
diagrams; actors from the use case diagrams. The diagrams' `Int?`/`Long?` notation becomes nullable Java types.
Additions allowed: private helpers, repositories, configuration, the base app, and the deviations in section 13.

Status codes from the sequence diagrams include: 400 field error; 403 no access; 409 not allowed now;
422 total weight above 100% (with the remaining weight); 404 "Assign as staff first"; 423 paused; 401 wrong code.

Errors use `{code, message, nextStep}` so each rejection states its reason and next step (NFR-USA-M03).

### Module 1: Milestone setup and progress
- `GET|PUT /events/{id}/milestone-settings`. Cannot change once a completion exists. [Doc] Cannot be
  turned on after the event starts, because milestones are read-only by then. [Call]
- `GET|POST /events/{id}/milestones`, `PUT|DELETE /events/{id}/milestones/{milestoneId}`. Types SUBMISSION,
  QUIZ, OTHER_ACTIVITY; whole-number weight 1-100; optional window inside the event schedule; read-only
  once the event starts. Total above 100 is rejected; below 100 is DRAFT; exactly 100 is READY. [Doc]
- A quiz needs at least one question, each with 2-6 choices, one correct answer and points of at least 1.
  Maximum score is the sum of points. Only quizzes can be graded. [Call] Questions are saved as part of the
  milestone; the answer key is returned only to the organizer.
- `GET /events/{id}/my-progress` and `GET /events/{id}/progress`.
- Milestone state, first match wins: Completed, Closed, Locked (if Paused), Upcoming, Open. This matches
  the Paused wireframe. With no window set, the event start and end apply. [Call]
- `GET|POST|DELETE /events/{id}/marshals`. Must already be assigned staff. Removing the staff assignment
  also removes the marshal assignment. [Call] Marshal changes are "logged" by the assigned and removed
  fields of MARSHAL_ASSIGNMENT. [Call]

### Module 2: Participation
- `GET /events/{id}/my-milestones`, `POST /milestones/{id}/completions` (JSON or multipart). [Doc]
- `GET /milestones/{id}`, added so that *opening* a milestone while Paused is rejected and flagged. [Call]
  The app then shows the locked Milestone Detail wireframe using only name, type, weight and window; the
  description and quiz questions are withheld.
- Order of checks: registered; set is READY; status activated from an entry or attendance record;
  PAUSED gives 423 and a FLAGGED LOCKED_ATTEMPT; NOT_STARTED gives 409; window and duplicate give 409. [Doc]
- Completion and pause lock the same participation row, so they cannot both win. A unique key on
  (milestone, registration) blocks duplicates. Progress is recomputed in the same transaction.
- A quiz allows one attempt and counts as completed at any score; the score matters only for Excellence. [Call]
- Files: PDF, JPG, PNG, DOC, DOCX up to 10 MB, checked by content as well as extension, stored outside any
  public folder under random names. [Call; the 10 MB limit is a Doc assumption]
- An activity linked to a booth is completed only by the booth scan. A scan while Paused still records the
  visit but gives no completion and is flagged. [Call]
- `GET /events/{id}/milestone-dashboard`, `GET /registrations/{id}/timeline`,
  `GET /events/{id}/milestone-report?format=csv|pdf`. CSV cells that could run as spreadsheet formulas are
  escaped. [Call]

### Module 3: Certificates
- `GET|PUT /events/{id}/certificate-rules`, editable until the event starts. [Doc]
- Decision, highest type first; only attended attendees; uses frozen progress if still Paused:
  1. EXCELLENCE if at least one graded milestone has a minimum score, every such milestone is met, and
     progress is 100% (unless the rule turns that requirement off).
  2. COMPLETION if progress is 100%.
  3. PARTICIPATION if a percentage is set and reached, or if none is set and at least one milestone counts. [You]
  4. ATTENDANCE otherwise.
- `GET .../certificate-decisions/preview`, `POST .../finalize`, `POST .../retry`. Only after the event ends
  and only once. Decisions are saved first, then each is sent; a failed send keeps its decision and can be
  retried. The base creates at most one certificate per registration, so a retry cannot duplicate it. [Call]
- If the event began while the set was still DRAFT, nobody can complete milestones; attended attendees get
  ATTENDANCE. The organizer sees a warning before the start and can turn milestones off. [Call]

### Module 4: Pause and resume
- `POST /events/{id}/pause`: 201 when paused, 200 if already paused, 409 if not checked in. [Doc] Pause and
  resume are refused after the event ends. [Call]
- `POST /marshal/events/{id}/lookup`, `/pause-checks`, `/resumes`, `/exit-without-pause`. [Doc]
- The app sends the scanned QR value with each action and the server verifies it again, so a registration
  ID alone is never enough. [Call] This adds `qrValue` to the SDD's request body.
- Wrong code: 401 with code `WRONG_CODE`, "n of 5"; the app must not treat it as a sign-out. The fifth in a
  row is FLAGGED and blocks that marshal in that event for 5 minutes (401 `RESUME_BLOCKED`). Attempts
  during the block are logged but do not extend it; the count then restarts. The count comes from the log,
  so a server restart does not clear it, and concurrent attempts are handled one at a time. [Doc limits; Call method]
- A direct resume by an attendee account: 403 and FLAGGED UNAUTHORIZED_RESUME. By any other non-marshal:
  403 and REJECTED. [SRS and SDD differ; Call]
- An invalid QR, or a resume for an attendee who is not Paused, is denied and logged, as activity diagrams
  4.1 and 4.2 show. The EntryType enum has no value for these, so they use UNAUTHORIZED_RESUME (REJECTED) with
  the reason in `detail`. [Call]
- Rejection log entries are committed even though the request fails.
- `GET .../secret-code/status`, `PUT .../secret-code`, `POST .../secret-code/generate`. 6-12 letters or
  digits, case-sensitive [Call]; the new code is shown once; it must differ from the current one; the old
  one stops at once.
- The log is append-only: insert-only repository, plus database triggers that reject update, delete and truncate.
- `GET .../pause-history` with paging and filters. An unresumed pause counts to the event end and shows
  "Not resumed".

### Module 5: Evaluation
- `GET|PUT .../evaluation/baseline`, `GET|POST .../evaluation/samples`,
  `PUT .../evaluation/samples/{sampleId}/manual`, `PUT .../evaluation/relay-test-accounts`,
  `GET .../evaluation/metrics`, `GET .../evaluation/metrics/export`.
- The sample is drawn once per event, after it ends, and manual entry never shows the system's values. [Doc]
- Progress accuracy and certificate agreement divide by the sampled attendees that have a manual entry, and
  the report shows how many are entered ("8 of 10"). [SRS and SDD differ slightly; Call]
- Relay prevention = rejected or flagged attempts / all relay attempts by test accounts. A completion
  accepted inside a test account's open pause counts as a failed attempt. [Call] Without this the SDD
  formula can only give 100%.
- `POST .../questionnaire/open`, `GET .../questionnaire`, `POST .../questionnaire/responses`,
  `GET .../questionnaire/results`. Six fixed items, worded as in the wireframe; consent required; one
  response per user per event; opened after the event ends. The entry appears in the app; no push.

## 9. Screens

Style comes from the SDD wireframes: white top bar, pale lavender-gray background, rounded white cards,
indigo-to-violet gradient buttons, colored status chips, blue event card. [Doc]

- **Shared/base:** Login, Register, Event list, Event details, My QR, Certificate, Profile
- **Attendee:** My Milestones, Milestone Detail/Submit, Quiz, My Progress, Pause dialog, Paused, Event Feedback
- **Organizer:** Event form, Staff, Scan Purposes, Milestone Settings, Milestones, Add/Edit Milestone, Quiz
  Builder, Attendee Progress, Marshals, Dashboard, Timeline, Export, Certificate Rules, Certificate
  Eligibility, Secret Code, Pause History, Evaluation (Baseline, Manual, Metrics), Questionnaire Results
- **Staff and marshal:** Assigned events, Scanner, Marshal Mode, Attendee Status, Secret Code dialog

Wireframe corrections [Call]:
1. Settings text saying certificates come only after completing milestones is reworded.
2. The "answered in 6 seconds" flag is left out; no requirement defines it.
3. The dashboard's "Eligible / Not eligible" and "Milestone-based / Attendance-only" labels become the four
   certificate types, as SRS UC-M06 says.

A scanned attendee can be checked or resumed in at most three actions (NFR-USA-M02).

## 10. Verification

- Each feature: tests written with it, covering its main flow and every SRS exception flow.
- Each phase: a diagram check comparing classes, tables, endpoints and status codes with the SDD.
- Each phase: regression test that events with milestones off are unchanged (NFR-REL-M06).
- Scripted participation scenarios: all, some, none, attendance only, aced quiz.
- Scripted relay scenarios: open while paused, submit while paused, linked scan while paused, attendee
  resumes directly, non-marshal resumes, wrong code, old code, six wrong codes, pause racing a completion.
- 300-attendee timing: completion 5 s, pause 3 s, resume 5 s, dashboard 5 s, finalize 60 s, report 30 s.
- Android: emulator walkthrough of each role. Camera scanning also needs one check on a real phone,
  which you would do.

## 11. Build order

0. Base → 1. Module 1 → 2. Feature 2.1 → 3. Module 4 → 4. Module 3 → 5. Feature 2.2 → 6. Module 5 →
7. Verification. Each phase includes backend, tests and screens, and ends in something you can run.
A git repository is created at the start of phase 0. Nothing is pushed anywhere.

## 12. Left to the builder

Private helpers, DTO fields the diagrams do not list, exact library versions, index choices, sample data (it must include
one upcoming, one running and one ended event, so every screen can be shown without waiting), spacing and
icons, message wording beyond the SRS-quoted text, and wireframe detail not contradicted here. The builder
reads the matching SDD diagrams and wireframes before starting each feature.

## 13. Diagram coverage and deviations

Compared with this design: the architecture diagram, all 15 SDD class diagrams, all 15 sequence diagrams, all
15 ERDs, all 14 use case diagrams and all 14 activity diagrams. Wireframes were partly compared; the remaining
ones are read before their screens are built.

**Decided: Participation when a percentage is set.** The documents disagree.
- *Either one is enough* (proposal, SRS UC-M07 main flow, SRS activity diagram 3.1): one completed milestone
  always gives Participation, so the percentage never changes the result.
- *Percentage replaces it* (SDD pseudocode, SDD Certificate Rules and Eligibility wireframes): below the
  percentage the attendee gets Attendance. In the Eligibility wireframe, 20% progress gives Attendance.

Decision: **percentage replaces it**. [You] With no percentage set, one milestone gives Participation.

**Deliberate deviations** [Call]

| Diagram | Deviation | Reason |
|---|---|---|
| 1.1 sequence | Milestones cannot be turned on after the start | They are read-only by then (UC-M02) |
| 2.1 sequence | A READY check, and `GET /milestones/{id}` | UC-M05 precondition; NFR-SEC-M05 "open" |
| 3.1 pseudocode | Excellence needs at least one minimum score | Otherwise an unset score counts as met |
| 4.2 sequence | `qrValue` added to pause-check and resume requests | A registration ID alone must not be enough |
| 4.2 sequence | Attendee's direct resume is FLAGGED, not REJECTED | SRS UC-M10 5a says flagged |
| 4.2 class | `WrongCodeLimiter` counts from the log | No counter table in the ERD |
| 5.2 sequence | Completions accepted during an open pause count as failures | The formula could only give 100% |
| 4.1/4.2 activity | Invalid QR and not-Paused attempts reuse UNAUTHORIZED_RESUME | No matching EntryType |
| Wireframes | The three corrections in section 9 | They contradict the SRS |
