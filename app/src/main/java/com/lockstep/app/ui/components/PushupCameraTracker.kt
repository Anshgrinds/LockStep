package com.lockstep.app.ui.components

import android.view.ViewGroup
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.PoseLandmark
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import com.lockstep.app.ui.theme.AmberPrimary
import com.lockstep.app.ui.theme.CrimsonAlert
import com.lockstep.app.ui.theme.EmeraldSuccess
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.atan2

@Composable
fun PushupCameraPreview(
    onRepDetected: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val poseDetector = remember {
        PoseDetection.getClient(
            PoseDetectorOptions.Builder()
                .setDetectorMode(PoseDetectorOptions.STREAM_MODE)
                .build()
        )
    }

    var poseStatus by remember { mutableStateOf("Step back: show full body in plank") }
    var isGoodForm by remember { mutableStateOf(false) }
    var isDownState by remember { mutableStateOf(false) }

    val analyzerState = remember { FullBodyPushupAnalyzer() }

    DisposableEffect(Unit) {
        onDispose {
            executor.shutdown()
            poseDetector.close()
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    scaleType = PreviewView.ScaleType.FILL_CENTER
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
                            poseDetector.process(inputImage)
                                .addOnSuccessListener { pose ->
                                    val result = analyzerState.processPose(pose)
                                    poseStatus = result.statusText
                                    isGoodForm = result.validPlank
                                    isDownState = result.isDown
                                    if (result.repCompleted) {
                                        onRepDetected()
                                    }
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
                            CameraSelector.DEFAULT_FRONT_CAMERA,
                            preview,
                            analysis
                        )
                    }
                }, ContextCompat.getMainExecutor(context))

                previewView
            }
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(10.dp)
                .background(
                    color = Color.Black.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(10.dp)
                )
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = poseStatus,
                style = MaterialTheme.typography.labelMedium,
                color = when {
                    isDownState -> EmeraldSuccess
                    isGoodForm -> AmberPrimary
                    else -> CrimsonAlert
                }
            )
        }
    }
}

private data class PoseFrameResult(
    val statusText: String,
    val validPlank: Boolean,
    val isDown: Boolean,
    val repCompleted: Boolean
)

/**
 * Strict full-body push-up detector:
 * Requires shoulder, elbow, wrist, hip, and knee/ankle to all be visible in a rigid horizontal plank.
 * Rejects head-bobbing, standing, or sitting.
 */
private class FullBodyPushupAnalyzer {
    private var isDown = false
    private var lastRepTimeMs = 0L

