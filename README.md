# EventQR v2

EventQR with milestone-based participation verification: weighted milestones, a pause and resume protocol checked
by marshals, certificates decided from verified progress, and the evaluation tools from the study.

| Part | Folder | What it is |
| --- | --- | --- |
| Backend | `backend/` | Java 17, Spring Boot, PostgreSQL (Supabase in production). See `backend/README.md`. |
| Android app | `mobile/` | Kotlin and Jetpack Compose, Android 8.0 (API 26) and newer. |
| API contract | `docs/api/` | `openapi.json` plus a guide to roles, screens and error codes. |
| Design | `docs/superpowers/specs/` | The approved design, including where it differs from the SRS and SDD. |

## Try it on this computer

1. Start the backend with a temporary database and sample data:

       powershell -File scripts/run-local.ps1

2. Open `mobile/` in Android Studio and run the `app` configuration on an emulator. The debug build talks to
   `http://10.0.2.2:8080/`, which is this computer as seen from the emulator. For a phone on the same Wi-Fi, set
   `eventqr.baseUrl=http://<this computer's address>:8080/` in `mobile/local.properties` and rebuild; debug builds
   allow plain HTTP only to the emulator and that address. Windows Firewall must let Java accept connections on that network.
3. Sign in with a sample account (all `@eventqr.test`; the password is in
   `backend/src/test/java/com/eventqr/LocalDevApplication.java`):

   | Account | Role | Good place to start |
   | --- | --- | --- |
   | `organizer` | Organizer | Hackathon Finals: dashboard, certificates, evaluation |
   | `maria` | Marshal | Annual Tech Summit: Marshal Mode |
   | `john` | Attendee | Annual Tech Summit: My Progress, pause |

   The sample event code for resuming is in the same file.

## See the screens in Android Studio

The app is built with Jetpack Compose, so screens are Kotlin code, not XML layouts. Open any file in
`mobile/app/src/debug/java/com/eventqr/app/preview/` (attendee, marshal, organizer setup, organizer results) and choose
**Split** or **Design** to see every screen with sample data. The screens' code is in `mobile/app/src/main/java/com/eventqr/app/feature/`.

## Tests

    cd backend; ./mvnw test
    cd mobile; ./gradlew testDebugUnitTest   # also draws every preview into mobile/app/build/previews/

## Not done yet

- Supabase is not connected. Put the connection details in `backend/.env` (see `backend/README.md`).
- Release builds need a real HTTPS backend address (`eventqr.releaseUrl` in `mobile/local.properties`) and a
  signing key.
- QR scanning with the camera was only tried on the emulator; check it on a real phone.
