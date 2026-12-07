package com.eventqr.app.navigation

import com.eventqr.app.feature.events.EventDetails
import com.eventqr.app.core.network.Role
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.eventqr.app.core.AppContainer
import com.eventqr.app.core.LocalContainer
import com.eventqr.app.core.network.ApiResult
import com.eventqr.app.core.network.AssignMarshalRequest
import com.eventqr.app.core.network.LookupRequest
import com.eventqr.app.core.network.SampleRequest
import com.eventqr.app.core.network.TestAccountsRequest
import com.eventqr.app.core.network.UpdateSettingRequest
import com.eventqr.app.core.network.UserDto
import com.eventqr.app.core.network.apiCall
import com.eventqr.app.feature.attendee.CertificateScreen
import com.eventqr.app.feature.attendee.CertificateViewModel
import com.eventqr.app.feature.attendee.QrCredentialScreen
import com.eventqr.app.feature.attendee.QrCredentialViewModel
import com.eventqr.app.feature.auth.AuthViewModel
import com.eventqr.app.feature.auth.LoginScreen
import com.eventqr.app.feature.auth.RegisterScreen
import com.eventqr.app.feature.certificates.CertificateRulesScreen
import com.eventqr.app.feature.certificates.CertificateRulesViewModel
import com.eventqr.app.feature.certificates.EligibilityScreen
import com.eventqr.app.feature.certificates.EligibilityViewModel
import com.eventqr.app.feature.evaluation.EvaluationScreen
import com.eventqr.app.feature.evaluation.EvaluationViewModel
import com.eventqr.app.feature.evaluation.FeedbackScreen
import com.eventqr.app.feature.evaluation.FeedbackViewModel
import com.eventqr.app.feature.evaluation.QuestionnaireResultsScreen
import com.eventqr.app.feature.evaluation.QuestionnaireResultsViewModel
import com.eventqr.app.feature.events.EventDetailsScreen
import com.eventqr.app.feature.events.EventDetailsViewModel
import com.eventqr.app.feature.events.EventLinks
import com.eventqr.app.feature.events.EventListScreen
import com.eventqr.app.feature.events.EventListViewModel
import com.eventqr.app.feature.marshal.MarshalModeScreen
import com.eventqr.app.feature.marshal.MarshalModeViewModel
import com.eventqr.app.feature.milestone.MarshalsScreen
import com.eventqr.app.feature.milestone.MarshalsViewModel
import com.eventqr.app.feature.milestone.MilestoneFormScreen
import com.eventqr.app.feature.milestone.MilestoneFormViewModel
import com.eventqr.app.feature.milestone.MilestoneListScreen
import com.eventqr.app.feature.milestone.MilestoneListViewModel
import com.eventqr.app.feature.milestone.MilestoneSettingsScreen
import com.eventqr.app.feature.milestone.MilestoneSettingsViewModel
import com.eventqr.app.feature.milestone.QuizBuilderScreen
import com.eventqr.app.feature.monitor.AttendeeProgressScreen
import com.eventqr.app.feature.monitor.AttendeeProgressViewModel
import com.eventqr.app.feature.monitor.DashboardScreen
import com.eventqr.app.feature.monitor.DashboardViewModel
import com.eventqr.app.feature.monitor.PauseHistoryScreen
import com.eventqr.app.feature.monitor.PauseHistoryViewModel
import com.eventqr.app.feature.monitor.SecretCodeScreen
import com.eventqr.app.feature.monitor.SecretCodeViewModel
import com.eventqr.app.feature.monitor.TimelineScreen
import com.eventqr.app.feature.monitor.TimelineViewModel
import com.eventqr.app.feature.organizer.EventFormScreen
import com.eventqr.app.feature.organizer.EventFormViewModel
import com.eventqr.app.feature.organizer.RegistrationsScreen
import com.eventqr.app.feature.organizer.RegistrationsViewModel
import com.eventqr.app.feature.organizer.ScanPurposesScreen
import com.eventqr.app.feature.organizer.StaffScreen
import com.eventqr.app.feature.organizer.purposesViewModel
import com.eventqr.app.feature.organizer.staffViewModel
import com.eventqr.app.feature.participation.MilestoneDetailScreen
import com.eventqr.app.feature.participation.MilestoneDetailViewModel
import com.eventqr.app.feature.participation.MyProgressScreen
import com.eventqr.app.feature.participation.MyProgressViewModel
import com.eventqr.app.feature.participation.PausedScreen
import com.eventqr.app.feature.participation.PausedViewModel
import com.eventqr.app.feature.profile.ProfileScreen
import com.eventqr.app.feature.staff.ScanScreen
import com.eventqr.app.feature.staff.ScanViewModel
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