    fun processPose(pose: Pose): PoseFrameResult {
        val leftSide = extractSide(
            pose = pose,
            shoulderType = PoseLandmark.LEFT_SHOULDER,
            elbowType = PoseLandmark.LEFT_ELBOW,
            wristType = PoseLandmark.LEFT_WRIST,
            hipType = PoseLandmark.LEFT_HIP,
            kneeType = PoseLandmark.LEFT_KNEE,
            ankleType = PoseLandmark.LEFT_ANKLE
        )
        val rightSide = extractSide(
            pose = pose,
            shoulderType = PoseLandmark.RIGHT_SHOULDER,
            elbowType = PoseLandmark.RIGHT_ELBOW,
            wristType = PoseLandmark.RIGHT_WRIST,
            hipType = PoseLandmark.RIGHT_HIP,
            kneeType = PoseLandmark.RIGHT_KNEE,
            ankleType = PoseLandmark.RIGHT_ANKLE
        )

        val side = listOfNotNull(leftSide, rightSide).maxByOrNull { it.minConfidence }
            ?: run {
                isDown = false
                return PoseFrameResult(
                    statusText = "STEP BACK — SHOW FULL BODY (ARMS, HIPS, LEGS)",
                    validPlank = false,
                    isDown = false,
                    repCompleted = false
                )
            }

        // 1. Verify horizontal/plank body orientation (not standing/sitting upright)
        val dxTorso = abs(side.shoulder.position.x - side.hip.position.x)
        val dyTorso = abs(side.shoulder.position.y - side.hip.position.y)
        if (dxTorso < dyTorso * 0.75f) {
            isDown = false
            return PoseFrameResult(
                statusText = "GET INTO HORIZONTAL PLANK POSITION",
                validPlank = false,
                isDown = false,
                repCompleted = false
            )
        }

        // 2. Verify rigid plank alignment (Shoulder -> Hip -> Knee/Ankle >= 145°)
        val plankAngle = computeAngle(side.shoulder, side.hip, side.lowerLeg)
        if (plankAngle < 145.0) {
            isDown = false
            return PoseFrameResult(
                statusText = "STRAIGHTEN BACK & HIPS (${plankAngle.toInt()}°)",
                validPlank = false,
                isDown = false,
                repCompleted = false
            )
        }

        // 3. Verify hands are supporting body below shoulders (wrist Y > shoulder Y in image coords)
        if (side.wrist.position.y <= side.shoulder.position.y) {
            isDown = false
            return PoseFrameResult(
                statusText = "KEEP HANDS ON FLOOR BELOW SHOULDERS",
                validPlank = false,
                isDown = false,
                repCompleted = false
            )
        }

        // 4. Track elbow bend angle (Shoulder -> Elbow -> Wrist)
        val elbowAngle = computeAngle(side.shoulder, side.elbow, side.wrist)
        val now = System.currentTimeMillis()

        if (!isDown && elbowAngle < 100.0) {
            isDown = true
            return PoseFrameResult(
                statusText = "DOWN (${elbowAngle.toInt()}°) — PUSH UP!",
                validPlank = true,
                isDown = true,
                repCompleted = false
            )
        }

        if (isDown && elbowAngle > 150.0 && now - lastRepTimeMs > 600L) {
            isDown = false
            lastRepTimeMs = now
            return PoseFrameResult(
                statusText = "REP COUNTED!",
                validPlank = true,
                isDown = false,
                repCompleted = true
            )
        }

        val label = if (isDown) {
            "DOWN (${elbowAngle.toInt()}°) — EXTEND ARMS"
        } else {
            "PLANK LOCKED (${elbowAngle.toInt()}°) — GO DOWN"
        }
        return PoseFrameResult(
            statusText = label,
            validPlank = true,
            isDown = isDown,
            repCompleted = false
        )
    }

    private data class BodySide(
        val shoulder: PoseLandmark,
        val elbow: PoseLandmark,
        val wrist: PoseLandmark,
        val hip: PoseLandmark,
        val lowerLeg: PoseLandmark,
        val minConfidence: Float
    )

    private fun extractSide(
        pose: Pose,
        shoulderType: Int,
        elbowType: Int,
        wristType: Int,
        hipType: Int,
        kneeType: Int,
        ankleType: Int
    ): BodySide? {
        val shoulder = pose.getPoseLandmark(shoulderType) ?: return null
        val elbow = pose.getPoseLandmark(elbowType) ?: return null
        val wrist = pose.getPoseLandmark(wristType) ?: return null
        val hip = pose.getPoseLandmark(hipType) ?: return null
        val knee = pose.getPoseLandmark(kneeType)
        val ankle = pose.getPoseLandmark(ankleType)

        val lowerLeg = listOfNotNull(ankle, knee)
            .filter { it.inFrameLikelihood >= 0.5f }
            .maxByOrNull { it.inFrameLikelihood } ?: return null

        val landmarks = listOf(shoulder, elbow, wrist, hip, lowerLeg)
        val minConf = landmarks.minOf { it.inFrameLikelihood }
        if (minConf < 0.55f) return null

        return BodySide(shoulder, elbow, wrist, hip, lowerLeg, minConf)
    }

    private fun computeAngle(a: PoseLandmark, b: PoseLandmark, c: PoseLandmark): Double {
        val radians = atan2(
            (c.position.y - b.position.y).toDouble(),
            (c.position.x - b.position.x).toDouble()
        ) - atan2(
            (a.position.y - b.position.y).toDouble(),
            (a.position.x - b.position.x).toDouble()
        )
        var degrees = abs(Math.toDegrees(radians))
        if (degrees > 180.0) degrees = 360.0 - degrees
        return degrees
    }
}
