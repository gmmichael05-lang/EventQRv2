package com.eventqr.app.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.eventqr.app.core.network.ApiResult
import com.eventqr.app.core.network.EventDto

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScaffold(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
    bottom: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        containerColor = Eq.Background,
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold) },
                    navigationIcon = {
                        if (onBack != null) {
                            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                        }
                    },
                    actions = actions,
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White),
                )
                HorizontalDivider(color = Eq.Border)
            }
        },
        bottomBar = {
            if (bottom != null) {
                Surface(color = Color.White) {
                    Column(
                        Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        content = bottom,
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
        content = content,
    )
}

/** A scrolling page with the standard spacing. */
@Composable
fun Page(padding: PaddingValues, content: @Composable ColumnScope.() -> Unit) = Column(
    // Make room for the keyboard beyond what the bars already take, so focused fields and buttons stay visible.
    Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()
        .verticalScroll(rememberScrollState()).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    content = content,
)

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, busy: Boolean = false, icon: ImageVector? = null) {
    val active = enabled && !busy
    val focus = LocalFocusManager.current
    Surface(
        // Closing the keyboard keeps field errors and results in view.
        onClick = {
            focus.clearFocus()
            onClick()
        },
        enabled = active,
        modifier = modifier.fillMaxWidth().heightIn(min = 50.dp),
        shape = RoundedCornerShape(12.dp),
        color = Color.Transparent,
    ) {
        Box(
            Modifier.then(if (enabled) Modifier.background(Eq.Gradient) else Modifier.background(Eq.Disabled)).padding(14.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (busy) {
                CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val ink = if (enabled) Color.White else Eq.Muted
                    if (icon != null) {
                        Icon(icon, null, Modifier.size(20.dp), tint = ink)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(text, color = ink, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, danger: Boolean = false, icon: ImageVector? = null) {
    val ink = if (danger) MaterialTheme.colorScheme.error else Eq.Violet
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().heightIn(min = 50.dp),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (enabled) ink else Eq.Disabled),
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(20.dp), tint = if (enabled) ink else Eq.Muted)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, color = if (enabled) ink else Eq.Muted, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun AppCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    val card = CardDefaults.cardColors(containerColor = Color.White)
    val border = BorderStroke(1.dp, Eq.Border)
    val body: @Composable ColumnScope.() -> Unit = {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
    if (onClick == null) {
        Card(modifier.fillMaxWidth(), shape, card, border = border, content = body)
    } else {
        Card(onClick, modifier.fillMaxWidth(), shape = shape, colors = card, border = border, content = body)
    }
}

/** The blue event card at the top of most wireframes. */
@Composable
fun EventCard(name: String, lines: List<Pair<ImageVector?, String>>, modifier: Modifier = Modifier, chip: (@Composable () -> Unit)? = null) {
    Surface(modifier.fillMaxWidth(), RoundedCornerShape(14.dp), Eq.InfoBg, border = BorderStroke(1.dp, Eq.InfoBorder)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name, Modifier.weight(1f), color = Eq.InfoInk, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                chip?.invoke()
            }
            lines.forEach { (icon, text) -> IconLine(icon, text) }
        }
    }
}

@Composable
fun EventCard(event: EventDto, modifier: Modifier = Modifier, chip: (@Composable () -> Unit)? = null) = EventCard(
    event.eventName,
    listOf(Icons.Outlined.CalendarToday to eventTime(event.startsAt, event.endsAt), Icons.Outlined.Place to event.venue),
    modifier,
    chip,
)

@Composable
fun IconLine(icon: ImageVector?, text: String, color: Color = Eq.Muted) = Row(verticalAlignment = Alignment.CenterVertically) {
    if (icon != null) {
        Icon(icon, null, Modifier.size(18.dp), tint = color)
        Spacer(Modifier.width(8.dp))
    }
    Text(text, color = color, style = MaterialTheme.typography.bodyMedium)
}

enum class Tone(val bg: Color, val ink: Color) {
    GREEN(Color(0xFFDCFCE7), Color(0xFF166534)),
    AMBER(Color(0xFFFEF3C7), Color(0xFF92400E)),
    RED(Color(0xFFFEE2E2), Color(0xFF991B1B)),
    BLUE(Color(0xFFDBEAFE), Color(0xFF1E40AF)),
    VIOLET(Color(0xFFEDE9FE), Color(0xFF5B21B6)),
    GRAY(Color(0xFFE5E7EB), Color(0xFF374151)),
}

@Composable
fun StatusChip(text: String, tone: Tone, modifier: Modifier = Modifier) = Text(
    text,
    modifier.clip(RoundedCornerShape(50)).background(tone.bg).padding(horizontal = 10.dp, vertical = 4.dp),
    color = tone.ink,
    style = MaterialTheme.typography.labelMedium,
    fontWeight = FontWeight.SemiBold,
    maxLines = 1,
)

@Composable
fun ProgressBar(percent: Int, modifier: Modifier = Modifier, muted: Boolean = false) = Box(
    modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).background(Eq.Track),
) {
    val fill = if (muted) Modifier.background(Color(0xFF9B93C9)) else Modifier.background(Eq.Gradient)
    Box(Modifier.fillMaxWidth(percent.coerceIn(0, 100) / 100f).height(8.dp).clip(RoundedCornerShape(50)).then(fill))
}

@Composable
fun AppTextField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
    hint: String? = null,
    secret: Boolean = false,
    singleLine: Boolean = true,
    suffix: String? = null,
    enabled: Boolean = true,
    keyboard: KeyboardOptions = KeyboardOptions.Default,
    onDone: KeyboardActions = KeyboardActions.Default,
) {
    var shown by rememberSaveable { mutableStateOf(false) }
    // View models answer a frame later. Typing into their value directly can lose characters, so the
    // field keeps its own text and only takes a value it did not send.
    var typed by remember { mutableStateOf(value) }
    val sent = remember { ArrayDeque<String>() }
    LaunchedEffect(value) {
        val known = sent.lastIndexOf(value)
        if (known >= 0) {
            repeat(known + 1) { sent.removeFirst() }
        } else if (value != typed) {
            typed = value
            sent.clear()
        }
    }
    OutlinedTextField(
        value = typed,
        onValueChange = {
            if (it != typed) {
                typed = it
                sent.addLast(it)
                onChange(it)
            }
        },
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        isError = error != null,
        enabled = enabled,
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 3,
        shape = RoundedCornerShape(12.dp),
        supportingText = (error ?: hint)?.let { { Text(it) } },
        suffix = suffix?.let { { Text(it) } },
        visualTransformation = if (secret && !shown) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon = if (secret) {
            {
                IconButton(onClick = { shown = !shown }) {
                    Icon(if (shown) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, if (shown) "Hide" else "Show")
                }
            }
        } else null,
        keyboardOptions = keyboard,
        keyboardActions = onDone,
    )
}

@Composable
fun Notice(text: String, modifier: Modifier = Modifier, icon: ImageVector = Icons.Outlined.Info, kind: NoticeKind = NoticeKind.INFO) =
    Surface(modifier.fillMaxWidth(), RoundedCornerShape(12.dp), kind.bg, border = BorderStroke(1.dp, kind.border)) {
        Row(Modifier.padding(12.dp)) {
            Icon(icon, null, Modifier.size(20.dp), tint = kind.ink)
            Spacer(Modifier.width(10.dp))
            Text(text, color = kind.ink, style = MaterialTheme.typography.bodyMedium)
        }
    }

enum class NoticeKind(val bg: Color, val border: Color, val ink: Color) {
    INFO(Eq.InfoBg, Eq.InfoBorder, Eq.InfoInk),
    WARN(Eq.WarnBg, Eq.WarnBorder, Eq.WarnInk),
    ERROR(Eq.ErrorBg, Eq.ErrorBorder, Eq.ErrorInk),
}

@Composable
fun ProblemNotice(problem: ApiResult.Problem, modifier: Modifier = Modifier) =
    Notice("${problem.message} ${problem.nextStep}", modifier, Icons.Outlined.ErrorOutline, NoticeKind.ERROR)

@Composable
fun EmptyState(text: String, modifier: Modifier = Modifier) = AppCard(modifier) {
    Text(text, Modifier.fillMaxWidth().padding(vertical = 16.dp), color = Eq.Muted, textAlign = TextAlign.Center)
}

@Composable
fun InitialsAvatar(name: String, modifier: Modifier = Modifier) = Box(
    modifier.size(40.dp).clip(RoundedCornerShape(50)).background(Color(0xFFEDE9FE)),
    contentAlignment = Alignment.Center,
) {
    val initials = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.let { parts ->
        (parts.firstOrNull()?.take(1).orEmpty() + if (parts.size > 1) parts.last().take(1) else "").uppercase()
    }
    Text(initials, color = Eq.Violet, fontWeight = FontWeight.SemiBold)
}

/** Shows loading, an error with Retry, or the data; with a notice when the data was not updated. */
@Composable
fun <T> LoadedPage(state: LoadState<T>, padding: PaddingValues, onRetry: () -> Unit, content: @Composable ColumnScope.(T) -> Unit) {
    val data = state.data
    when {
        data != null -> Page(padding) {
            state.problem?.let {
                Notice("Not updated. ${it.message}", kind = NoticeKind.WARN)
                SecondaryButton("Try again", onRetry)
            }
            content(data)
        }
        state.problem != null -> Page(padding) {
            ProblemNotice(state.problem)
            SecondaryButton("Try again", onRetry)
        }
        else -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
    }
}