@Composable
inline fun <reified VM : ViewModel> vm(
    owner: ViewModelStoreOwner = checkNotNull(LocalViewModelStoreOwner.current),
    crossinline make: () -> VM,
): VM = viewModel(viewModelStoreOwner = owner, factory = viewModelFactory { initializer { make() } })

private fun NavBackStackEntry.id(): Long = arguments!!.getLong("id")
private fun NavBackStackEntry.long(name: String): Long = arguments!!.getLong(name)
private fun NavBackStackEntry.text(name: String): String = arguments?.getString(name).orEmpty()
private fun NavBackStackEntry.flag(name: String): Boolean = arguments!!.getBoolean(name)

private val idArg = listOf(navArgument("id") { type = NavType.LongType })
private const val FORM = "milestone-form/{id}?mid={mid}"

/** Signing in or out replaces the whole navigation graph, so no screen of another account remains. */
@Composable
fun AppNav() {
    val container = LocalContainer.current
    val session by container.session.session.collectAsStateWithLifecycle()
    val user = session?.user
    key(session?.token) {
        val nav = rememberNavController()
        if (user == null) SignedOut(nav, container) else SignedIn(nav, container, user)
    }
}

@Composable
private fun SignedOut(nav: NavHostController, container: AppContainer) {
    val make = {
        AuthViewModel(
            login = { apiCall { container.api.login(it) } },
            register = { apiCall { container.api.register(it) } },
            onSession = container.session::signIn,
        )
    }
    NavHost(nav, "login") {
        composable("login") { LoginScreen(vm { make() }, onRegister = { nav.navigate("register") }) }
        composable("register") { RegisterScreen(vm { make() }, onBack = { nav.popBackStack() }) }
    }
}

