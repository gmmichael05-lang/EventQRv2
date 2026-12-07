package com.eventqr.app.preview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.eventqr.app.core.network.ApiResult
import com.eventqr.app.feature.attendee.CertificateScreen
import com.eventqr.app.feature.attendee.CertificateViewModel
import com.eventqr.app.feature.attendee.QrCredentialScreen
import com.eventqr.app.feature.attendee.QrCredentialViewModel
import com.eventqr.app.feature.auth.AuthViewModel
import com.eventqr.app.feature.auth.LoginScreen
import com.eventqr.app.feature.auth.RegisterScreen
import com.eventqr.app.feature.evaluation.FeedbackScreen
import com.eventqr.app.feature.evaluation.FeedbackViewModel
import com.eventqr.app.feature.events.EventDetails
import com.eventqr.app.feature.events.EventDetailsScreen
import com.eventqr.app.feature.events.EventDetailsViewModel
import com.eventqr.app.feature.events.EventListScreen
import com.eventqr.app.feature.events.EventListViewModel
import com.eventqr.app.feature.participation.MilestoneDetailScreen
import com.eventqr.app.feature.participation.MilestoneDetailViewModel
import com.eventqr.app.feature.participation.MyProgressScreen
import com.eventqr.app.feature.participation.MyProgressViewModel
import com.eventqr.app.feature.participation.PausedScreen
import com.eventqr.app.feature.participation.PausedViewModel
import com.eventqr.app.feature.profile.ProfileScreen
import com.eventqr.app.preview.PreviewData as D

// Attendee screens. Open this file and choose Split or Design to see them.

@ScreenPreview
@Composable
fun LoginPreview() = PreviewTheme {
    LoginScreen(remember { AuthViewModel({ ApiResult.NetworkError }, { ApiResult.NetworkError }, {}) }, onRegister = {})
}

@ScreenPreview
@Composable
fun RegisterPreview() = PreviewTheme {
    RegisterScreen(remember { AuthViewModel({ ApiResult.NetworkError }, { ApiResult.NetworkError }, {}) }, onBack = {})
}

@ScreenPreview
@Composable
fun AttendeeEventListPreview() = PreviewTheme {
    val vm = remember { EventListViewModel(ok(D.events)).apply { events.set(D.events) } }
    EventListScreen(vm, D.attendee, onEvent = {}, onCreate = {}, onProfile = {})
}

@ScreenPreview
@Composable
fun AttendeeEventDetailsPreview() = PreviewTheme {
    val details = EventDetails(D.summit)
    val vm = remember { EventDetailsViewModel(ok(details), never).apply { this.details.set(details) } }
    EventDetailsScreen(vm, D.attendee, D.links, onBack = {})
}

@ScreenPreview
@Composable
fun QrCredentialPreview() = PreviewTheme {
    QrCredentialScreen(remember { QrCredentialViewModel(ok(D.qr)).apply { qr.set(D.qr) } }, onBack = {})
}

@ScreenPreview
@Composable
fun MyProgressPreview() = PreviewTheme {
    val vm = remember { MyProgressViewModel(ok(D.progress), { ApiResult.NetworkError }).apply { progress.set(D.progress) } }
    MyProgressScreen(vm, eventEnded = false, onMilestone = {}, onPaused = {}, onBack = {})
}

@ScreenPreview
@Composable
fun QuizMilestonePreview() = PreviewTheme {
    val vm = remember { MilestoneDetailViewModel(ok(D.quiz), { ApiResult.NetworkError }, { ApiResult.NetworkError }) }
    MilestoneDetailScreen(vm, onBack = {})
}

@ScreenPreview
@Composable
fun PausedPreview() = PreviewTheme {
    val data = D.pausedProgress to D.qr
    PausedScreen(remember { PausedViewModel(ok(data)).apply { state.set(data) } }, onBack = {})
}

@ScreenPreview
@Composable
fun CertificatePreview() = PreviewTheme {
    CertificateScreen(remember { CertificateViewModel(ok(D.certificates)).apply { certificate.set(D.certificates) } }, onBack = {})
}

@ScreenPreview
@Composable
fun FeedbackPreview() = PreviewTheme {
    val vm = remember { FeedbackViewModel(ok(D.questionnaire), { ApiResult.NetworkError }).apply { questionnaire.set(D.questionnaire) } }
    FeedbackScreen(vm, onBack = {})
}

@ScreenPreview
@Composable
fun ProfilePreview() = PreviewTheme {
    ProfileScreen(D.attendee, onSignOut = {}, onBack = {})
}
