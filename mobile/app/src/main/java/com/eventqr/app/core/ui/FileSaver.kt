package com.eventqr.app.core.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.eventqr.app.core.network.ApiResult
import com.eventqr.app.core.network.apiCall
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.ResponseBody

/** Downloads a report, then lets the person choose where to save it. */
class FileSaver(val busy: Boolean, val save: (format: String, baseName: String, fetch: suspend (String) -> ResponseBody) -> Unit)

@Composable
fun rememberFileSaver(snackbar: SnackbarHostState): FileSaver {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<ByteArray?>(null) }
    var busy by remember { mutableStateOf(false) }
    val write: (android.net.Uri?) -> Unit = { uri ->
        val bytes = pending
        pending = null
        if (uri != null && bytes != null) scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openOutputStream(uri)!!.use { it.write(bytes) } }.isSuccess
            }
            snackbar.showSnackbar(if (ok) "Report saved." else "The report could not be saved. Try again.")
        }
    }
    val csv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv"), write)
    val pdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf"), write)
    return FileSaver(busy) { format, baseName, fetch ->
        if (!busy) {
            busy = true
            scope.launch {
                val result = apiCall { withContext(Dispatchers.IO) { fetch(format).use { it.bytes() } } }
                busy = false
                when (result) {
                    is ApiResult.Ok -> {
                        pending = result.value
                        if (format == "pdf") pdf.launch("$baseName.pdf") else csv.launch("$baseName.csv")
                    }
                    is ApiResult.Problem -> snackbar.showSnackbar("${result.message} ${result.nextStep}")
                }
            }
        }
    }
}
