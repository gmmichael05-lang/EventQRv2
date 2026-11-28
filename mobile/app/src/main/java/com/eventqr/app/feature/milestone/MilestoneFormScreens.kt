package com.eventqr.app.feature.milestone

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eventqr.app.core.network.MilestoneType
import com.eventqr.app.core.ui.AppCard
import com.eventqr.app.core.ui.AppScaffold
import com.eventqr.app.core.ui.AppTextField
import com.eventqr.app.core.ui.DateTimeField
import com.eventqr.app.core.ui.Eq
import com.eventqr.app.core.ui.Notice
import com.eventqr.app.core.ui.NoticeKind
import com.eventqr.app.core.ui.Page
import com.eventqr.app.core.ui.PrimaryButton
import com.eventqr.app.core.ui.ProblemNotice
import com.eventqr.app.core.ui.SecondaryButton
import com.eventqr.app.core.ui.SectionTitle
import com.eventqr.app.core.ui.typeLabel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MilestoneFormScreen(vm: MilestoneFormViewModel, onQuestions: () -> Unit, onDone: () -> Unit, onBack: () -> Unit) {
    val s by vm.state.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }
    LaunchedEffect(s.done) { if (s.done) onDone() }
    AppScaffold(
        if (vm.editing) "Edit Milestone" else "Add Milestone", onBack,
        bottom = { PrimaryButton("Save Milestone", vm::submit, enabled = !s.loading, busy = s.busy) },
    ) { padding ->
        Page(padding) {
            s.problem?.let {
                ProblemNotice(it)
                if (s.loading) SecondaryButton("Try again", vm::reload)
            }
            if (s.loading) return@Page
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                MilestoneType.entries.forEachIndexed { i, t ->
                    SegmentedButton(
                        selected = s.type == t, onClick = { vm.onType(t) },
                        shape = SegmentedButtonDefaults.itemShape(i, MilestoneType.entries.size),
                    ) { Text(typeLabel(t), maxLines = 1) }
                }
            }
            AppCard {
                AppTextField("Milestone name", s.name, vm::onName, error = s.errors["name"],
                    keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
                AppTextField("Description or instructions (optional)", s.description, vm::onDescription, singleLine = false)
                AppTextField(
                    "Weight", s.weight, vm::onWeight, error = s.errors["weightPct"], suffix = "%",
                    hint = "Remaining after this milestone: ${s.remaining}%",
                    keyboard = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
            AppCard {
                SectionTitle("Time window (optional)")
                Text("Leave empty to keep it open for the whole event.", color = Eq.Muted, style = MaterialTheme.typography.bodySmall)
                DateTimeField("Opens", s.openAt, vm::onOpen)
                DateTimeField("Closes", s.closeAt, vm::onClose, error = s.errors["closeAt"])
                if (s.openAt != null || s.closeAt != null) TextButton(vm::clearWindow) { Text("Clear time window") }
            }
            when (s.type) {
                MilestoneType.QUIZ -> AppCard {
                    SectionTitle("Quiz settings")
                    Row(Modifier.fillMaxWidth().toggleable(s.graded, role = Role.Checkbox, onValueChange = vm::onGraded), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(s.graded, null)
                        Column {
                            Text("Graded", fontWeight = FontWeight.SemiBold)
                            Text("Attendees are scored against the answer key.", color = Eq.Muted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Text("${s.questions.size} question${if (s.questions.size == 1) "" else "s"} · maximum score ${s.maxScore}", color = Eq.Muted)
                    s.errors["questions"]?.let { Notice(it, kind = NoticeKind.ERROR) }
                    SecondaryButton("Edit Questions", onQuestions, icon = Icons.Outlined.FormatListBulleted)
                }
                MilestoneType.OTHER_ACTIVITY -> AppCard {
                    SectionTitle("How it is confirmed")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(s.linkedPurposeId == null, { vm.onLinked(null) }, { Text("Attendee taps Mark Complete") })
                        s.booths.forEach { b ->
                            FilterChip(s.linkedPurposeId == b.scanPurposeId, { vm.onLinked(b.scanPurposeId) }, { Text("Staff scan at ${b.name}") })
                        }
                    }
                    s.errors["linkedScanPurposeId"]?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    if (s.booths.isEmpty()) Text("Add a booth or session under Scan Purposes to confirm by scan.", color = Eq.Muted,
                        style = MaterialTheme.typography.bodySmall)
                }
                MilestoneType.SUBMISSION -> Notice("Attendees upload a PDF, image or document of up to 10 MB.")
            }
            if (vm.editing) SecondaryButton("Delete Milestone", { confirmDelete = true }, danger = true, icon = Icons.Outlined.Delete)
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this milestone?") },
            text = { Text("Its weight is removed from the total. The set returns to Draft until weights total 100%.") },
            confirmButton = { TextButton({ confirmDelete = false; vm.delete() }) { Text("Delete", color = Eq.ErrorInk) } },
            dismissButton = { TextButton({ confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun QuizBuilderScreen(vm: MilestoneFormViewModel, onBack: () -> Unit) {
    val s by vm.state.collectAsStateWithLifecycle()
    AppScaffold(
        "Quiz Builder", onBack,
        bottom = { PrimaryButton("Save Questions", { if (vm.checkQuestions()) onBack() }) },
    ) { padding ->
        Page(padding) {
            Notice("${s.name.ifBlank { "Quiz" }}: ${s.questions.size} question${if (s.questions.size == 1) "" else "s"}. " +
                "Select the correct choice in each question to set the answer key.")
            s.errors["questions"]?.let { Notice(it, kind = NoticeKind.ERROR) }
            s.questions.forEachIndexed { i, q ->
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Question ${i + 1}", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        IconButton({ vm.removeQuestion(i) }) { Icon(Icons.Outlined.Delete, "Delete question ${i + 1}") }
                    }
                    AppTextField("Question", q.text, { vm.onQuestionText(i, it) }, singleLine = false)
                    Text("Choices (select the correct answer)", color = Eq.Muted, style = MaterialTheme.typography.bodySmall)
                    q.choices.forEachIndexed { c, choice ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (q.correct == c) Color(0xFFF0FDF4) else Color.White,
                            border = BorderStroke(1.dp, if (q.correct == c) Color(0xFF86EFAC) else Eq.Border),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(
                                    q.correct == c, { vm.onCorrect(i, c) },
                                    Modifier.semantics { contentDescription = "Choice ${c + 1} is the correct answer" },
                                )
                                AppTextField("Choice ${c + 1}", choice, { vm.onChoice(i, c, it) }, Modifier.weight(1f))
                                if (q.choices.size > 2) IconButton({ vm.removeChoice(i, c) }) { Icon(Icons.Outlined.Delete, "Remove choice ${c + 1}") }
                            }
                        }
                    }
                    if (q.choices.size < 6) TextButton({ vm.addChoice(i) }) { Text("Add choice") }
                    AppTextField("Points", q.points, { vm.onPoints(i, it) }, keyboard = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
            }
            SecondaryButton("Add Question", vm::addQuestion, icon = Icons.Filled.Add)
        }
    }
}
