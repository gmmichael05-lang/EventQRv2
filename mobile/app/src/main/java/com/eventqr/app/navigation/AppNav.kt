package com.eventqr.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.eventqr.app.core.network.UserDto
import com.eventqr.app.core.network.apiCall
import com.eventqr.app.feature.attendee.CertificateScreen
import com.eventqr.app.feature.attendee.CertificateViewModel
import com.eventqr.app.feature.attendee.QrCredentialScreen
import com.eventqr.app.feature.attendee.QrCredentialViewModel
import com.eventqr.app.feature.auth.AuthViewModel
import com.eventqr.app.feature.auth.LoginScreen
import com.eventqr.app.feature.auth.RegisterScreen
import com.eventqr.app.feature.events.EventDetailsScreen
import com.eventqr.app.feature.events.EventDetailsViewModel
import com.eventqr.app.feature.events.EventLinks
import com.eventqr.app.feature.events.EventListScreen
import com.eventqr.app.feature.events.EventListViewModel
import com.eventqr.app.feature.organizer.EventFormScreen
import com.eventqr.app.feature.organizer.EventFormViewModel
import com.eventqr.app.feature.organizer.RegistrationsScreen
import com.eventqr.app.feature.organizer.RegistrationsViewModel
import com.eventqr.app.feature.organizer.ScanPurposesScreen
import com.eventqr.app.feature.organizer.StaffScreen
import com.eventqr.app.feature.organizer.purposesViewModel
import com.eventqr.app.feature.organizer.staffViewModel
import com.eventqr.app.feature.profile.ProfileScreen
import com.eventqr.app.feature.staff.ScanScreen
import com.eventqr.app.feature.staff.ScanViewModel

@Composable
inline fun <reified VM : ViewModel> vm(crossinline make: () -> VM): VM =
    viewModel(factory = viewModelFactory { initializer { make() } })

private fun NavBackStackEntry.id(): Long = arguments!!.getLong("id")

private val idArg = listOf(navArgument("id") { type = NavType.LongType })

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
    val back: () -> Unit = { nav.popBackStack() }
    NavHost(nav, "events") {
        composable("events") {
            EventListScreen(
                vm { EventListViewModel(api) }, user,
                onEvent = { nav.navigate("event/$it") },
                onCreate = { nav.navigate("event-form") },
                onProfile = { nav.navigate("profile") },
            )
        }
        composable("profile") { ProfileScreen(user, container.session::signOut, back) }
        composable("event/{id}", idArg) { entry ->
            val id = entry.id()
            EventDetailsScreen(
                vm { EventDetailsViewModel(api, id) }, user,
                EventLinks(
                    edit = { nav.navigate("event-form/$id") },
                    staff = { nav.navigate("staff/$id") },
                    purposes = { nav.navigate("purposes/$id") },
                    registrations = { nav.navigate("registrations/$id") },
                    scan = { nav.navigate("scan/$id") },
                    qr = { nav.navigate("qr/$it") },
                    certificate = { nav.navigate("certificate/$it") },
                ),
                back,
            )
        }
        composable("event-form") {
            EventFormScreen(vm { EventFormViewModel(null) { apiCall { api.createEvent(it) } } }, back)
        }
        composable("event-form/{id}", idArg) { entry ->
            val id = entry.id()
            EventFormScreen(vm { EventFormViewModel({ apiCall { api.event(id) } }) { apiCall { api.updateEvent(id, it) } } }, back)
        }
        composable("staff/{id}", idArg) { entry -> StaffScreen(vm { staffViewModel(api, entry.id()) }, back) }
        composable("purposes/{id}", idArg) { entry -> ScanPurposesScreen(vm { purposesViewModel(api, entry.id()) }, back) }
        composable("registrations/{id}", idArg) { entry -> RegistrationsScreen(vm { RegistrationsViewModel(api, entry.id()) }, back) }
        composable("scan/{id}", idArg) { entry ->
            val id = entry.id()
            ScanScreen(vm { ScanViewModel({ apiCall { api.purposes(id) } }) { apiCall { api.scan(id, it) } } }, back)
        }
        composable("qr/{id}", idArg) { entry -> QrCredentialScreen(vm { QrCredentialViewModel(api, entry.id()) }, back) }
        composable("certificate/{id}", idArg) { entry -> CertificateScreen(vm { CertificateViewModel(api, entry.id()) }, back) }
    }
}
