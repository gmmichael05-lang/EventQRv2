# Prompt for Claude Code in Android Studio

Open the `mobile` folder of `C:\Users\User\Desktop\EvenQrV2` in Android Studio, start Claude Code there, and paste
everything below the line.

---

Build the Android screens for the EventQR Milestone Verification Extension (Modules 1 to 5) in this existing app. The
backend is finished and tested; your job is the mobile app only.

## Read first, in this order

1. `../docs/superpowers/specs/2026-11-25-eventqr-v2-design.md`: the approved design. Sections 7 to 9 and 13 are binding.
2. `../docs/api/README.md`: roles, the screen-to-endpoint map, request details and every error code.
3. `../docs/api/openapi.json`: the exact request and response shapes. Build the Kotlin models from it. Do not guess
   field names.
4. `../docs/reference/figures/`: the wireframes and diagrams from the team's SRS and SDD, in document order
   (`SDD-022.png` is the Milestone Settings wireframe, and so on). `../docs/reference/SDD.txt` and `SRS.txt` hold the
   text. Open the wireframe of each screen before you build it.
5. The existing app under `app/src/main/java/com/eventqr/app/`. Reuse its patterns:
   - `core/network/ApiResult.kt` with `apiCall { }`; `core/ui/Loader.kt` for screens that load data.
   - `core/ui/Components.kt`: `AppScaffold`, `Page`, `AppCard`, `EventCard`, `PrimaryButton`, `SecondaryButton`,
     `StatusChip` and `Tone`, `ProgressBar`, `AppTextField`, `Notice`, `ProblemNotice`, `EmptyState`, `LoadedPage`,
     `DateTimeField`, `InitialsAvatar`. Add components there instead of styling screens one by one.
   - View models take suspend functions, not the whole `ApiService`, so they can be unit tested
     (see `feature/staff/ScanViewModel.kt` and `app/src/test/.../ViewModelsTest.kt`).
   - `navigation/AppNav.kt` holds all routes; `vm { }` creates view models.
   - `core/qr/QrScannerView.kt` scans QR codes; keep the "ask for the camera once per screen" behavior.

## Working rules

- Work on a new branch made from the current one: `git checkout -b phase-1-5-mobile`.
- Change files only under `mobile/`. Do not edit `backend/` or `docs/` except `docs/mobile/`. If the API seems wrong
  or missing something, stop and tell me; do not work around it in the app.
- Commit after each phase with a clear message. Do not push.
- Never put a Supabase key or any secret in the app.
- Keep these rules from the existing code:
  - Only error code `UNAUTHENTICATED` signs the user out. `WRONG_CODE` and `RESUME_BLOCKED` are normal 401 replies
    in Marshal Mode.
  - Show every server rejection as its `message` plus `nextStep`; put `fieldErrors` under the matching field.
  - All text fields use `AppTextField`. It buffers typing so fast input is not lost.
  - Times come in UTC; show them in the phone's time zone with `core/ui/Times.kt`.

## Build in this order

Each phase ends with `./gradlew testDebugUnitTest assembleDebug` passing, a check on the emulator, and a commit.

1. **Models and API.** Add the extension endpoints to `ApiService` and the models to `ApiModels.kt` (or new files
   under `core/network/`), from `openapi.json`. Multipart for submissions; file downloads for reports.
2. **Organizer setup (UC-M01, M02, M04).** From Event Details: Milestone Settings (toggle, how certificates are
   issued, summary; locked notice when completions exist), Milestones list with the weight bar and Draft/Ready,
   Add/Edit Milestone (Submission, Quiz, Other Activity tabs; weight with "remaining"; optional window; link to a
   booth for Other Activity), Quiz Builder, and Marshals.
3. **Attendee milestones and pause (UC-M03, M05, M09).** From Event Details for a registered attendee: My Progress
   (progress card, status chip, milestone list with Completed, Open, Upcoming, Closed, Locked), Milestone Detail with
   Mark Complete, Submit file (system file picker, PDF, image or document, 10 MB) or Quiz, the locked card while
   paused, Request Pause dialog, and the red Paused screen that shows the QR code to the marshal.
4. **Marshal Mode (UC-M09, M10).** Show the Marshal Mode entry on events from `GET /marshal/events`. Scan, then show
   Attendee Status with Confirm Pause, Resume (secret code dialog with the attempt count) or Log Exit Without Pause.
   Measure `durationMs` from the moment the QR is read to the moment the action is sent. At most three taps after
   the scan. Recent actions list.
5. **Organizer monitoring (UC-M06, M11, secret code).** Attendee Progress with search, status filter and sort;
   Milestone Dashboard with summary cards and the four certificate types; Attendee Timeline; Export (CSV or PDF
   saved through the system "save as" dialog); Pause History with filters and per-attendee totals; Event Secret Code
   (status, change twice, Generate, show the new code once).
6. **Certificates (UC-M07, M08).** Certificate Rules (fixed priority list, optional participation percentage, minimum
   score per graded milestone) and Certificate Eligibility (counts per type, each attendee with progress, graded score,
   "Paused and not resumed" note, send status; Finalize with a confirmation dialog, disabled until the event ends;
   Retry when sends failed). The attendee's existing Certificate screen already shows the final type.
7. **Evaluation (UC-M12 to M14).** Evaluation screen with Baseline, Manual Verification (draw sample once, enter
   progress and expected type per attendee without showing system values) and Metrics (three measures with target
   and Met/Not met, marshal times, baseline, relay test account toggles, export). Event Feedback questionnaire with the
   consent box and six 1-to-5 items, highlighting unanswered ones; Questionnaire Results for the organizer.

Use the wireframe corrections in design section 9: reword the Milestone Settings text that says certificates come
only after milestones, leave out the "answered in 6 seconds" flag, and label the dashboard with the four certificate
types.

## Tests

For each new view model, add unit tests in `app/src/test/` for: input checks that must not call the server, server
field errors shown on the form, double taps sending one request, and a rejected request showing the server's reason.
At least: weight total and "remaining" in the milestone form, quiz builder validation (2 to 6 choices, a correct
answer chosen), quiz answers sent as `{questionId: choice}`, the locked state after a 423, marshal resume showing
"n of 5" and not signing out on `WRONG_CODE`, and the questionnaire refusing to submit with unanswered items.

## Running it

- Backend: from the repository root run `powershell -ExecutionPolicy Bypass -File scripts\run-local.ps1`. It serves
  `http://localhost:8080` with sample data; the app's debug build already points at `http://10.0.2.2:8080/`.
- Sample accounts and what each event is set up for are at the end of `../docs/api/README.md`. Sign in as
  `organizer`, `maria` (marshal), `john` or `alex` (attendees) on "Annual Tech Summit", and as `organizer` on
  "Hackathon Finals" for certificates and evaluation.
- Gradle needs JDK 17: `JAVA_HOME=C:\Program Files\Java\jdk-17`.
- The emulator camera cannot scan a real QR code; use the typed-code box in Marshal Mode, which must send exactly
  what the camera would.

## When you finish

Tell me what you built, which phases passed on the emulator, anything you could not check (for example camera
scanning on a real phone), and any place where the API did not fit a wireframe.
