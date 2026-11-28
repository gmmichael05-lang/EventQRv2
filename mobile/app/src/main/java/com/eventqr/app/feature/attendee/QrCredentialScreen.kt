package com.eventqr.app.feature.attendee

import com.eventqr.app.core.network.QrDto
import com.eventqr.app.core.network.ApiResult
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.eventqr.app.core.network.ApiService
import com.eventqr.app.core.network.apiCall
import com.eventqr.app.core.qr.QrImage
import com.eventqr.app.core.qr.qrBitmap
import com.eventqr.app.core.ui.AppCard
import com.eventqr.app.core.ui.AppScaffold
import com.eventqr.app.core.ui.Eq
import com.eventqr.app.core.ui.LoadedPage
import com.eventqr.app.core.ui.Loader
import com.eventqr.app.core.ui.PrimaryButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class QrCredentialViewModel(load: suspend () -> ApiResult<QrDto>) : ViewModel() {
    val qr = Loader(viewModelScope, load)

    init {
        qr.refresh()
    }
}

@Composable
fun QrCredentialScreen(vm: QrCredentialViewModel, onBack: () -> Unit) {
    val state by vm.qr.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        val value = state.data?.qrValue
        if (uri != null && value != null) scope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)!!.use { qrBitmap(value, 900).compress(Bitmap.CompressFormat.PNG, 100, it) }
                }.getOrDefault(false)
            }
            snackbar.showSnackbar(if (saved) "QR code saved." else "The QR code could not be saved. Try again.")
        }
    }
    AppScaffold("QR Credential", onBack, snackbar = snackbar) { padding ->
        LoadedPage(state, padding, vm.qr::refresh) { qr ->
            Box(Modifier.size(64.dp).clip(CircleShape).background(Eq.Gradient).align(Alignment.CenterHorizontally), Alignment.Center) {
                Icon(Icons.Filled.Check, null, Modifier.size(32.dp), tint = Color.White)
            }
            Text("Registration Confirmed", Modifier.fillMaxWidth(), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Your QR credential is ready for event access and check-in.", Modifier.fillMaxWidth(), color = Eq.Muted, textAlign = TextAlign.Center)
            AppCard {
                Pair("Attendee", qr.attendeeName).Line()
                HorizontalDivider(color = Eq.Border)
                Pair("Email", qr.email).Line()
                HorizontalDivider(color = Eq.Border)
                Pair("Credential ID", qr.credentialId).Line()
            }
            AppCard(Modifier.align(Alignment.CenterHorizontally)) {
                QrImage(qr.qrValue, Modifier.size(240.dp).align(Alignment.CenterHorizontally))
            }
            Text(qr.eventName, Modifier.fillMaxWidth(), textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold)
            PrimaryButton("Download QR", { save.launch("eventqr-${qr.credentialId}.png") })
        }
    }
}

@Composable
private fun Pair<String, String>.Line() = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
    Text(first, color = Eq.Muted)
    Text(second, Modifier.weight(1f), textAlign = TextAlign.End, fontWeight = FontWeight.SemiBold)
}
