package com.example.ui.components

import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.tracking.CalibrationTarget
import com.example.tracking.KeychainAnalyzer
import com.example.tracking.KeychainTrackingState
import com.example.ui.theme.IceCyan
import com.example.ui.theme.KeyBlackEdge
import com.example.ui.theme.KeyGreen
import com.example.ui.theme.KeyPink
import com.example.ui.theme.KeyWhite
import com.example.ui.theme.QuestGlassBorder
import com.example.ui.theme.QuestGlassDark
import com.example.ui.theme.QuestTextPrimary
import java.util.concurrent.Executors

/**
 * Binds CameraX rear camera PreviewView + KeychainAnalyzer in one reusable composable
 * and draws the live 4-key axis overlay and press occlusion rings on top.
 */
@Composable
fun CameraTrackerView(
    analyzer: KeychainAnalyzer,
    trackingState: KeychainTrackingState,
    isCameraGranted: Boolean,
    calibrationTarget: CalibrationTarget = CalibrationTarget.NONE,
    onTapCalibrate: ((nx: Float, ny: Float) -> Unit)? = null,
    showCompactBadge: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose { executor.shutdown() }
    }

    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(Color(0xFF0B1120))
            .border(
                width = if (calibrationTarget != CalibrationTarget.NONE) 2.dp else 1.dp,
                color = when (calibrationTarget) {
                    CalibrationTarget.GREEN -> KeyGreen
                    CalibrationTarget.PINK -> KeyPink
                    CalibrationTarget.NONE -> QuestGlassBorder
                },
                shape = shape
            )
            .semantics { contentDescription = "Предпросмотр камеры с оверлеем трекинга брелока" }
            .pointerInput(calibrationTarget, onTapCalibrate) {
                if (calibrationTarget != CalibrationTarget.NONE && onTapCalibrate != null) {
                    detectTapGestures { offset ->
                        val nx = (offset.x / size.width).coerceIn(0f, 1f)
                        val ny = (offset.y / size.height).coerceIn(0f, 1f)
                        onTapCalibrate(nx, ny)
                    }
                }
            }
    ) {
        if (isCameraGranted) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val previewView = PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    }
                    val providerFuture = ProcessCameraProvider.getInstance(ctx)
                    providerFuture.addListener({
                        runCatching {
                            val provider = providerFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            val resSelector = ResolutionSelector.Builder()
                                .setResolutionStrategy(
                                    ResolutionStrategy(
                                        Size(320, 240),
                                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                                    )
                                ).build()
                            val imageAnalysis = ImageAnalysis.Builder()
                                .setResolutionSelector(resSelector)
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                                .also { it.setAnalyzer(executor, analyzer) }

                            provider.unbindAll()
                            provider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                imageAnalysis
                            )
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                    previewView
                }
            )
        }

        // Live Optical Tracking Overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            if (trackingState.isKeychainLocked) {
                val pW = Offset(trackingState.white.x * w, trackingState.white.y * h)
                val pB = Offset(trackingState.black.x * w, trackingState.black.y * h)
                val pP = Offset(trackingState.pink.x * w, trackingState.pink.y * h)
                val pG = Offset(trackingState.green.x * w, trackingState.green.y * h)

                // Keychain axis line
                drawLine(
                    color = if (trackingState.black.isDown) IceCyan else Color.White.copy(alpha = 0.65f),
                    start = pW,
                    end = pG,
                    strokeWidth = if (trackingState.black.isDown) 4f else 2.2f,
                    cap = StrokeCap.Round
                )

                val points = listOf(
                    Triple(pW, KeyWhite, trackingState.white),
                    Triple(pB, KeyBlackEdge, trackingState.black),
                    Triple(pP, KeyPink, trackingState.pink),
                    Triple(pG, KeyGreen, trackingState.green)
                )
                points.forEach { (pt, color, kp) ->
                    val baseR = if (kp.isDown) 16f else 11f
                    drawCircle(
                        color = color.copy(alpha = if (kp.isDown) 0.40f else 0.18f),
                        radius = baseR * 1.45f,
                        center = pt
                    )
                    drawCircle(
                        color = if (kp.isDown) IceCyan else color,
                        radius = baseR,
                        center = pt,
                        style = Stroke(width = if (kp.isDown) 3.5f else 2.2f)
                    )
                    drawCircle(
                        color = if (kp.isDown) Color.White else color,
                        radius = 4f,
                        center = pt
                    )
                }
            } else if (isCameraGranted && calibrationTarget == CalibrationTarget.NONE) {
                // Subtle search guide reticle
                val cx = w * 0.5f
                val cy = h * 0.55f
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.35f),
                    topLeft = Offset(cx - w * 0.28f, cy - h * 0.12f),
                    size = androidx.compose.ui.geometry.Size(w * 0.56f, h * 0.24f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(14f),
                    style = Stroke(width = 1.8f)
                )
            }

            if (calibrationTarget != CalibrationTarget.NONE) {
                val c = if (calibrationTarget == CalibrationTarget.GREEN) KeyGreen else KeyPink
                val cx = w * 0.5f
                val cy = h * 0.5f
                drawLine(c.copy(alpha = 0.65f), Offset(cx - 18f, cy), Offset(cx + 18f, cy), strokeWidth = 2f)
                drawLine(c.copy(alpha = 0.65f), Offset(cx, cy - 18f), Offset(cx, cy + 18f), strokeWidth = 2f)
            }
        }

        if (showCompactBadge) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .background(QuestGlassDark, RoundedCornerShape(50))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(
                            color = when {
                                !isCameraGranted -> Color(0xFF94A3B8)
                                trackingState.isKeychainLocked -> KeyGreen
                                else -> Color(0xFFF59E0B)
                            },
                            shape = CircleShape
                        )
                )
                Text(
                    text = when {
                        !isCameraGranted -> "Нет камеры"
                        trackingState.isKeychainLocked -> " ${trackingState.fps} FPS"
                        else -> " Поиск…"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = QuestTextPrimary
                )
            }
        }
    }
}

/**
 * Keeps CameraX ImageAnalysis active even when the visible PiP preview is hidden
 * (for example, inside Stereo VR goggles mode).
 */
@Composable
fun KeychainHeadlessCameraBinder(
    analyzer: KeychainAnalyzer,
    isCameraGranted: Boolean
) {
    if (!isCameraGranted) return
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(lifecycleOwner) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val mainExecutor = ContextCompat.getMainExecutor(context)
        providerFuture.addListener({
            runCatching {
                val provider = providerFuture.get()
                val resSelector = ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            Size(320, 240),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                        )
                    ).build()
                val analysis = ImageAnalysis.Builder()
                    .setResolutionSelector(resSelector)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { it.setAnalyzer(executor, analyzer) }

                provider.unbindAll()
                provider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    analysis
                )
            }
        }, mainExecutor)

        onDispose {
            executor.shutdown()
        }
    }
}
