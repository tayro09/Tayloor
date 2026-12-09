package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.CameraController.COORDINATE_SYSTEM_VIEW_REFERENCED
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.DesignEntity
import com.example.i18n.LocalAppStrings
import com.example.ui.components.AtelierCard
import com.example.ui.studio.GarmentRenderer
import com.example.ui.studio.StudioLayerVisibility
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.NavyDeep
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.PoseLandmark
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import kotlin.math.atan2
import kotlin.math.hypot

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VirtualTryOnScreen(
    designs: List<DesignEntity>,
    initialDesignId: Long?,
    onBack: () -> Unit,
    onSaveTryOnPhoto: (DesignEntity, Bitmap) -> Unit
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    var selectedDesign by remember(designs, initialDesignId) {
        mutableStateOf(designs.firstOrNull { it.id == initialDesignId } ?: designs.firstOrNull())
    }
    var useFrontCamera by remember { mutableStateOf(false) }

    // Auto-computed pose transform + manual fine-tune drag/scale
    var autoCenterX by remember { mutableFloatStateOf(0f) }
    var autoCenterY by remember { mutableFloatStateOf(0f) }
    var autoScale by remember { mutableFloatStateOf(1f) }
    var autoRotationDeg by remember { mutableFloatStateOf(0f) }

    var manualOffsetX by remember { mutableFloatStateOf(0f) }
    var manualOffsetY by remember { mutableFloatStateOf(0f) }
    var manualScaleFactor by remember { mutableFloatStateOf(1f) }
    var viewportSize by remember { mutableStateOf(IntSize(1, 1)) }
    var savedConfirmation by remember { mutableStateOf(false) }

    val garmentOverlayBitmap = remember(selectedDesign) {
        selectedDesign?.let { d ->
            val fromDisk = d.previewImagePath?.let { path ->
                runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
            }
            fromDisk ?: GarmentRenderer.renderDesignBitmap(
                design = d,
                measurement = null,
                strokes = GarmentRenderer.decodeStrokes(d.strokesJson),
                layers = StudioLayerVisibility(mannequin = false),
                includeMannequin = false
            )
        }
    }

    val poseDetector = remember {
        PoseDetection.getClient(
            PoseDetectorOptions.Builder()
                .setDetectorMode(PoseDetectorOptions.STREAM_MODE)
                .build()
        )
    }
    DisposableEffect(Unit) {
        onDispose { poseDetector.close() }
    }

    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(strings.virtualTryOnTitle) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.close)
                }
            },
            actions = {
                IconButton(
                    onClick = { useFrontCamera = !useFrontCamera },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Rounded.Cameraswitch, contentDescription = strings.switchCamera)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(shape = MaterialTheme.shapes.small, color = GoldSoft) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = NavyDeep, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.tryOnDisclaimer,
                        style = MaterialTheme.typography.bodySmall,
                        color = NavyDeep
                    )
                }
            }

            if (designs.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    designs.forEach { d ->
                        FilterChip(
                            selected = selectedDesign?.id == d.id,
                            onClick = {
                                selectedDesign = d
                                savedConfirmation = false
                            },
                            label = { Text(d.title) }
                        )
                    }
                }
            }

            if (!hasCameraPermission) {
                AtelierCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(42.dp))
                        Text(strings.cameraPermissionRequired, style = MaterialTheme.typography.titleMedium)
                        Text(strings.cameraPermissionRationale, style = MaterialTheme.typography.bodySmall)
                        Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                            Text(strings.grantCameraPermission)
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(MaterialTheme.shapes.large)
                        .background(NavyDeep)
                        .onSizeChanged { viewportSize = it }
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                manualOffsetX += dragAmount.x
                                manualOffsetY += dragAmount.y
                            }
                        }
                ) {
                    val cameraController = remember { LifecycleCameraController(context) }

                    DisposableEffect(lifecycleOwner, useFrontCamera) {
                        cameraController.cameraSelector = if (useFrontCamera) {
                            CameraSelector.DEFAULT_FRONT_CAMERA
                        } else {
                            CameraSelector.DEFAULT_BACK_CAMERA
                        }
                        cameraController.bindToLifecycle(lifecycleOwner)
                        val mainExec = ContextCompat.getMainExecutor(context)
                        cameraController.setImageAnalysisAnalyzer(
                            mainExec,
                            MlKitAnalyzer(
                                listOf(poseDetector),
                                COORDINATE_SYSTEM_VIEW_REFERENCED,
                                mainExec
                            ) { result ->
                                val pose = result?.getValue(poseDetector) ?: return@MlKitAnalyzer
                                val lShoulder = pose.getPoseLandmark(PoseLandmark.LEFT_SHOULDER)
                                val rShoulder = pose.getPoseLandmark(PoseLandmark.RIGHT_SHOULDER)
                                val lHip = pose.getPoseLandmark(PoseLandmark.LEFT_HIP)
                                val rHip = pose.getPoseLandmark(PoseLandmark.RIGHT_HIP)
                                if (lShoulder != null && rShoulder != null && lHip != null && rHip != null &&
                                    lShoulder.inFrameLikelihood > 0.4f && rShoulder.inFrameLikelihood > 0.4f
                                ) {
                                    val shoulderCx = (lShoulder.position.x + rShoulder.position.x) / 2f
                                    val shoulderCy = (lShoulder.position.y + rShoulder.position.y) / 2f
                                    val hipCy = (lHip.position.y + rHip.position.y) / 2f
                                    val torsoCx = shoulderCx
                                    val torsoCy = (shoulderCy + hipCy) / 2f
                                    val shoulderWidth = hypot(
                                        (lShoulder.position.x - rShoulder.position.x).toDouble(),
                                        (lShoulder.position.y - rShoulder.position.y).toDouble()
                                    ).toFloat()

                                    autoCenterX = torsoCx - viewportSize.width / 2f
                                    autoCenterY = torsoCy - viewportSize.height / 2f
                                    autoScale = (shoulderWidth / (viewportSize.width * 0.40f)).coerceIn(0.45f, 2.2f)
                                    val angleRad = atan2(
                                        (rShoulder.position.y - lShoulder.position.y).toDouble(),
                                        (rShoulder.position.x - lShoulder.position.x).toDouble()
                                    )
                                    autoRotationDeg = Math.toDegrees(angleRad).toFloat()
                                }
                            }
                        )
                        onDispose { cameraController.clearImageAnalysisAnalyzer() }
                    }

                    AndroidView(
                        factory = { ctx ->
                            PreviewView(ctx).apply {
                                controller = cameraController
                                scaleType = PreviewView.ScaleType.FILL_CENTER
                                previewViewRef = this
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    garmentOverlayBitmap?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = selectedDesign?.title,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .graphicsLayer(
                                    translationX = autoCenterX + manualOffsetX,
                                    translationY = autoCenterY + manualOffsetY,
                                    scaleX = autoScale * manualScaleFactor,
                                    scaleY = autoScale * manualScaleFactor,
                                    rotationZ = autoRotationDeg
                                )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.dragToAdjustHint, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                    Slider(
                        value = manualScaleFactor,
                        onValueChange = { manualScaleFactor = it },
                        valueRange = 0.5f..1.8f,
                        modifier = Modifier.width(140.dp)
                    )
                }

                if (savedConfirmation) {
                    Text(
                        text = "✓ ${strings.saveTryOnToClient}",
                        style = MaterialTheme.typography.labelLarge,
                        color = GoldPrimary
                    )
                }

                Button(
                    onClick = {
                        val design = selectedDesign ?: return@Button
                        val overlay = garmentOverlayBitmap ?: return@Button
                        val baseBitmap = previewViewRef?.bitmap
                            ?: Bitmap.createBitmap(
                                viewportSize.width.coerceAtLeast(480),
                                viewportSize.height.coerceAtLeast(640),
                                Bitmap.Config.ARGB_8888
                            )
                        val composite = baseBitmap.copy(Bitmap.Config.ARGB_8888, true)
                        val canvas = Canvas(composite)
                        val totalScale = autoScale * manualScaleFactor
                        val matrix = Matrix().apply {
                            postTranslate(-overlay.width / 2f, -overlay.height / 2f)
                            postScale(totalScale, totalScale)
                            postRotate(autoRotationDeg)
                            postTranslate(
                                composite.width / 2f + autoCenterX + manualOffsetX,
                                composite.height / 2f + autoCenterY + manualOffsetY
                            )
                        }
                        canvas.drawBitmap(overlay, matrix, null)
                        onSaveTryOnPhoto(design, composite)
                        savedConfirmation = true
                    },
                    enabled = selectedDesign != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("capture_tryon_btn")
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.captureTryOnPhoto)
                }
            }
        }
    }
}
