package com.eventqr.app.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.eventqr.app.core.network.ApiResult
import com.eventqr.app.core.network.AttendeeDto
import com.eventqr.app.core.network.AttendeePauseStatusDto
import com.eventqr.app.core.network.AttendeeProgressDto
import com.eventqr.app.core.network.AttendeeRowDto
import com.eventqr.app.core.network.AttendeeTotalDto
import com.eventqr.app.core.network.BaselineDto
import com.eventqr.app.core.network.CertificateDto
import com.eventqr.app.core.network.CertificateRuleDto
import com.eventqr.app.core.network.CertificateType
import com.eventqr.app.core.network.DashboardDto
import com.eventqr.app.core.network.DashboardSummary
import com.eventqr.app.core.network.EntryType
import com.eventqr.app.core.network.EventDto
import com.eventqr.app.core.network.GradedMilestoneDto
import com.eventqr.app.core.network.GroupMeans
import com.eventqr.app.core.network.ItemDto
import com.eventqr.app.core.network.LogEntryDto
import com.eventqr.app.core.network.LogResult
import com.eventqr.app.core.network.MetricsDto
import com.eventqr.app.core.network.MilestoneDetailDto
import com.eventqr.app.core.network.MilestoneDto
import com.eventqr.app.core.network.MilestoneLine
import com.eventqr.app.core.network.MilestoneSetDto
import com.eventqr.app.core.network.MilestoneState
import com.eventqr.app.core.network.MilestoneType
import com.eventqr.app.core.network.MyMilestoneDto
import com.eventqr.app.core.network.MyProgressDto
import com.eventqr.app.core.network.ParticipationState
import com.eventqr.app.core.network.PauseHistoryDto
import com.eventqr.app.core.network.PauseInfo
import com.eventqr.app.core.network.Person
import com.eventqr.app.core.network.Phase
import com.eventqr.app.core.network.PreviewDto
import com.eventqr.app.core.network.ProposalDto
import com.eventqr.app.core.network.PurposeType
import com.eventqr.app.core.network.QrDto
import com.eventqr.app.core.network.QuestionDto
import com.eventqr.app.core.network.QuestionView
import com.eventqr.app.core.network.QuestionnaireDto
import com.eventqr.app.core.network.Ratio
import com.eventqr.app.core.network.RecentActionDto
import com.eventqr.app.core.network.ResultsDto
import com.eventqr.app.core.network.Role
import com.eventqr.app.core.network.SampleDto
import com.eventqr.app.core.network.SamplesDto
import com.eventqr.app.core.network.ScanPurposeDto
import com.eventqr.app.core.network.SecretCodeStatusDto
import com.eventqr.app.core.network.SetStatus
import com.eventqr.app.core.network.SettingDto
import com.eventqr.app.core.network.StaffDto
import com.eventqr.app.core.network.StaffRoleDto
import com.eventqr.app.core.network.TestAccountDto
import com.eventqr.app.core.network.TimelineItemDto
import com.eventqr.app.core.network.UserDto
import com.eventqr.app.core.ui.EventQrTheme
import com.eventqr.app.feature.events.EventLinks
import java.time.Duration
import java.time.Instant

/**
 * Made-up data for Android Studio previews. Debug builds only: none of this ships in a release.
 * Open any *Previews.kt file in this folder and choose Split or Design to see the screens.
 */
@Preview(name = "Phone", widthDp = 393, heightDp = 851, showBackground = true)
annotation class ScreenPreview

@Composable
fun PreviewTheme(content: @Composable () -> Unit) = EventQrTheme(content)

/** A data function that answers at once, so screens show their content without a server. */
fun <T> ok(value: T): suspend () -> ApiResult<T> = { ApiResult.Ok(value) }

/** For actions a preview never runs, such as saving. */
val never: suspend () -> ApiResult<Nothing> = { ApiResult.NetworkError }

object PreviewData {
    val now: Instant = Instant.parse("2026-11-28T03:00:00Z")
    private fun hours(h: Long): Instant = now.plus(Duration.ofHours(h))
    private fun minutes(m: Long): Instant = now.plus(Duration.ofMinutes(m))

    val attendee = UserDto(19, "john@eventqr.test", "John Doe", Role.ATTENDEE)
    val marshal = UserDto(2, "maria@eventqr.test", "Maria Santos", Role.STAFF)
    val organizer = UserDto(1, "organizer@eventqr.test", "Olivia Reyes", Role.ORGANIZER)

