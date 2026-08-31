package com.uplock.alarm.challenge

import android.annotation.SuppressLint
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.concurrent.Executors

@SuppressLint("UnsafeOptInUsageError")
@Composable
fun QrScannerView(
    modifier: Modifier = Modifier,
    active: Boolean = true,
    onCodeFound: (String) -> Unit,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }
    val decoder = remember { QrFrameDecoder() }
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    AndroidView(factory = { previewView }, modifier = modifier)

    DisposableEffect(lifecycleOwner, active) {
        var disposed = false
        var luminanceBuffer = ByteArray(0)
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val listener = Runnable {
            if (disposed) return@Runnable
            runCatching {
                val cameraProvider = cameraProviderFuture.get()
                cameraProvider.unbindAll()
                if (!active) return@runCatching

                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { useCase ->
                        useCase.setAnalyzer(cameraExecutor) { imageProxy ->
                            try {
                                val requiredSize = imageProxy.width * imageProxy.height
                                if (luminanceBuffer.size != requiredSize) {
                                    luminanceBuffer = ByteArray(requiredSize)
                                }
                                decodeQr(decoder, imageProxy, luminanceBuffer)?.let { code ->
                                    mainExecutor.execute { onCodeFound(code) }
                                }
                            } catch (_: Exception) {
                                mainExecutor.execute { onError("二维码识别异常，请重新对准") }
                            } finally {
                                imageProxy.close()
                            }
                        }
                    }
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analysis
                )
            }.onFailure { onError("相机启动失败，请检查相机权限") }
        }
        cameraProviderFuture.addListener(listener, mainExecutor)

        onDispose {
            disposed = true
            if (cameraProviderFuture.isDone) {
                runCatching { cameraProviderFuture.get().unbindAll() }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { cameraExecutor.shutdown() }
    }
}

private fun decodeQr(decoder: QrFrameDecoder, imageProxy: ImageProxy, output: ByteArray): String? =
    decoder.decode(copyLuminancePlane(imageProxy, output), imageProxy.width, imageProxy.height)

private fun copyLuminancePlane(imageProxy: ImageProxy, output: ByteArray): ByteArray {
    val plane = imageProxy.planes.first()
    val buffer = plane.buffer.duplicate()
    buffer.rewind()
    val width = imageProxy.width
    val height = imageProxy.height

    if (plane.pixelStride == 1 && plane.rowStride == width) {
        buffer.get(output)
        return output
    }

    var destination = 0
    for (row in 0 until height) {
        val rowStart = row * plane.rowStride
        for (column in 0 until width) {
            output[destination++] = buffer.get(rowStart + column * plane.pixelStride)
        }
    }
    return output
}
