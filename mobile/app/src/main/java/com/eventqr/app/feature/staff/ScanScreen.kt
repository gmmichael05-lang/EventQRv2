package com.eventqr.app.feature.staff

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eventqr.app.core.qr.QrScannerView
import com.eventqr.app.core.ui.AppCard
import com.eventqr.app.core.ui.AppScaffold
import com.eventqr.app.core.ui.AppTextField
import com.eventqr.app.core.ui.IconLine
import com.eventqr.app.core.ui.LoadedPage
import com.eventqr.app.core.ui.PrimaryButton
import com.eventqr.app.core.ui.ProblemNotice
import com.eventqr.app.core.ui.SecondaryButton
import com.eventqr.app.core.ui.Tone
import com.eventqr.app.core.ui.timeText

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScanScreen(vm: ScanViewModel, onBack: () -> Unit) {
    val purposes by vm.purposes.state.collectAsStateWithLifecycle()
    val ui by vm.uiState.collectAsStateWithLifecycle()
    var typed by rememberSaveable { mutableStateOf("") }
    var askedForCamera by rememberSaveable { mutableStateOf(false) }
    AppScaffold("Scan Attendees", onBack) { padding ->
        LoadedPage(purposes, padding, vm.purposes::refresh) { list ->
            AppCard {
                Text("Scan purpose", fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    list.forEach { p ->
                        FilterChip(ui.purpose?.scanPurposeId == p.scanPurposeId, { vm.choose(p) }, { Text(p.name) })
                    }
                }
            }
            if (ui.showingResult) {
                ui.accepted?.let { s ->
                    AppCard {
                        IconLine(Icons.Outlined.CheckCircle, "Recorded", Tone.GREEN.ink)
                        Text(s.attendeeName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("${s.purposeName} at ${timeText(s.scannedAt)}")
                    }
                }
                ui.rejected?.let { ProblemNotice(it) }
                PrimaryButton("Scan Next", {
                    typed = ""
                    vm.next()
                })
            } else {
                QrScannerView(vm::onCode, askedForCamera, { askedForCamera = true })
                if (ui.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                AppCard {
                    AppTextField("Or type the code", typed, { typed = it })
                    SecondaryButton("Submit Code", { vm.onCode(typed) }, enabled = typed.isNotBlank() && !ui.busy)
                }
            }
        }
    }
}
