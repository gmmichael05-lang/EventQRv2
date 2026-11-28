package com.eventqr.app.preview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.eventqr.app.core.network.ApiResult
import com.eventqr.app.feature.events.EventDetails
import com.eventqr.app.feature.events.EventDetailsScreen
import com.eventqr.app.feature.events.EventDetailsViewModel
import com.eventqr.app.feature.marshal.MarshalModeScreen
import com.eventqr.app.feature.marshal.MarshalModeViewModel
import com.eventqr.app.feature.staff.ScanScreen
import com.eventqr.app.feature.staff.ScanViewModel
import com.eventqr.app.preview.PreviewData as D

// Staff and marshal screens. The camera is replaced by a placeholder in previews.

@ScreenPreview
@Composable
fun MarshalEventDetailsPreview() = PreviewTheme {
    val details = EventDetails(D.summit.copy(registrationId = null), marshal = true)
    val vm = remember { EventDetailsViewModel(ok(details), never).apply { this.details.set(details) } }
    EventDetailsScreen(vm, D.marshal, D.links, onBack = {})
}

private fun marshalMode() = MarshalModeViewModel(
    lookup = ok(D.pausedAttendee).let { f -> { _ -> f() } },
    check = { ApiResult.NetworkError },
    resume = { ApiResult.NetworkError },
    exit = { ApiResult.NetworkError },
    loadRecent = ok(D.recent),
    now = { D.now.toEpochMilli() },
).apply { recent.set(D.recent) }

@ScreenPreview
@Composable
fun MarshalModeScanPreview() = PreviewTheme {
    MarshalModeScreen(remember { marshalMode() }, eventName = D.summit.eventName, onBack = {})
}

@ScreenPreview
@Composable
fun MarshalModePausedAttendeePreview() = PreviewTheme {
    // Looking up a code shows the attendee's status, as after a scan.
    MarshalModeScreen(remember { marshalMode().apply { onCode("eventqr:8:preview-only") } }, eventName = D.summit.eventName, onBack = {})
}

@ScreenPreview
@Composable
fun StaffScanPreview() = PreviewTheme {
    ScanScreen(remember { ScanViewModel(ok(D.booths), { ApiResult.NetworkError }).apply { purposes.set(D.booths) } }, onBack = {})
}
