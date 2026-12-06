package com.lockstep.app.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.lockstep.app.data.model.TaskConfig
import com.lockstep.app.data.model.TaskType
import com.lockstep.app.engine.task.LiveQrTaskVerifier
import com.lockstep.app.engine.task.MockTaskVerifier
import com.lockstep.app.engine.task.TaskChallengeEngine
import com.lockstep.app.ui.theme.EmeraldSuccess
import com.lockstep.app.ui.theme.SlateOutline
import com.lockstep.app.ui.theme.SlateSurface
import java.util.concurrent.Executors

fun formatDuration(totalSeconds: Int): String {
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    return "%02d:%02d".format(mins, secs)
}

@Composable
fun LockStepCard(
    modifier: Modifier = Modifier,
    borderColor: Color = SlateOutline,
    containerColor: Color = SlateSurface,
    tiltDegrees: Float = 2.5f,
    content: @Composable ColumnScope.() -> Unit
) {
    val density = LocalDensity.current.density
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = spring(stiffness = 450f),
        label = "cardScale"
    )
    val rotX by animateFloatAsState(
        targetValue = if (pressed) -tiltDegrees else 0f,
        animationSpec = spring(stiffness = 450f),
        label = "cardRotX"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationX = rotX
                cameraDistance = 14f * density
            }
            .shadow(
                elevation = 14.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = Color.Black,
                spotColor = borderColor.copy(alpha = 0.45f)
            ),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.14f),
                    borderColor.copy(alpha = 0.7f),
                    Color.Black.copy(alpha = 0.5f)
                )
            )
        )
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.04f),
                            Color.Transparent
                        )
                    )
                )
                .padding(16.dp),
            content = content
        )
    }
}

@Composable
fun Orbital3DProgressRing(
    progress: Float,
    accentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 196.dp,
    centerContent: @Composable () -> Unit
) {
    val density = LocalDensity.current.density
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 400),
        label = "ringProgress"
    )
    val infiniteTransition = rememberInfiniteTransition(label = "orbital")
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbitAngle"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size)
    ) {
        // Back 3D tilted orbital halo
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationX = 58f
                    rotationZ = orbitAngle
                    cameraDistance = 12f * density
                }
        ) {
            drawArc(
                color = accentColor.copy(alpha = 0.22f),
                startAngle = 0f,
                sweepAngle = 240f,
                useCenter = false,
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Main 3D recessed dial + glowing progress arc
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
                .graphicsLayer {
                    rotationX = 10f
                    cameraDistance = 16f * density
                }
        ) {
            val strokePx = 12.dp.toPx()
            drawArc(
                color = Color.Black.copy(alpha = 0.45f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx + 4.dp.toPx())
            )
            drawArc(
                color = SlateOutline.copy(alpha = 0.55f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx)
            )
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.65f),
                        accentColor,
                        Color.White.copy(alpha = 0.9f),
                        accentColor
                    )
                ),
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }

        centerContent()
    }
}