    val summit = EventDto(2, "Annual Tech Summit", "Talks, a trivia quiz and project reflections.", "Main Auditorium, Building A",
        1, hours(-2), hours(9), Phase.RUNNING, registrationId = 7)
    val hackathon = EventDto(4, "Hackathon Finals", "Final round of the student hackathon.", "Engineering Lab", 1,
        hours(-35), hours(-27), Phase.ENDED, registrationId = 19)
    val researchDay = EventDto(3, "Student Research Day", "Poster session and talks.", "Innovation Hall", 1,
        hours(173), hours(181), Phase.UPCOMING)
    val events = listOf(researchDay, summit, hackathon)

    val links = EventLinks(
        edit = {}, staff = {}, purposes = {}, registrations = {}, scan = {}, qr = {}, certificate = {},
        milestoneSettings = {}, milestones = {}, marshals = {}, secretCode = {}, certificateRules = {}, progress = {},
        dashboard = {}, pauseHistory = {}, eligibility = {}, evaluation = {}, questionnaireResults = {}, myProgress = {},
        feedback = {}, marshalMode = {},
    )

    val setting = SettingDto(2, milestonesEnabled = true, setStatus = SetStatus.READY, milestoneCount = 3, totalWeight = 100,
        locked = true, eventStarted = true)

    // ---- attendee

    val qr = QrDto(7, 2, "Annual Tech Summit", "John Doe", "john@eventqr.test", "EQR-7-A1B2C3", "eventqr:7:preview-only")

    val myMilestones = listOf(
        MyMilestoneDto(11, "Attend opening keynote", "Scan in at the main hall.", MilestoneType.OTHER_ACTIVITY, 20,
            hours(-2), hours(-1), MilestoneState.COMPLETED, completedAt = minutes(-95), linkedToScan = true),
        MyMilestoneDto(12, "Tech Trivia Quiz", "Two questions about today's talks.", MilestoneType.QUIZ, 50,
            hours(-1), hours(3), MilestoneState.OPEN, graded = true, maxScore = 10),
        MyMilestoneDto(13, "Submit project reflection", "Upload a one-page PDF.", MilestoneType.SUBMISSION, 30,
            hours(4), hours(8), MilestoneState.UPCOMING),
    )
    val progress = MyProgressDto(2, "Annual Tech Summit", milestonesEnabled = true, setStatus = SetStatus.READY,
        status = ParticipationState.ACTIVE, progressPct = 20, completedCount = 1, totalCount = 3, milestones = myMilestones)
    val pausedProgress = progress.copy(status = ParticipationState.PAUSED, pausedAt = minutes(-12),
        milestones = myMilestones.map { if (it.state == MilestoneState.OPEN) it.copy(state = MilestoneState.LOCKED) else it })

    val quiz = MilestoneDetailDto(
        myMilestones[1],
        listOf(
            QuestionView(1, "Which talk opened the summit?", listOf("Cloud at scale", "Edge AI", "Green computing"), 5),
            QuestionView(2, "How many workshop rooms were open?", listOf("Two", "Three", "Four"), 5),
        ),
    )

    val certificate = CertificateDto("EQR-2026-FF42A400A4", "EXCELLENCE", "Hackathon Finals", "Engineering Lab",
        hours(-35), "John Doe", hours(-20))

    val certificates = listOf(
        certificate,
        CertificateDto("EQR-2026-FF42A400A5", "COMPLETION", "Hackathon Finals", "Engineering Lab", hours(-35), "John Doe", hours(-20)),
        CertificateDto("EQR-2026-FF42A400A6", "PARTICIPATION", "Hackathon Finals", "Engineering Lab", hours(-35), "John Doe", hours(-20)),
        CertificateDto("EQR-2026-FF42A400A7", "ATTENDANCE", "Hackathon Finals", "Engineering Lab", hours(-35), "John Doe", hours(-20)),
    )

    val tamItems = listOf(
        ItemDto(1, "PERCEIVED_USEFULNESS", "The milestone feature helps me get more out of the event."),
        ItemDto(2, "PERCEIVED_USEFULNESS", "Using milestones makes the event more effective."),
        ItemDto(3, "PERCEIVED_USEFULNESS", "Overall, I find the milestone feature useful."),
        ItemDto(4, "PERCEIVED_EASE_OF_USE", "Learning to use the milestone feature was easy for me."),
        ItemDto(5, "PERCEIVED_EASE_OF_USE", "The screens are clear and understandable."),
        ItemDto(6, "PERCEIVED_EASE_OF_USE", "Overall, I find the milestone feature easy to use."),
    )
    val questionnaire = QuestionnaireDto("Hackathon Finals", "OPEN", alreadyAnswered = false, userGroup = "ATTENDEE", items = tamItems)

    // ---- marshal

