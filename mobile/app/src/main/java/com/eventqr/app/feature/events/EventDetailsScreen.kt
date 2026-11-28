package com.eventqr.app.feature.events

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Poll
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Rule
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.eventqr.app.core.network.ApiResult
import com.eventqr.app.core.network.ApiService
import com.eventqr.app.core.network.EventDto
import com.eventqr.app.core.network.ExtensionApi
import com.eventqr.app.core.network.Phase
import com.eventqr.app.core.network.Role
import com.eventqr.app.core.network.SettingDto
import com.eventqr.app.core.network.UserDto
import com.eventqr.app.core.network.apiCall
import com.eventqr.app.core.ui.ActionRunner
import com.eventqr.app.core.ui.AppCard
import com.eventqr.app.core.ui.AppScaffold
import com.eventqr.app.core.ui.EmptyState
import com.eventqr.app.core.ui.EventCard
import com.eventqr.app.core.ui.HubRow
import com.eventqr.app.core.ui.LoadedPage
import com.eventqr.app.core.ui.Loader
import com.eventqr.app.core.ui.PrimaryButton
import com.eventqr.app.core.ui.ProblemNotice
import com.eventqr.app.core.ui.SecondaryButton
import com.eventqr.app.core.ui.SectionTitle

/** Event plus what the signed-in role needs to build its menu. */
data class EventDetails(val event: EventDto, val milestones: SettingDto? = null, val marshal: Boolean = false)

class EventDetailsViewModel(private val api: ApiService, private val ext: ExtensionApi, private val user: UserDto, private val eventId: Long) : ViewModel() {
    val details = Loader(viewModelScope) {
        apiCall {
            val event = api.event(eventId)
            EventDetails(
                event,
                milestones = if (user.role == Role.ORGANIZER && event.organizerId == user.userId) ext.milestoneSettings(eventId) else null,
                marshal = user.role == Role.STAFF && ext.marshalEvents().any { it.eventId == eventId },
            )
        }
    }
    val action = ActionRunner(viewModelScope)

    fun register() = action.run({ apiCall { api.register(eventId) } }) { details.refresh() }
}

/** Every place Event Details can lead to. */
class EventLinks(
    val edit: () -> Unit,
    val staff: () -> Unit,
    val purposes: () -> Unit,
    val registrations: () -> Unit,
    val scan: () -> Unit,
    val qr: (Long) -> Unit,
    val certificate: (Long) -> Unit,
    val milestoneSettings: () -> Unit,
    val milestones: () -> Unit,
    val marshals: () -> Unit,
    val secretCode: () -> Unit,
    val certificateRules: () -> Unit,
    val progress: () -> Unit,
    val dashboard: () -> Unit,
    val pauseHistory: () -> Unit,
    val eligibility: () -> Unit,
    val evaluation: () -> Unit,
    val questionnaireResults: (ended: Boolean) -> Unit,
    val myProgress: (ended: Boolean) -> Unit,
    val feedback: () -> Unit,
    val marshalMode: (eventName: String) -> Unit,
)

@Composable
fun EventDetailsScreen(vm: EventDetailsViewModel, user: UserDto, links: EventLinks, onBack: () -> Unit) {
    val state by vm.details.state.collectAsStateWithLifecycle()
    val busy by vm.action.busy.collectAsStateWithLifecycle()
    val problem by vm.action.problem.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        vm.details.refresh()
        onPauseOrDispose { }
    }
    AppScaffold("Event", onBack) { padding ->
        LoadedPage(state, padding, vm.details::refresh) { d ->
            val e = d.event
            val ended = e.phase == Phase.ENDED
            EventCard(e) { PhaseChip(e.phase) }
            problem?.let { ProblemNotice(it) }
            e.description?.let { AppCard { Text(it) } }
            when (user.role) {
                Role.ATTENDEE -> {
                    val registration = e.registrationId
                    when {
                        registration == null && !ended -> PrimaryButton("Register", vm::register, busy = busy)
                        registration == null -> EmptyState("You did not register for this event.")
                        else -> {
                            if (!ended) PrimaryButton("My QR Code", { links.qr(registration) })
                            HubRow(Icons.Outlined.TrendingUp, "My Progress", "Milestones, progress and pause") { links.myProgress(ended) }
                            if (ended) {
                                HubRow(Icons.Outlined.WorkspacePremium, "My Certificate") { links.certificate(registration) }
                                HubRow(Icons.Outlined.Poll, "Event Feedback", "Rate the milestone feature") { links.feedback() }
                            }
                        }
                    }
                }
                Role.STAFF -> {
                    PrimaryButton("Scan Attendees", links.scan, enabled = !ended)
                    if (d.marshal) {
                        HubRow(Icons.Outlined.Security, "Marshal Mode", "Check pauses and resume attendees at the exit") { links.marshalMode(e.eventName) }
                        if (ended) HubRow(Icons.Outlined.Poll, "Event Feedback", "Rate the milestone feature") { links.feedback() }
                    }
                }
                Role.ORGANIZER -> if (e.organizerId == user.userId) {
                    SectionTitle("Event")
                    SecondaryButton("Registrations", links.registrations)
                    SecondaryButton("Staff", links.staff)
                    SecondaryButton("Scan Purposes", links.purposes)
                    SecondaryButton("Edit Event", links.edit, enabled = e.phase == Phase.UPCOMING)
                    SectionTitle("Milestone verification")
                    val m = d.milestones
                    HubRow(Icons.Outlined.Flag, "Milestone Settings", if (m?.milestonesEnabled == true) "Enabled · ${m.totalWeight}% assigned" else "Disabled") { links.milestoneSettings() }
                    if (m?.milestonesEnabled == true) {
                        HubRow(Icons.Outlined.AssignmentTurnedIn, "Milestones", "${m.milestoneCount} milestones · ${m.setStatus.name.lowercase()}") { links.milestones() }
                        HubRow(Icons.Outlined.Badge, "Marshals") { links.marshals() }
                        HubRow(Icons.Outlined.Key, "Event Secret Code") { links.secretCode() }
                        HubRow(Icons.Outlined.Rule, "Certificate Rules") { links.certificateRules() }
                        SectionTitle("Monitoring")
                        HubRow(Icons.Outlined.People, "Attendee Progress") { links.progress() }
                        HubRow(Icons.Outlined.BarChart, "Milestone Dashboard", "Summary, timelines and export") { links.dashboard() }
                        HubRow(Icons.Outlined.History, "Pause History") { links.pauseHistory() }
                        HubRow(Icons.Outlined.WorkspacePremium, "Certificate Eligibility", "Finalize after the event") { links.eligibility() }
                        SectionTitle("Evaluation")
                        HubRow(Icons.Outlined.Insights, "Evaluation", "Baseline, manual verification and metrics") { links.evaluation() }
                        HubRow(Icons.Outlined.Poll, "Questionnaire Results") { links.questionnaireResults(ended) }
                    }
                }
            }
        }
    }
}