@Composable
private fun SignedIn(nav: NavHostController, container: AppContainer, user: UserDto) {
    val api = container.api
    val ext = container.ext
    val back: () -> Unit = { nav.popBackStack() }
    val toTimeline: (Long, String) -> Unit = { id, name -> nav.navigate("timeline/$id?name=${Uri.encode(name)}") }
    NavHost(nav, "events") {
        composable("events") {
            EventListScreen(
                vm { EventListViewModel { apiCall { api.events() } } }, user,
                onEvent = { nav.navigate("event/$it") },
                onCreate = { nav.navigate("event-form") },
                onProfile = { nav.navigate("profile") },
            )
        }
        composable("profile") { ProfileScreen(user, container.session::signOut, back) }
        composable("event/{id}", idArg) { entry ->
            val id = entry.id()
            EventDetailsScreen(
                vm {
                    EventDetailsViewModel(
                        load = {
                            apiCall {
                                val event = api.event(id)
                                EventDetails(
                                    event,
                                    milestones = if (user.role == Role.ORGANIZER && event.organizerId == user.userId) ext.milestoneSettings(id) else null,
                                    marshal = user.role == Role.STAFF && ext.marshalEvents().any { it.eventId == id },
                                )
                            }
                        },
                        register = { apiCall { api.register(id) } },
                        remove = { apiCall { api.deleteEvent(id) } },
                    )
                }, user,
                EventLinks(
                    edit = { nav.navigate("event-form/$id") },
                    staff = { nav.navigate("staff/$id") },
                    purposes = { nav.navigate("purposes/$id") },
                    registrations = { nav.navigate("registrations/$id") },
                    scan = { nav.navigate("scan/$id") },
                    qr = { nav.navigate("qr/$it") },
                    certificate = { nav.navigate("certificate/$it") },
                    milestoneSettings = { nav.navigate("milestone-settings/$id") },
                    milestones = { nav.navigate("milestones/$id") },
                    marshals = { nav.navigate("marshals/$id") },
                    secretCode = { nav.navigate("secret-code/$id") },
                    certificateRules = { nav.navigate("certificate-rules/$id") },
                    progress = { nav.navigate("attendee-progress/$id") },
                    dashboard = { nav.navigate("dashboard/$id") },
                    pauseHistory = { nav.navigate("pause-history/$id") },
                    eligibility = { nav.navigate("eligibility/$id") },
                    evaluation = { nav.navigate("evaluation/$id") },
                    questionnaireResults = { ended -> nav.navigate("questionnaire-results/$id?ended=$ended") },
                    myProgress = { ended -> nav.navigate("my-progress/$id?ended=$ended") },
                    feedback = { nav.navigate("feedback/$id") },
                    marshalMode = { name -> nav.navigate("marshal/$id?name=${Uri.encode(name)}") },
                ),
                back,
            )
        }

        // ---- base
        composable("event-form") { EventFormScreen(vm { EventFormViewModel(null) { apiCall { api.createEvent(it) } } }, back) }
        composable("event-form/{id}", idArg) { entry ->
            val id = entry.id()
            EventFormScreen(vm { EventFormViewModel({ apiCall { api.event(id) } }) { apiCall { api.updateEvent(id, it) } } }, back)
        }
        composable("staff/{id}", idArg) { entry -> StaffScreen(vm { staffViewModel(api, entry.id()) }, back) }
        composable("purposes/{id}", idArg) { entry -> ScanPurposesScreen(vm { purposesViewModel(api, entry.id()) }, back) }
        composable("registrations/{id}", idArg) { entry -> RegistrationsScreen(vm { val id = entry.id(); RegistrationsViewModel { apiCall { api.registrations(id) } } }, back) }
        composable("scan/{id}", idArg) { entry ->
            val id = entry.id()
            ScanScreen(vm { ScanViewModel({ apiCall { api.purposes(id) } }) { apiCall { api.scan(id, it) } } }, back)
        }
        composable("qr/{id}", idArg) { entry -> QrCredentialScreen(vm { val id = entry.id(); QrCredentialViewModel { apiCall { api.qr(id) } } }, back) }
        composable("certificate/{id}", idArg) { entry -> CertificateScreen(vm { val id = entry.id(); CertificateViewModel { apiCall { api.certificates(id) } } }, back) }

        // ---- Module 1: organizer setup
        composable("milestone-settings/{id}", idArg) { entry ->
            val id = entry.id()
            MilestoneSettingsScreen(
                vm { MilestoneSettingsViewModel({ apiCall { api.event(id) to ext.milestoneSettings(id) } }) { apiCall { ext.setMilestones(id, UpdateSettingRequest(it)) } } },
                onMilestones = { nav.navigate("milestones/$id") }, onBack = back,
            )
        }
        composable("milestones/{id}", idArg) { entry ->
            val id = entry.id()
            MilestoneListScreen(
                vm { MilestoneListViewModel { apiCall { ext.milestones(id) } } },
                onAdd = { nav.navigate("milestone-form/$id") }, onEdit = { nav.navigate("milestone-form/$id?mid=$it") }, onBack = back,
            )
        }
        composable(FORM, listOf(navArgument("id") { type = NavType.LongType }, navArgument("mid") { type = NavType.LongType; defaultValue = -1L })) { entry ->
            val id = entry.id()
            val mid = entry.long("mid").takeIf { it > 0 }
            MilestoneFormScreen(
                vm { formViewModel(container, id, mid) },
                onQuestions = { nav.navigate("quiz-builder") }, onDone = back, onBack = back,
            )
        }
        composable("quiz-builder") { entry ->
            val parent = remember(entry) { nav.getBackStackEntry(FORM) }
            QuizBuilderScreen(vm(parent) { error("The milestone form creates this view model") }, back)
        }
        composable("marshals/{id}", idArg) { entry ->
            val id = entry.id()
            MarshalsScreen(
                vm { MarshalsViewModel({ apiCall { ext.marshals(id) } }, { apiCall { ext.assignMarshal(id, AssignMarshalRequest(it)) } }, { apiCall { ext.removeMarshal(id, it) } }) },
                onStaff = { nav.navigate("staff/$id") }, onBack = back,
            )
        }

        // ---- Module 2 and 4: attendee
        composable("my-progress/{id}?ended={ended}", listOf(navArgument("id") { type = NavType.LongType }, navArgument("ended") { type = NavType.BoolType; defaultValue = false })) { entry ->
            val id = entry.id()
            MyProgressScreen(
                vm { MyProgressViewModel({ apiCall { ext.myProgress(id) } }) { apiCall { ext.pause(id) } } },
                eventEnded = entry.flag("ended"),
                onMilestone = { nav.navigate("milestone/$it") },
                onPaused = { nav.navigate("paused/$id") },
                onBack = back,
            )
        }
        composable("milestone/{id}", idArg) { entry ->
            val id = entry.id()
            MilestoneDetailScreen(
                vm {
                    MilestoneDetailViewModel(
                        load = { apiCall { ext.milestone(id) } },
                        complete = { apiCall { ext.complete(id, it) } },
                        submit = { f ->
                            apiCall { ext.submit(id, MultipartBody.Part.createFormData("file", f.name, f.bytes.toRequestBody(f.mimeType.toMediaType()))) }
                        },
                    )
                },
                back,
            )
        }
        composable("paused/{id}", idArg) { entry ->
            val id = entry.id()
            PausedScreen(vm {
                PausedViewModel {
                    apiCall {
                        val p = ext.myProgress(id)
                        val registration = api.myRegistrations().first { it.event.eventId == id }.registrationId
                        p to api.qr(registration)
                    }
                }
            }, back)
        }

        // ---- Module 4: marshal
        composable("marshal/{id}?name={name}", listOf(navArgument("id") { type = NavType.LongType }, navArgument("name") { type = NavType.StringType; defaultValue = "" })) { entry ->
            val id = entry.id()
            MarshalModeScreen(
                vm {
                    MarshalModeViewModel(
                        lookup = { apiCall { ext.lookup(id, it) } },
                        check = { apiCall { ext.checkPause(id, it) } },
                        resume = { apiCall { ext.resume(id, it) } },
                        exit = { r: LookupRequest -> apiCall { ext.exitWithoutPause(id, r) } },
                        loadRecent = { apiCall { ext.recentActions(id) } },
                        loadCode = { apiCall { ext.currentSecretCode(id) } },
                    )
                },
                eventName = entry.text("name"), onBack = back,
            )
        }

        // ---- monitoring
        composable("attendee-progress/{id}", idArg) { entry ->
            val id = entry.id()
            AttendeeProgressScreen(vm { AttendeeProgressViewModel { s, q, sort -> apiCall { ext.progress(id, s?.name, q.ifBlank { null }, sort) } } }, toTimeline, back)
        }
        composable("dashboard/{id}", idArg) { entry ->
            val id = entry.id()
            DashboardScreen(vm { DashboardViewModel({ apiCall { ext.dashboard(id) } }) { ext.report(id, it) } }, id, toTimeline, back)
        }
        composable("timeline/{id}?name={name}", listOf(navArgument("id") { type = NavType.LongType }, navArgument("name") { type = NavType.StringType; defaultValue = "" })) { entry ->
            val id = entry.id()
            TimelineScreen(vm { TimelineViewModel { apiCall { ext.timeline(id) } } }, entry.text("name"), back)
        }
        composable("pause-history/{id}", idArg) { entry ->
            val id = entry.id()
            PauseHistoryScreen(vm { PauseHistoryViewModel { f -> apiCall { ext.pauseHistory(id, f.type?.name, f.result?.name, f.marshal, f.attendee) } } }, back)
        }
        composable("secret-code/{id}", idArg) { entry ->
            val id = entry.id()
            SecretCodeScreen(vm { SecretCodeViewModel({ apiCall { ext.secretCodeStatus(id) } }, { apiCall { ext.setSecretCode(id, it) } }) { apiCall { ext.generateSecretCode(id) } } }, back)
        }

        // ---- Module 3
        composable("certificate-rules/{id}", idArg) { entry ->
            val id = entry.id()
            CertificateRulesScreen(vm { CertificateRulesViewModel({ apiCall { ext.certificateRules(id) } }) { apiCall { ext.saveCertificateRules(id, it) } } }, back)
        }
        composable("eligibility/{id}", idArg) { entry ->
            val id = entry.id()
            EligibilityScreen(vm {
                EligibilityViewModel({ apiCall { ext.certificatePreview(id) } }, { apiCall { ext.finalizeCertificates(id) } }) { apiCall { ext.retryCertificates(id) } }
            }, back)
        }

        // ---- Module 5
        composable("evaluation/{id}", idArg) { entry ->
            val id = entry.id()
            EvaluationScreen(vm {
                EvaluationViewModel(
                    loadBaseline = { apiCall { ext.baseline(id) }.let { r -> if (r is ApiResult.Ok) ApiResult.Ok(r.value.body()) else r as ApiResult.Problem } },
                    saveBaseline = { apiCall { ext.saveBaseline(id, it) } },
                    loadSamples = { apiCall { ext.samples(id) } },
                    draw = { apiCall { ext.drawSample(id, SampleRequest(it)) } },
                    saveManual = { sample, req -> apiCall { ext.saveManual(id, sample, req) } },
                    loadMetrics = { apiCall { ext.metrics(id) } },
                    loadAccounts = { apiCall { api.registrations(id) to ext.testAccounts(id) } },
                    setAccounts = { ids -> apiCall { ext.setTestAccounts(id, TestAccountsRequest(ids)) } },
                    export = { ext.metricsExport(id, it) },
                )
            }, id, back)
        }
        composable("feedback/{id}", idArg) { entry ->
            val id = entry.id()
            FeedbackScreen(vm { FeedbackViewModel({ apiCall { ext.questionnaire(id) } }) { apiCall { ext.respond(id, it) } } }, back)
        }
        composable("questionnaire-results/{id}?ended={ended}", listOf(navArgument("id") { type = NavType.LongType }, navArgument("ended") { type = NavType.BoolType; defaultValue = false })) { entry ->
            val id = entry.id()
            QuestionnaireResultsScreen(vm { QuestionnaireResultsViewModel({ apiCall { ext.questionnaireResults(id) } }) { apiCall { ext.openQuestionnaire(id) } } },
                entry.flag("ended"), back)
        }
    }
}

private fun formViewModel(container: AppContainer, eventId: Long, milestoneId: Long?) = MilestoneFormViewModel(
    milestoneId = milestoneId,
    load = { apiCall { container.ext.milestones(eventId) } },
    loadBooths = { apiCall { container.api.purposes(eventId) } },
    save = { req ->
        apiCall { if (milestoneId == null) container.ext.createMilestone(eventId, req) else container.ext.updateMilestone(eventId, milestoneId, req) }
    },
    delete = { apiCall { container.ext.deleteMilestone(eventId, milestoneId!!) } },
)