    val pausedAttendee = AttendeePauseStatusDto(8, "Alex Reyes", "Annual Tech Summit", ParticipationState.PAUSED, 20,
        PauseInfo(31, minutes(-12), "PENDING"))
    val recent = listOf(
        RecentActionDto("Carl Uy", EntryType.RESUME, LogResult.ACCEPTED, minutes(-4)),
        RecentActionDto("Nina Lim", EntryType.WRONG_CODE, LogResult.REJECTED, minutes(-9)),
        RecentActionDto("Paolo Rivera", EntryType.PAUSE_CHECKED, LogResult.ACCEPTED, minutes(-15)),
    )
    val booths = listOf(
        ScanPurposeDto(1, "Main entrance", PurposeType.ENTRY),
        ScanPurposeDto(2, "Keynote hall", PurposeType.ATTENDANCE),
        ScanPurposeDto(3, "Sponsor booth", PurposeType.VISIT),
    )

    // ---- organizer setup

    val milestones = listOf(
        MilestoneDto(11, "Attend opening keynote", "Scan in at the main hall.", MilestoneType.OTHER_ACTIVITY, 20,
            hours(-2), hours(-1), linkedScanPurposeId = 2, displayOrder = 1),
        MilestoneDto(12, "Tech Trivia Quiz", "Two questions about today's talks.", MilestoneType.QUIZ, 50, hours(-1), hours(3),
            graded = true, maxScore = 10, excellenceMinScorePct = 80, displayOrder = 2,
            questions = listOf(
                QuestionDto(1, "Which talk opened the summit?", listOf("Cloud at scale", "Edge AI", "Green computing"), "Edge AI", 5),
                QuestionDto(2, "How many workshop rooms were open?", listOf("Two", "Three", "Four"), "Three", 5),
            )),
        MilestoneDto(13, "Submit project reflection", "Upload a one-page PDF.", MilestoneType.SUBMISSION, 30, hours(4), hours(8),
            displayOrder = 3),
    )
    val milestoneSet = MilestoneSetDto(milestones, totalWeight = 100, setStatus = SetStatus.READY, milestonesEnabled = true, readOnly = false)
    val draftSet = MilestoneSetDto(milestones.take(2).map { if (it.milestoneId == 12L) it.copy(weightPct = 40) else it },
        totalWeight = 60, setStatus = SetStatus.DRAFT, milestonesEnabled = true, readOnly = false)

    val staffRoles = listOf(
        StaffRoleDto(1, 2, "Maria Santos", "maria@eventqr.test", marshal = true, marshalAssignmentId = 1),
        StaffRoleDto(2, 3, "Lea Tan", "lea@eventqr.test", marshal = false),
        StaffRoleDto(3, 4, "Sam Cruz", "sam@eventqr.test", marshal = false),
    )
    val staff = staffRoles.map { StaffDto(it.staffAssignmentId, it.staffUserId, it.fullName, it.email) }
    val registrations = listOf(
        AttendeeDto(7, 19, "John Doe", "john@eventqr.test"),
        AttendeeDto(8, 20, "Alex Reyes", "alex@eventqr.test"),
        AttendeeDto(9, 21, "Paolo Rivera", "paolo@eventqr.test"),
    )
    val codeStatus = SecretCodeStatusDto(codeSet = true, lastChangedAt = hours(-20), code = "K7M2QX")
    val rules = CertificateRuleDto(participationThresholdPct = 40, excellenceRequiresCompletion = true,
        gradedMilestones = listOf(GradedMilestoneDto(12, "Tech Trivia Quiz", maxScore = 10, minScorePct = 80)))

    // ---- organizer monitoring and results

