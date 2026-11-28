package com.eventqr.app.preview

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Draws every Android Studio preview the way the Design view does and checks its sample data is on screen,
 * so a preview that crashes or stays on a spinner fails here. Pictures go to app/build/previews/.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h851dp-xxhdpi")
class PreviewsRenderTest(private val name: String, private val expected: String, private val preview: @Composable () -> Unit) {

    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun rendersWithItsSampleData() {
        // Android Studio sets this while drawing previews; the camera shows a placeholder because of it.
        compose.setContent { CompositionLocalProvider(LocalInspectionMode provides true) { preview() } }
        compose.waitForIdle()
        val shown = compose.onAllNodesWithText(expected, substring = true, useUnmergedTree = true).fetchSemanticsNodes()
        assertTrue("$name should show \"$expected\"", shown.isNotEmpty())
        // Draw the window in software; Compose's own capture waits for a hardware redraw Robolectric never does.
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { view.draw(Canvas(bitmap)) }
        val out = File("build/previews").apply { mkdirs() }
        File(out, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    companion object {
        private fun case(name: String, expected: String, preview: @Composable () -> Unit) = arrayOf(name, expected, preview)

        @JvmStatic
        @Parameters(name = "{0}")
        fun previews(): List<Array<Any>> = listOf(
            // Attendee
            case("01-login", "Sign in") { LoginPreview() },
            case("02-register", "Create account") { RegisterPreview() },
            case("03-attendee-events", "Annual Tech Summit") { AttendeeEventListPreview() },
            case("04-attendee-event", "My Progress") { AttendeeEventDetailsPreview() },
            case("05-qr", "EQR-7-A1B2C3") { QrCredentialPreview() },
            case("06-my-progress", "Tech Trivia Quiz") { MyProgressPreview() },
            case("07-quiz", "Which talk opened the summit?") { QuizMilestonePreview() },
            case("08-paused", "Paused") { PausedPreview() },
            case("09-certificate", "EQR-2026-FF42A400A4") { CertificatePreview() },
            case("10-feedback", "Perceived Usefulness") { FeedbackPreview() },
            case("11-profile", "John Doe") { ProfilePreview() },
            // Marshal and staff
            case("12-marshal-event", "Marshal Mode") { MarshalEventDetailsPreview() },
            case("13-marshal-scan", "Camera") { MarshalModeScanPreview() },
            case("14-marshal-attendee", "Alex Reyes") { MarshalModePausedAttendeePreview() },
            case("15-staff-scan", "Camera") { StaffScanPreview() },
            // Organizer setup
            case("16-organizer-events", "Hackathon Finals") { OrganizerEventListPreview() },
            case("17-organizer-event", "Milestones") { OrganizerEventDetailsPreview() },
            case("18-create-event", "Event name") { CreateEventPreview() },
            case("19-milestone-settings", "Student Research Day") { MilestoneSettingsPreview() },
            case("20-milestones-ready", "Submit project reflection") { MilestoneListReadyPreview() },
            case("21-milestones-draft", "40%") { MilestoneListDraftPreview() },
            case("22-edit-quiz", "Tech Trivia Quiz") { EditQuizMilestonePreview() },
            case("23-quiz-builder", "Which talk opened the summit?") { QuizBuilderPreview() },
            case("24-marshals", "Maria Santos") { MarshalsPreview() },
            case("25-secret-code", "Generate") { SecretCodePreview() },
            case("26-certificate-rules", "Tech Trivia Quiz") { CertificateRulesPreview() },
            case("27-staff", "lea@eventqr.test") { StaffPreview() },
            case("28-scan-purposes", "Sponsor booth") { ScanPurposesPreview() },
            case("29-registrations", "paolo@eventqr.test") { RegistrationsPreview() },
            // Organizer monitoring and results
            case("30-dashboard", "Grace Ong") { DashboardPreview() },
            case("31-attendee-progress", "Nina Lim") { AttendeeProgressPreview() },
            case("32-timeline", "paused 24 min") { TimelinePreview() },
            case("33-pause-history", "Alex Reyes") { PauseHistoryPreview() },
            case("34-eligibility", "Carl Uy") { EligibilityPreview() },
            case("35-evaluation", "Paper checklist") { EvaluationBaselinePreview() },
            case("36-questionnaire-results", "Perceived Usefulness") { QuestionnaireResultsPreview() },
        )
    }
}
