package com.eventqr.app.feature.attendee

import com.eventqr.app.core.network.CertificateDto
import com.eventqr.app.core.network.ApiResult
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.eventqr.app.core.network.ApiService
import com.eventqr.app.core.network.apiCall
import com.eventqr.app.core.ui.AppScaffold
import com.eventqr.app.core.ui.Eq
import com.eventqr.app.core.ui.LoadedPage
import com.eventqr.app.core.ui.Loader
import com.eventqr.app.core.ui.StatusChip
import com.eventqr.app.core.ui.Tone
import com.eventqr.app.core.ui.dateText

class CertificateViewModel(load: suspend () -> ApiResult<List<CertificateDto>>) : ViewModel() {
    val certificate = Loader(viewModelScope, load)

    init {
        certificate.refresh()
    }
}

@Composable
fun CertificateTypeChip(type: String) = when (type) {
    "EXCELLENCE" -> StatusChip("Excellence", Tone.AMBER)
    "COMPLETION" -> StatusChip("Completion", Tone.GREEN)
    "PARTICIPATION" -> StatusChip("Participation", Tone.BLUE)
    else -> StatusChip("Attendance", Tone.GRAY)
}

@Composable
fun CertificateScreen(vm: CertificateViewModel, onBack: () -> Unit) {
    val state by vm.certificate.state.collectAsStateWithLifecycle()
    AppScaffold("Certificate", onBack) { padding ->
        LoadedPage(state, padding, vm.certificate::refresh) { all ->
            all.forEach { c -> CertificateCard(c) }
        }
    }
}

@Composable
private fun CertificateCard(c: CertificateDto) {
    Surface(Modifier.fillMaxWidth(), RoundedCornerShape(16.dp), Color.White, border = BorderStroke(2.dp, Eq.Violet)) {
        Column(Modifier.padding(24.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
            Icon(Icons.Outlined.WorkspacePremium, null, Modifier.size(56.dp), tint = Eq.Violet)
            Text(
                "Certificate of ${c.certificateType.lowercase().replaceFirstChar { it.uppercase() }}",
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
            )
            CertificateTypeChip(c.certificateType)
            Text("Awarded to", color = Eq.Muted)
            Text(c.attendeeName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text("${c.eventName}\n${c.venue}\n${dateText(c.eventDate)}", textAlign = TextAlign.Center)
            Text("No. ${c.certificateNo}", color = Eq.Muted, style = MaterialTheme.typography.bodySmall)
        }
    }
}
