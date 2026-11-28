package com.eventqr.app.feature.participation

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eventqr.app.core.network.MilestoneState
import com.eventqr.app.core.network.MilestoneType
import com.eventqr.app.core.ui.AppCard
import com.eventqr.app.core.ui.AppScaffold
import com.eventqr.app.core.ui.Eq
import com.eventqr.app.core.ui.IconLine
import com.eventqr.app.core.ui.MilestoneStateChip
import com.eventqr.app.core.ui.MilestoneTypeChip
import com.eventqr.app.core.ui.Notice
import com.eventqr.app.core.ui.NoticeKind
import com.eventqr.app.core.ui.Page
import com.eventqr.app.core.ui.PrimaryButton
import com.eventqr.app.core.ui.ProblemNotice
import com.eventqr.app.core.ui.SecondaryButton
import com.eventqr.app.core.ui.timeText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MilestoneDetailScreen(vm: MilestoneDetailViewModel, onBack: () -> Unit) {
    val s by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) scope.launch {
            val picked = withContext(Dispatchers.IO) {
                runCatching {
                    val resolver = context.contentResolver
                    var name = "file"
                    var size = -1L
                    resolver.query(uri, null, null, null, null)?.use { c ->
                        if (c.moveToFirst()) {
                            c.getColumnIndex(OpenableColumns.DISPLAY_NAME).takeIf { it >= 0 }?.let { name = c.getString(it) }
                            c.getColumnIndex(OpenableColumns.SIZE).takeIf { it >= 0 && !c.isNull(it) }?.let { size = c.getLong(it) }
                        }
                    }
                    val sizeError = MilestoneDetailViewModel.fileError(name, if (size >= 0) size else 0)
                    if (sizeError != null) {
                        null to sizeError
                    } else {
                        val bytes = resolver.openInputStream(uri)!!.use { it.readNBytes((MilestoneDetailViewModel.MAX_BYTES + 1).toInt()) }
                        val error = MilestoneDetailViewModel.fileError(name, bytes.size.toLong())
                        if (error != null) null to error
                        else PickedFile(name, resolver.getType(uri) ?: "application/octet-stream", bytes) to null
                    }
                }.getOrElse { null to "The file could not be read. Try another file." }
            }
            vm.pick(picked.first, picked.second)
        }
    }
    val detail = s.detail
    val type = detail?.milestone?.milestoneType
    val title = if (type == MilestoneType.QUIZ) "Quiz" else "Milestone Detail"
    val open = detail?.milestone?.state == MilestoneState.OPEN && !s.locked && s.result == null
    AppScaffold(
        title, onBack,
        bottom = if (s.result != null) { { PrimaryButton("Back to My Progress", onBack) } }
        else if (detail != null && !s.locked && detail.milestone.state != MilestoneState.COMPLETED) {
            {
                when (type) {
                    MilestoneType.QUIZ -> PrimaryButton("Submit Answers", vm::submitAnswers, enabled = open, busy = s.busy)
                    MilestoneType.SUBMISSION -> PrimaryButton("Submit", vm::submitFile, enabled = open && s.file != null, busy = s.busy)
                    else -> if (!detail.milestone.linkedToScan) PrimaryButton("Mark Complete", vm::markComplete, enabled = open, busy = s.busy)
                }
            }
        } else null,
    ) { padding ->
        Page(padding) {
            s.problem?.let {
                ProblemNotice(it)
                if (detail == null) SecondaryButton("Try again", vm::reload)
            }
            if (s.loading) {
                CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
                return@Page
            }
            if (s.locked && detail == null) {
                Notice("Your progress is paused, so milestones are locked until a marshal resumes you.", icon = Icons.Outlined.Lock,
                    kind = NoticeKind.WARN)
                return@Page
            }
            val m = detail?.milestone ?: return@Page
            AppCard {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    MilestoneTypeChip(m.milestoneType)
                    MilestoneStateChip(if (s.locked) MilestoneState.LOCKED else m.state)
                }
                Text(m.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                IconLine(Icons.Outlined.Flag, "Weight: ${m.weightPct}% of total progress")
                IconLine(Icons.Outlined.Schedule, "Opens ${timeText(m.openAt)} · Closes ${timeText(m.closeAt)}")
                m.description?.let { Text(it, color = Eq.Muted) }
            }
            if (s.locked) Notice("Your progress is paused, so this milestone is locked until it resumes.", icon = Icons.Outlined.Lock,
                kind = NoticeKind.WARN)
            s.result?.let { r ->
                AppCard {
                    IconLine(Icons.Outlined.CheckCircle, "Completed", Color(0xFF166534))
                    if (r.score != null) Text("Score: ${r.score} of ${r.maxScore}", fontWeight = FontWeight.SemiBold)
                    Text("Your progress is now ${r.progressPct}%.")
                }
            }
            if (m.state == MilestoneState.COMPLETED && s.result == null) {
                Notice(buildString {
                    append("You completed this milestone")
                    m.completedAt?.let { append(" at ${timeText(it)}") }
                    if (m.score != null) append(". Score: ${m.score} of ${m.maxScore}")
                    append(".")
                })
            } else if (m.state == MilestoneState.UPCOMING) {
                Notice("This milestone opens at ${timeText(m.openAt)}.")
            } else if (m.state == MilestoneState.CLOSED) {
                Notice("This milestone closed at ${timeText(m.closeAt)}.", kind = NoticeKind.WARN)
            }
            if (s.result != null || m.state == MilestoneState.COMPLETED) return@Page
            when (m.milestoneType) {
                MilestoneType.OTHER_ACTIVITY -> AppCard {
                    Text("Confirm completion", fontWeight = FontWeight.SemiBold)
                    Text(
                        if (m.linkedToScan) "This activity is confirmed when staff scan your QR code there."
                        else "Tap Mark Complete after you finish this activity. Your progress updates right away.",
                        color = Eq.Muted,
                    )
                }
                MilestoneType.SUBMISSION -> AppCard {
                    Text("Your submission", fontWeight = FontWeight.SemiBold)
                    Surface(
                        onClick = { picker.launch(arrayOf("application/pdf", "image/jpeg", "image/png", "application/msword",
                            "application/vnd.openxmlformats-officedocument.wordprocessingml.document")) },
                        enabled = open,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Eq.Violet.copy(alpha = 0.5f)),
                        color = Color(0xFFFAF9FF),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            androidx.compose.material3.Icon(Icons.Outlined.UploadFile, null, tint = Eq.Violet)
                            Text(s.file?.name ?: "Choose file", color = Eq.Violet, fontWeight = FontWeight.SemiBold)
                            Text("PDF, image, or document · up to 10 MB", color = Eq.Muted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    s.fileError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
                MilestoneType.QUIZ -> {
                    if (s.showUnanswered && s.unanswered.isNotEmpty()) {
                        Notice("${s.unanswered.size} question${if (s.unanswered.size == 1) " still needs" else "s still need"} an answer.",
                            kind = NoticeKind.ERROR)
                    }
                    detail.questions.forEachIndexed { i, q ->
                        val missing = s.showUnanswered && q.questionId in s.unanswered
                        AppCard {
                            Text("${i + 1}. ${q.questionText}", fontWeight = FontWeight.SemiBold,
                                color = if (missing) MaterialTheme.colorScheme.error else Color.Unspecified)
                            q.choices.forEach { c ->
                                val selected = s.answers[q.questionId] == c
                                Surface(
                                    Modifier.fillMaxWidth().selectable(selected, enabled = open, role = Role.RadioButton) { vm.answer(q.questionId, c) },
                                    RoundedCornerShape(12.dp), if (selected) Color(0xFFF5F3FF) else Color.White,
                                    border = BorderStroke(1.dp, if (selected) Eq.Violet else Eq.Border),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        RadioButton(selected, null)
                                        Text(c, Modifier.padding(end = 12.dp))
                                    }
                                }
                            }
                            if (missing) Text("Please answer this question.", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}
