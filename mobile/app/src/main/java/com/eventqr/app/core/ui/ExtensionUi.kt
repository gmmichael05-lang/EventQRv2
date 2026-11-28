package com.eventqr.app.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eventqr.app.core.network.CertificateType
import com.eventqr.app.core.network.MilestoneState
import com.eventqr.app.core.network.MilestoneType
import com.eventqr.app.core.network.ParticipationState

@Composable
fun ParticipationChip(state: ParticipationState) = when (state) {
    ParticipationState.ACTIVE -> StatusChip("Active", Tone.GREEN)
    ParticipationState.PAUSED -> StatusChip("Paused", Tone.AMBER)
    ParticipationState.NOT_STARTED -> StatusChip("Not Started", Tone.GRAY)
}

@Composable
fun MilestoneStateChip(state: MilestoneState) = when (state) {
    MilestoneState.COMPLETED -> StatusChip("Completed", Tone.GREEN)
    MilestoneState.OPEN -> StatusChip("Open", Tone.VIOLET)
    MilestoneState.UPCOMING -> StatusChip("Upcoming", Tone.GRAY)
    MilestoneState.CLOSED -> StatusChip("Closed", Tone.RED)
    MilestoneState.LOCKED -> StatusChip("Locked", Tone.GRAY)
}

@Composable
fun MilestoneTypeChip(type: MilestoneType) = when (type) {
    MilestoneType.SUBMISSION -> StatusChip("Submission", Tone.BLUE)
    MilestoneType.QUIZ -> StatusChip("Quiz", Tone.VIOLET)
    MilestoneType.OTHER_ACTIVITY -> StatusChip("Other Activity", Tone.GREEN)
}

fun typeLabel(type: MilestoneType) = when (type) {
    MilestoneType.SUBMISSION -> "Submission"
    MilestoneType.QUIZ -> "Quiz"
    MilestoneType.OTHER_ACTIVITY -> "Other Activity"
}

fun certificateTone(type: CertificateType) = when (type) {
    CertificateType.EXCELLENCE -> Tone.AMBER
    CertificateType.COMPLETION -> Tone.GREEN
    CertificateType.PARTICIPATION -> Tone.BLUE
    CertificateType.ATTENDANCE -> Tone.GRAY
}

fun certificateLabel(type: CertificateType) = type.name.lowercase().replaceFirstChar { it.uppercase() }

@Composable
fun TypeChip(type: CertificateType, suffix: String = "") = StatusChip(certificateLabel(type) + suffix, certificateTone(type))

/** "28 m", "1 m 05 s", "40 s". */
fun durationText(seconds: Long): String = when {
    seconds >= 3600 -> "${seconds / 3600} h ${(seconds % 3600) / 60} m"
    seconds >= 600 -> "${seconds / 60} m"
    seconds >= 60 -> "${seconds / 60} m %02d s".format(seconds % 60)
    else -> "$seconds s"
}

fun msText(ms: Long?): String = if (ms == null) "No data" else durationText(Math.round(ms / 1000.0))

/** A small number card used on dashboards. */
@Composable
fun StatTile(value: String, label: String, modifier: Modifier = Modifier) = Surface(
    modifier, RoundedCornerShape(12.dp), Eq.Tile,
) {
    Column(Modifier.padding(12.dp)) {
        Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Eq.Indigo)
        Text(label, color = Eq.Muted, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun SectionTitle(text: String) = Text(text, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)

/** A row of the hub on Event Details. */
@Composable
fun HubRow(icon: ImageVector, title: String, subtitle: String? = null, onClick: () -> Unit) = AppCard(onClick = onClick) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFFEDE9FE)), Alignment.Center) {
            Icon(icon, null, Modifier.size(20.dp), tint = Eq.Violet)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            if (subtitle != null) Text(subtitle, color = Eq.Muted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** A choice card with a radio button, used in the export dialogs. */
@Composable
fun ChoiceCard(title: String, subtitle: String, selected: Boolean, onClick: () -> Unit) = Surface(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(12.dp),
    color = if (selected) Color(0xFFF5F3FF) else Color.White,
    border = BorderStroke(1.dp, if (selected) Eq.Violet else Eq.Border),
) {
    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected, onClick)
        Column {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Eq.Muted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun ExportDialog(title: String, description: String, onExport: (String) -> Unit, onDismiss: () -> Unit) {
    var format by rememberSaveable { mutableStateOf("csv") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(description, color = Eq.Muted)
                ChoiceCard("CSV", "For analysis in a spreadsheet.", format == "csv") { format = "csv" }
                ChoiceCard("PDF", "Formatted report for sharing or printing.", format == "pdf") { format = "pdf" }
            }
        },
        confirmButton = { TextButton({ onExport(format) }) { Text("Export") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    )
}

/** "1 response", "3 responses". */
fun plural(count: Number, word: String): String = "$count ${if (count.toLong() == 1L) word else word + "s"}"
