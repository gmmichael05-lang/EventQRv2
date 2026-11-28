package com.eventqr.app.feature.participation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.eventqr.app.core.network.ApiResult
import com.eventqr.app.core.network.MyProgressDto
import com.eventqr.app.core.network.ParticipationState
import com.eventqr.app.core.network.QrDto
import com.eventqr.app.core.qr.QrImage
import com.eventqr.app.core.ui.AppCard
import com.eventqr.app.core.ui.AppScaffold
import com.eventqr.app.core.ui.Eq
import com.eventqr.app.core.ui.IconLine
import com.eventqr.app.core.ui.LoadedPage
import com.eventqr.app.core.ui.Loader
import com.eventqr.app.core.ui.Notice
import com.eventqr.app.core.ui.PrimaryButton
import com.eventqr.app.core.ui.ProgressBar
import com.eventqr.app.core.ui.SecondaryButton
import com.eventqr.app.core.ui.StatusChip
import com.eventqr.app.core.ui.Tone
import com.eventqr.app.core.ui.timeText

class PausedViewModel(load: suspend () -> ApiResult<Pair<MyProgressDto, QrDto>>) : ViewModel() {
    val state = Loader(viewModelScope, load)
}

/** Shown while paused: the QR code the marshal scans at the exit and to resume. */
@Composable
fun PausedScreen(vm: PausedViewModel, onBack: () -> Unit) {
    val state by vm.state.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        vm.state.refresh()
        onPauseOrDispose { }
    }
    AppScaffold("Paused", onBack) { padding ->
        LoadedPage(state, padding, vm.state::refresh) { (p, qr) ->
            if (p.status != ParticipationState.PAUSED) {
                Notice("You are not paused. Your milestones are open again.", icon = Icons.Outlined.CheckCircle)
                PrimaryButton("Back to My Progress", onBack)
                return@LoadedPage
            }
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFE57373)).padding(24.dp), Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(72.dp).clip(CircleShape).background(Color(0xFFFFEBEE)), Alignment.Center) {
                        Icon(Icons.Filled.Pause, null, Modifier.size(40.dp), tint = Color(0xFFC62828))
                    }
                    StatusChip("PAUSED", Tone.RED)
                }
            }
            Text(p.eventName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            AppCard {
                p.pausedAt?.let { IconLine(Icons.Outlined.Schedule, "Paused at ${timeText(it)}") }
                IconLine(Icons.Outlined.TrendingUp, "Frozen progress ${p.progressPct}%")
                ProgressBar(p.progressPct, muted = true)
                StatusChip("Milestones locked", Tone.AMBER)
            }
            Text("Show this code to a marshal at the exit. When you come back, a marshal scans it again and enters the " +
                "event code to resume you.", color = Eq.Muted, textAlign = TextAlign.Center)
            AppCard(Modifier.align(Alignment.CenterHorizontally)) {
                QrImage(qr.qrValue, Modifier.size(220.dp).align(Alignment.CenterHorizontally))
                Text(qr.credentialId, Modifier.align(Alignment.CenterHorizontally), color = Eq.Muted)
            }
            SecondaryButton("I was resumed: check again", vm.state::refresh)
        }
    }
}
