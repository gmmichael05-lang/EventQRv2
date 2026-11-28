package com.eventqr.app.core.qr

import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.ui.platform.LocalInspectionMode
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.eventqr.app.core.ui.Notice
import com.eventqr.app.core.ui.NoticeKind
import com.eventqr.app.core.ui.SecondaryButton
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

/**
 * Calls [onCode] on the main thread for each frame with a QR code; the caller ignores repeats.
 * [asked] lives in the screen, so a refusal is not asked again after every scan.
 */
@Composable
fun QrScannerView(onCode: (String) -> Unit, asked: Boolean, onAsked: () -> Unit, modifier: Modifier = Modifier) {
    // Android Studio previews have no camera: show where it goes instead.
    if (LocalInspectionMode.current) {
        Box(
            modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp)).background(Color(0xFF1F2937)),
            contentAlignment = Alignment.Center,
        ) { Text("Camera", color = Color.White) }
        return
    }
    val context = LocalContext.current
    var allowed by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed = it }
    LaunchedEffect(Unit) {
        if (!allowed && !asked) {
            onAsked()
            ask.launch(Manifest.permission.CAMERA)
        }
    }

    if (allowed) {
        CameraPreview(onCode, modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp)))
    } else {
        Column(modifier) {
            Notice("The camera is needed to scan. Allow it, or type the code below.", kind = NoticeKind.WARN)
            SecondaryButton("Allow camera", { ask.launch(Manifest.permission.CAMERA) })
        }
    }
}

@Composable
private fun CameraPreview(onCode: (String) -> Unit, modifier: Modifier) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val report by rememberUpdatedState(onCode)
    var failed by remember { mutableStateOf(false) }
    val view = remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }

    DisposableEffect(owner) {
        val worker = Executors.newSingleThreadExecutor()
        val scanner = BarcodeScanning.getClient(BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build())
        val future = ProcessCameraProvider.getInstance(context)
        var disposed = false
        var provider: ProcessCameraProvider? = null
        future.addListener({
            if (disposed) return@addListener
            runCatching {
                val camera = future.get()
                provider = camera
                val preview = Preview.Builder().build().also { it.surfaceProvider = view.surfaceProvider }
                val analysis = ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
                analysis.setAnalyzer(worker) { frame -> read(scanner, frame) { report(it) } }
                val selector = if (camera.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) CameraSelector.DEFAULT_BACK_CAMERA
                else CameraSelector.DEFAULT_FRONT_CAMERA
                camera.unbindAll()
                camera.bindToLifecycle(owner, selector, preview, analysis)
            }.onFailure { failed = true }
        }, ContextCompat.getMainExecutor(context))
        onDispose {
            disposed = true
            provider?.unbindAll()
            scanner.close()
            worker.shutdown()
        }
    }
    if (failed) {
        Notice("The camera could not start. Type the code below.", kind = NoticeKind.WARN)
    } else {
        Box(modifier) { AndroidView({ view }, Modifier.matchParentSize()) }
    }
}

@OptIn(ExperimentalGetImage::class)
private fun read(scanner: BarcodeScanner, frame: ImageProxy, onCode: (String) -> Unit) {
    val image = frame.image
    if (image == null) {
        frame.close()
        return
    }
    scanner.process(InputImage.fromMediaImage(image, frame.imageInfo.rotationDegrees))
        .addOnSuccessListener { codes -> codes.firstNotNullOfOrNull { it.rawValue }?.let(onCode) }
        .addOnCompleteListener { frame.close() }
}