    val dashboard = DashboardDto(
        "Annual Tech Summit",
        DashboardSummary(attendees = 5, active = 3, paused = 1, notStarted = 1, averageProgressPct = 46.0, flaggedAttempts = 2,
            avgPauseCheckMs = 18_000, avgResumeMs = 41_000, countByType = mapOf("EXCELLENCE" to 1, "PARTICIPATION" to 2, "ATTENDANCE" to 2)),
        listOf(
            AttendeeRowDto(7, "John Doe", ParticipationState.ACTIVE, 100, CertificateType.EXCELLENCE),
            AttendeeRowDto(8, "Alex Reyes", ParticipationState.PAUSED, 70, CertificateType.PARTICIPATION),
            AttendeeRowDto(9, "Paolo Rivera", ParticipationState.ACTIVE, 50, CertificateType.PARTICIPATION),
            AttendeeRowDto(10, "Nina Lim", ParticipationState.ACTIVE, 20, CertificateType.ATTENDANCE),
            AttendeeRowDto(11, "Grace Ong", ParticipationState.NOT_STARTED, 0, CertificateType.ATTENDANCE),
        ),
    )
    val attendeeProgress = dashboard.attendees.map {
        AttendeeProgressDto(it.registrationId, it.attendeeName, it.attendeeName.substringBefore(' ').lowercase() + "@eventqr.test",
            it.status, it.progressPct)
    }
    val timeline = listOf(
        TimelineItemDto(minutes(-120), "ENTRY", "Checked in", "Main entrance"),
        TimelineItemDto(minutes(-95), "COMPLETION", "Attend opening keynote", "+20%"),
        TimelineItemDto(minutes(-60), "PAUSE", "Paused", "Requested by attendee"),
        TimelineItemDto(minutes(-58), "CHECK", "Pause checked", "Marshal Maria Santos, took 6 s"),
        TimelineItemDto(minutes(-50), "FLAG", "Locked milestone attempt", "Tech Trivia Quiz while paused"),
        TimelineItemDto(minutes(-36), "RESUME", "Resumed", "Marshal Maria Santos, paused 24 min, took 41 s"),
    )
    val history = PauseHistoryDto(
        entries = listOf(
            LogEntryDto(5, EntryType.RESUME, LogResult.ACCEPTED, 8, "Alex Reyes", 2, "Maria Santos", "Maria Santos", null, 41_000, minutes(-36)),
            LogEntryDto(4, EntryType.WRONG_CODE, LogResult.REJECTED, 8, "Alex Reyes", 2, "Maria Santos", "Maria Santos", null, null, minutes(-38)),
            LogEntryDto(3, EntryType.LOCKED_ATTEMPT, LogResult.FLAGGED, 8, "Alex Reyes", null, null, "Alex Reyes", "Tech Trivia Quiz", null, minutes(-50)),
            LogEntryDto(2, EntryType.PAUSE_CHECKED, LogResult.ACCEPTED, 8, "Alex Reyes", 2, "Maria Santos", "Maria Santos", null, 6_000, minutes(-58)),
            LogEntryDto(1, EntryType.PAUSE, LogResult.ACCEPTED, 8, "Alex Reyes", null, null, "Alex Reyes", null, null, minutes(-60)),
        ),
        total = 5, page = 0, size = 20,
        totals = listOf(AttendeeTotalDto(8, "Alex Reyes", totalPausedSec = 1440, pauses = 1, flaggedAttempts = 1, notResumed = false)),
        marshals = listOf(Person(2, "Maria Santos")),
        attendees = listOf(Person(8, "Alex Reyes")),
    )
    val eligibility = PreviewDto(
        milestonesEnabled = true, eventEnded = true, eventEndsAt = hours(-27), finalized = false,
        counts = mapOf("EXCELLENCE" to 1, "PARTICIPATION" to 3, "ATTENDANCE" to 1),
        attendees = listOf(
            ProposalDto(19, 19, "John Doe", CertificateType.EXCELLENCE, 100, 100, "All milestones done and every minimum score met"),
            ProposalDto(20, 20, "Alex Reyes", CertificateType.PARTICIPATION, 70, null, "At least 40% progress"),
            ProposalDto(23, 24, "Carl Uy", CertificateType.PARTICIPATION, 30, null, "At least one milestone", pausedNotResumed = true),
            ProposalDto(22, 23, "Nina Lim", CertificateType.ATTENDANCE, 0, null, "Attended only"),
        ),
    )
    val baseline = BaselineDto("Paper checklist", "Organizer judgement", 90, "Interviewed the organizer after the event.", hours(-2))
    val samples = SamplesDto(
        eventEnded = true, attendedCount = 5,
        milestones = milestones.map { MilestoneLine(it.name, it.weightPct) },
        entered = 1,
        samples = listOf(
            SampleDto(1, 22, "Nina Lim", com.eventqr.app.core.network.ManualDto(0, CertificateType.ATTENDANCE)),
            SampleDto(2, 23, "Carl Uy"),
            SampleDto(3, 21, "Paolo Rivera"),
        ),
    )
    val metrics = MetricsDto(
        progressAccuracy = Ratio(2, 3, 66.67, 90.0, met = false),
        certificateAgreement = Ratio(3, 3, 100.0, 95.0, met = true),
        relayPrevention = Ratio(4, 4, 100.0, 95.0, met = true),
        avgPauseCheckMs = 18_000, avgResumeMs = 41_000, sampled = 3, entered = 3, baseline = baseline, generatedAt = now,
    )
    val testAccounts = registrations to listOf(TestAccountDto(8, "Alex Reyes"))
    val results = ResultsDto(
        "OPEN", responses = 9,
        overall = GroupMeans(9, 4.3, 4.1, 4.2, usefulnessMet = true, easeOfUseMet = true, met = true),
        groups = mapOf(
            "ORGANIZER" to GroupMeans(1, 4.7, 4.3, 4.5, true, true, true),
            "MARSHAL" to GroupMeans(2, 4.2, 3.8, 4.0, true, false, true),
            "ATTENDEE" to GroupMeans(6, 4.3, 4.2, 4.25, true, true, true),
        ),
    )
}