@Composable
fun StatusBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = containerColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun HapticButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    hapticsEnabled: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val density = LocalDensity.current.density
    val pressOffset by animateFloatAsState(
        targetValue = if (pressed) 4f else 0f,
        animationSpec = spring(stiffness = 600f),
        label = "btnDepth"
    )

    Box(
        modifier = modifier
            .height(54.dp)
            .graphicsLayer {
                rotationX = if (pressed) -4f else 0f
                cameraDistance = 12f * density
            }
    ) {
        // 3D extruded base lip
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .align(Alignment.BottomCenter),
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF996200)
        ) {}

        Button(
            onClick = {
                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
            enabled = enabled,
            interactionSource = interactionSource,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .graphicsLayer { translationY = pressOffset },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Text(text = text, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun TaskChallengeCard(
    config: TaskConfig,
    useMockVerifier: Boolean,
    onTaskCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    LockStepCard(
        modifier = modifier,
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
    ) {
        StatusBadge(
            text = "VERIFICATION GATE • ${config.taskType.displayName.uppercase()}",
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(12.dp))

        when (config.taskType) {
            TaskType.MATH -> {
                val problems = remember(config) {
                    TaskChallengeEngine.generateMathProblems(config.mathDifficulty)
                }
                var index by remember { mutableIntStateOf(0) }
                var answerText by remember { mutableStateOf("") }
                var errorMsg by remember { mutableStateOf<String?>(null) }

                val current = problems[index]
                Text(
                    text = "Problem ${index + 1} of ${problems.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${current.prompt} = ?",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(12.dp))

                fun submitAnswer() {
                    val parsed = answerText.trim().toIntOrNull()
                    if (parsed == current.expectedAnswer) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        errorMsg = null
                        answerText = ""
                        if (index + 1 >= problems.size) {
                            onTaskCompleted()
                        } else {
                            index++
                        }
                    } else {
                        errorMsg = "Incorrect answer. Stay sharp and try again."
                    }
                }

                OutlinedTextField(
                    value = answerText,
                    onValueChange = { answerText = it },
                    label = { Text("Enter answer") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { submitAnswer() }),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = errorMsg!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Spacer(Modifier.height(12.dp))
                HapticButton(
                    text = if (index + 1 >= problems.size) "Verify & Unlock" else "Next Problem",
                    onClick = ::submitAnswer,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            TaskType.PHRASE -> {
                var input by remember { mutableStateOf("") }
                var mismatch by remember { mutableStateOf(false) }

                Text(
                    text = "Type the exact phrase below (case-sensitive):",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = config.customPhrase,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it
                        mismatch = false
                    },
                    label = { Text("Type phrase") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (mismatch) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Phrase does not match character-for-character.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Spacer(Modifier.height(12.dp))
                HapticButton(
                    text = "Confirm Phrase",
                    onClick = {
                        if (TaskChallengeEngine.isPhraseMatched(input, config.customPhrase)) {
                            onTaskCompleted()
                        } else {
                            mismatch = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            TaskType.SHAKE -> {
                var shakes by remember { mutableIntStateOf(0) }
                val target = config.targetCount.coerceAtLeast(5)

                LaunchedEffect(config) {
                    TaskChallengeEngine.observeShakeCount(context).collect { count ->
                        shakes = count
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (count >= target) {
                            onTaskCompleted()
                        }
                    }
                }

                Text(
                    text = "Shake your phone vigorously",
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "$shakes / $target shakes",
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { (shakes.toFloat() / target).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                )
                if (useMockVerifier) {
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            shakes = target
                            onTaskCompleted()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Mock Complete Shake (Test Mode)")
                    }
                }
            }

            TaskType.PUSHUPS -> {
                var reps by remember { mutableIntStateOf(0) }
                val target = config.targetCount.coerceAtLeast(5)
                var hasCamera by remember {
                    mutableStateOf(
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
                    )
                }
                val cameraLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    hasCamera = granted
                }

                LaunchedEffect(hasCamera) {
                    if (!hasCamera) {
                        cameraLauncher.launch(Manifest.permission.CAMERA)
                    }
                }

                Text(
                    text = "Camera Push-Up Tracker ($target Reps)",
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Prop phone to the side so your full body (arms, hips, legs) is visible in a straight plank.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))

                if (hasCamera) {
                    PushupCameraPreview(
                        onRepDetected = {
                            if (reps < target) {
                                reps++
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (reps >= target) {
                                    onTaskCompleted()
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                } else {
                    HapticButton(
                        text = "Enable Front Camera",
                        onClick = { cameraLauncher.launch(Manifest.permission.CAMERA) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = "$reps / $target reps",
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (reps.toFloat() / target).coerceIn(0f, 1f) },
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                )
                if (useMockVerifier) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            reps = target
                            onTaskCompleted()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Mock Complete Push-Ups (Test Mode)")
                    }
                }
            }

            TaskType.QR_PHOTO -> {
                val verifier = remember(useMockVerifier) {
                    if (useMockVerifier) MockTaskVerifier() else LiveQrTaskVerifier()
                }
                val hasCamera = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED

                var lastScanned by remember { mutableStateOf<String?>(null) }

                Text(
                    text = "Scan Target QR Code",
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Expected code: ${config.expectedQrValue}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))

                if (hasCamera && !useMockVerifier) {
                    QrScannerPreview(
                        onCodeDetected = { raw ->
                            lastScanned = raw
                            if (verifier.verifyQrOrPhotoPayload(raw, config.expectedQrValue)) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onTaskCompleted()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    if (lastScanned != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Scanned: $lastScanned",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EmeraldSuccess
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (useMockVerifier) {
                                "Mock QR/Photo Verifier enabled in Settings."
                            } else {
                                "Camera permission not granted. Enable Camera in Settings > Permissions Health or use Mock Verifier."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    HapticButton(
                        text = if (useMockVerifier) "Verify QR / Photo (Mock)" else "Force Verify (No Camera)",
                        onClick = {
                            if (verifier.verifyQrOrPhotoPayload("MOCK", config.expectedQrValue) || !hasCamera) {
                                onTaskCompleted()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun QrScannerPreview(
    onCodeDetected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val scanner = remember { BarcodeScanning.getClient() }

    DisposableEffect(Unit) {
        onDispose {
            executor.shutdown()
            scanner.close()
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }

                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener({
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }

                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()

                    analysis.setAnalyzer(executor) { imageProxy ->
                        @Suppress("UnsafeOptInUsageError")
                        val mediaImage = imageProxy.image
                        if (mediaImage != null) {
                            val inputImage = InputImage.fromMediaImage(
                                mediaImage,
                                imageProxy.imageInfo.rotationDegrees
                            )
                            scanner.process(inputImage)
                                .addOnSuccessListener { barcodes ->
                                    barcodes.firstOrNull()?.rawValue?.let(onCodeDetected)
                                }
                                .addOnCompleteListener {
                                    imageProxy.close()
                                }
                        } else {
                            imageProxy.close()
                        }
                    }

                    runCatching {
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            analysis
                        )
                    }
                }, ContextCompat.getMainExecutor(context))

                previewView
            }
        )
    }
}
