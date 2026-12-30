package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.CameraController.COORDINATE_SYSTEM_VIEW_REFERENCED
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.ClientEntity
import com.example.data.local.MeasurementEntity
import com.example.domain.CalibrationMode
import com.example.domain.CaptureStep
import com.example.domain.EstimatedBodyMeasurements
import com.example.domain.PoseFeedbackCode
import com.example.domain.PoseFrameMetrics
import com.example.domain.PoseLandmarkSmoother
import com.example.domain.PoseMetricsAccumulator
import com.example.domain.PosePoint
import com.example.domain.PoseQualityAssessment
import com.example.domain.PoseQualityEngine
import com.example.domain.TailorCalculations
import com.example.i18n.LocalAppStrings
import com.example.ui.camera.CaptureChecklistBar
import com.example.ui.camera.CapturedViewThumbnailCard
import com.example.ui.camera.CountdownShutterRing
import com.example.ui.camera.SmartBodyGuideOverlay
import com.example.ui.camera.extractRawPoseMaps
import com.example.ui.camera.feedbackMessageFor
import com.example.ui.components.AtelierCard
import com.example.ui.theme.BurgundyAlert
import com.example.ui.theme.BurgundySoft
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.NavyDeep
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraMeasureScreen(
    clients: List<ClientEntity>,
    activeClientId: Long?,
    onBack: () -> Unit,
    onSelectClient: (Long) -> Unit,
    onSaveMeasurement: (MeasurementEntity) -> Unit
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current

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

    val selectedClient = clients.firstOrNull { it.id == activeClientId } ?: clients.firstOrNull()
    var clientMenuOpen by remember { mutableStateOf(false) }

    var calibrationMode by remember { mutableStateOf(CalibrationMode.KNOWN_HEIGHT) }
    var realHeightInput by remember { mutableStateOf("172") }
    var refPixelSlider by remember { mutableFloatStateOf(180f) }

    // Camera Controls
    var useFrontCamera by remember { mutableStateOf(false) }
    var torchEnabled by remember { mutableStateOf(false) }
    var autoCaptureEnabled by remember { mutableStateOf(true) }
    var zoomRatio by remember { mutableFloatStateOf(1.0f) }
    var viewportSize by remember { mutableStateOf(IntSize(1, 1)) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var shutterFlash by remember { mutableStateOf(false) }

    // Smart Pose Smoothing & Quality State
    val smoother = remember { PoseLandmarkSmoother(alpha = 0.34f, maxJitterFraction = 0.020f) }
    val frontAccumulator = remember { PoseMetricsAccumulator(maxSamples = 8) }
    val sideAccumulator = remember { PoseMetricsAccumulator(maxSamples = 8) }

    var smoothedLandmarks by remember { mutableStateOf<Map<Int, PosePoint>>(emptyMap()) }
    var liveLikelihoods by remember { mutableStateOf<Map<Int, Float>>(emptyMap()) }
    var liveMetrics by remember { mutableStateOf<PoseFrameMetrics?>(null) }
    var liveAssessment by remember {
        mutableStateOf(
            PoseQualityAssessment(
                isFullBodyVisible = false,
                isCentered = false,
                isDistanceGood = false,
                isPostureStraight = false,
                isOrientationCorrect = false,
                isStable = false,
                confidenceScore = 0,
                bodyHeightFraction = 0f,
                shoulderTiltDeg = 0f,
                orientationRatio = 0f,
                feedbackCode = PoseFeedbackCode.SEARCHING,
                isReadyToCapture = false
            )
        )
    }

    // Captured Front & Side snapshots
    var frontMetrics by remember { mutableStateOf<PoseFrameMetrics?>(null) }
    var frontBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var frontQuality by remember { mutableStateOf<Int?>(null) }

    var sideMetrics by remember { mutableStateOf<PoseFrameMetrics?>(null) }
    var sideBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var sideQuality by remember { mutableStateOf<Int?>(null) }

    var captureStep by remember { mutableStateOf(CaptureStep.FRONT) }
    var countdownProgress by remember { mutableFloatStateOf(0f) }
    var countdownSeconds by remember { mutableIntStateOf(3) }
    var countdownActive by remember { mutableStateOf(false) }

    var estimateResult by remember { mutableStateOf<EstimatedBodyMeasurements?>(null) }
    var reviewMeasurement by remember { mutableStateOf<MeasurementEntity?>(null) }

    val flashAlpha by animateFloatAsState(
        targetValue = if (shutterFlash) 0.78f else 0f,
        animationSpec = tween(durationMillis = 120),
        label = "shutter_flash"
    )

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

    val staticPhotoDetector = remember {
        PoseDetection.getClient(
            PoseDetectorOptions.Builder()
                .setDetectorMode(PoseDetectorOptions.SINGLE_IMAGE_MODE)
                .build()
        )
    }
    DisposableEffect(Unit) {
        onDispose { staticPhotoDetector.close() }
    }

    fun performCapture(isFront: Boolean, overrideMetrics: PoseFrameMetrics? = null, overrideBitmap: Bitmap? = null, overrideScore: Int? = null) {
        val acc = if (isFront) frontAccumulator else sideAccumulator
        val chosenMetrics = overrideMetrics ?: acc.averageOrNull() ?: liveMetrics ?: return
        val snappedBitmap = overrideBitmap ?: previewViewRef?.bitmap
        val score = overrideScore ?: liveAssessment.confidenceScore

        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        shutterFlash = true

        if (isFront) {
            frontMetrics = chosenMetrics
            frontBitmap = snappedBitmap
            frontQuality = score
            captureStep = if (sideMetrics == null) CaptureStep.SIDE else CaptureStep.DONE
            frontAccumulator.clear()
        } else {
            sideMetrics = chosenMetrics
            sideBitmap = snappedBitmap
            sideQuality = score
            captureStep = CaptureStep.DONE
            sideAccumulator.clear()
        }
        countdownActive = false
        countdownProgress = 0f
    }

    LaunchedEffect(shutterFlash) {
        if (shutterFlash) {
            delay(130)
            shutterFlash = false
        }
    }

    // Smart Auto-Capture Countdown when pose passes all quality & stability checks
    LaunchedEffect(autoCaptureEnabled, liveAssessment.isReadyToCapture, captureStep) {
        if (autoCaptureEnabled && liveAssessment.isReadyToCapture && captureStep != CaptureStep.DONE) {
            countdownActive = true
            val steps = 18
            val stepDelay = 95L // ~1.7s total steady hold
            for (i in 1..steps) {
                if (!liveAssessment.isReadyToCapture) {
                    countdownActive = false
                    countdownProgress = 0f
                    return@LaunchedEffect
                }
                countdownProgress = i / steps.toFloat()
                countdownSeconds = when {
                    i <= 6 -> 3
                    i <= 12 -> 2
                    else -> 1
                }
                delay(stepDelay)
            }
            performCapture(isFront = captureStep == CaptureStep.FRONT)
        } else {
            countdownActive = false
            countdownProgress = 0f
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                        .copy(Bitmap.Config.ARGB_8888, false)
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                val inputImage = InputImage.fromBitmap(bmp, 0)
                staticPhotoDetector.process(inputImage).addOnSuccessListener { pose ->
                    val (pts, liks) = extractRawPoseMaps(pose)
                    val safeMetrics = PoseQualityEngine.buildMetricsSafely(pts)
                    if (safeMetrics != null) {
                        val isFrontSlot = captureStep != CaptureStep.SIDE || frontMetrics == null
                        val assessment = PoseQualityEngine.assessPoseQuality(
                            landmarks = pts,
                            likelihoods = liks,
                            viewportWidth = bmp.width.toFloat(),
                            viewportHeight = bmp.height.toFloat(),
                            expectSideView = !isFrontSlot,
                            isStable = true
                        )
                        performCapture(
                            isFront = isFrontSlot,
                            overrideMetrics = safeMetrics,
                            overrideBitmap = bmp,
                            overrideScore = assessment.confidenceScore
                        )
                    }
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(strings.cameraMeasureTitle) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.close)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Privacy Notice + Client Quick Selector Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = EmeraldSoft,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.PrivacyTip, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = strings.privacyLocalOnlyNotice,
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldSuccess,
                            maxLines = 2
                        )
                    }
                }

                Box {
                    OutlinedButton(onClick = { clientMenuOpen = true }) {
                        Text(selectedClient?.name ?: strings.selectClient, maxLines = 1)
                    }
                    DropdownMenu(expanded = clientMenuOpen, onDismissRequest = { clientMenuOpen = false }) {
                        clients.forEach { c ->
                            DropdownMenuItem(
                                text = { Text(c.name) },
                                onClick = {
                                    onSelectClient(c.id)
                                    clientMenuOpen = false
                                }
                            )
                        }
                    }
                }
            }

            // Step Switcher: Front vs Side
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = captureStep == CaptureStep.FRONT,
                    onClick = {
                        captureStep = CaptureStep.FRONT
                        smoother.reset()
                    },
                    label = { Text(strings.stepFrontLabel) },
                    leadingIcon = if (frontMetrics != null) {
                        { Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp), tint = EmeraldSuccess) }
                    } else null,
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = captureStep == CaptureStep.SIDE,
                    onClick = {
                        captureStep = CaptureStep.SIDE
                        smoother.reset()
                    },
                    label = { Text(strings.stepSideLabel) },
                    leadingIcon = if (sideMetrics != null) {
                        { Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp), tint = EmeraldSuccess) }
                    } else null,
                    modifier = Modifier.weight(1f)
                )
            }

            if (!hasCameraPermission) {
                AtelierCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            tint = GoldPrimary,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(strings.cameraPermissionRequired, style = MaterialTheme.typography.titleMedium)
                        Text(
                            strings.cameraPermissionRationale,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                modifier = Modifier.testTag("grant_camera_permission_btn")
                            ) {
                                Text(strings.grantCameraPermission)
                            }
                            OutlinedButton(
                                onClick = {
                                    val cid = selectedClient?.id ?: return@OutlinedButton
                                    reviewMeasurement = TailorCalculations.defaultTemplateFor("MEN", "SUIT", cid)
                                }
                            ) {
                                Text(strings.enterManuallyInstead)
                            }
                        }
                    }
                }
            } else {
                // Tall Portrait-Friendly CameraX + Smart Pose Detection Viewport
                val cameraController = remember {
                    LifecycleCameraController(context).apply {
                        cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                        isPinchToZoomEnabled = true
                        isTapToFocusEnabled = true
                    }
                }

                LaunchedEffect(useFrontCamera) {
                    cameraController.cameraSelector = if (useFrontCamera) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }
                    if (useFrontCamera) {
                        torchEnabled = false
                        runCatching { cameraController.enableTorch(false) }
                    }
                    smoother.reset()
                }

                LaunchedEffect(torchEnabled) {
                    runCatching { cameraController.enableTorch(torchEnabled && !useFrontCamera) }
                }

                LaunchedEffect(zoomRatio) {
                    runCatching { cameraController.setZoomRatio(zoomRatio) }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(470.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(NavyDeep)
                        .onSizeChanged { viewportSize = it }
                ) {
                    DisposableEffect(lifecycleOwner) {
                        cameraController.bindToLifecycle(lifecycleOwner)
                        val mainExec = ContextCompat.getMainExecutor(context)
                        cameraController.setImageAnalysisAnalyzer(
                            mainExec,
                            MlKitAnalyzer(
                                listOf(poseDetector),
                                COORDINATE_SYSTEM_VIEW_REFERENCED,
                                mainExec
                            ) { result ->
                                val pose = result?.getValue(poseDetector)
                                if (pose == null) {
                                    liveMetrics = null
                                    return@MlKitAnalyzer
                                }
                                val (rawPts, liks) = extractRawPoseMaps(pose)
                                val smoothed = smoother.update(rawPts, viewportSize.height.toFloat())
                                val expectSide = captureStep == CaptureStep.SIDE
                                val assessment = PoseQualityEngine.assessPoseQuality(
                                    landmarks = smoothed,
                                    likelihoods = liks,
                                    viewportWidth = viewportSize.width.toFloat(),
                                    viewportHeight = viewportSize.height.toFloat(),
                                    expectSideView = expectSide,
                                    isStable = smoother.isStable()
                                )
                                val metrics = PoseQualityEngine.buildMetricsSafely(smoothed)

                                smoothedLandmarks = smoothed
                                liveLikelihoods = liks
                                liveAssessment = assessment
                                liveMetrics = metrics

                                if (metrics != null && assessment.isFullBodyVisible) {
                                    if (expectSide) {
                                        sideAccumulator.add(metrics)
                                    } else {
                                        frontAccumulator.add(metrics)
                                    }
                                }
                            }
                        )
                        onDispose {
                            cameraController.clearImageAnalysisAnalyzer()
                        }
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

                    SmartBodyGuideOverlay(
                        landmarks = smoothedLandmarks,
                        likelihoods = liveLikelihoods,
                        assessment = liveAssessment,
                        expectSideView = captureStep == CaptureStep.SIDE,
                        calibrationMode = calibrationMode,
                        referencePixelLength = refPixelSlider
                    )

                    // Top Floating Controls Bar
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Smart Auto-Capture Toggle Pill
                        Surface(
                            shape = CircleShape,
                            color = if (autoCaptureEnabled) GoldPrimary else NavyDeep.copy(alpha = 0.72f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable { autoCaptureEnabled = !autoCaptureEnabled }
                                .testTag("auto_capture_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = strings.autoCaptureLabel,
                                    tint = if (autoCaptureEnabled) NavyDeep else Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = strings.autoCaptureLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (autoCaptureEnabled) NavyDeep else Color.White
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (!useFrontCamera) {
                                Surface(shape = CircleShape, color = NavyDeep.copy(alpha = 0.70f)) {
                                    IconButton(
                                        onClick = { torchEnabled = !torchEnabled },
                                        modifier = Modifier.testTag("camera_flash_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                                            contentDescription = strings.flashToggle,
                                            tint = if (torchEnabled) GoldPrimary else Color.White
                                        )
                                    }
                                }
                            }
                            Surface(shape = CircleShape, color = NavyDeep.copy(alpha = 0.70f)) {
                                IconButton(
                                    onClick = { useFrontCamera = !useFrontCamera },
                                    modifier = Modifier.testTag("camera_switch_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Cameraswitch,
                                        contentDescription = strings.switchCamera,
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }

                    // Live Smart Guidance Banner below top controls
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 64.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = NavyDeep.copy(alpha = 0.80f)
                    ) {
                        Text(
                            text = feedbackMessageFor(liveAssessment.feedbackCode, strings),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                liveAssessment.isReadyToCapture -> Color(0xFF86EFAC)
                                liveAssessment.isFullBodyVisible -> GoldSoft
                                else -> Color.White
                            },
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }

                    // Animated Auto-Capture 3-2-1 Ring
                    androidx.compose.animation.AnimatedVisibility(
                        visible = countdownActive,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        CountdownShutterRing(
                            progress = countdownProgress,
                            secondsLeft = countdownSeconds
                        )
                    }

                    // Bottom Shutter & Zoom Bar
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Zoom Toggle Pill
                        Surface(
                            shape = CircleShape,
                            color = NavyDeep.copy(alpha = 0.74f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable {
                                    zoomRatio = when (zoomRatio) {
                                        1.0f -> 1.5f
                                        1.5f -> 0.8f
                                        else -> 1.0f
                                    }
                                }
                        ) {
                            Text(
                                text = "${zoomRatio}x",
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldSoft,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }

                        // Tactile Manual Shutter Button
                        val canManualCapture = liveMetrics != null
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .border(
                                    width = 4.dp,
                                    color = if (liveAssessment.isReadyToCapture) Color(0xFF4ADE80) else Color.White,
                                    shape = CircleShape
                                )
                                .background(
                                    if (canManualCapture) Color.White.copy(alpha = 0.90f)
                                    else Color.White.copy(alpha = 0.35f)
                                )
                                .clickable(enabled = canManualCapture) {
                                    performCapture(isFront = captureStep != CaptureStep.SIDE)
                                }
                                .testTag("camera_shutter_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = if (captureStep == CaptureStep.SIDE) strings.captureSideView else strings.captureFrontView,
                                tint = NavyDeep,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        // Gallery Photo Import shortcut
                        Surface(shape = CircleShape, color = NavyDeep.copy(alpha = 0.74f)) {
                            IconButton(
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoLibrary,
                                    contentDescription = strings.pickPhoto,
                                    tint = Color.White
                                )
                            }
                        }
                    }

                    // Shutter flash overlay
                    if (flashAlpha > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.White.copy(alpha = flashAlpha))
                        )
                    }
                }

                // Live Pose Readiness Checklist Bar
                CaptureChecklistBar(
                    assessment = liveAssessment,
                    strings = strings
                )
            }

            // Captured Front & Side Preview Cards with Retake
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CapturedViewThumbnailCard(
                    title = strings.stepFrontLabel,
                    bitmap = frontBitmap,
                    qualityScore = frontQuality,
                    isCaptured = frontMetrics != null,
                    retakeLabel = strings.retakePhoto,
                    onRetake = {
                        frontMetrics = null
                        frontBitmap = null
                        frontQuality = null
                        captureStep = CaptureStep.FRONT
                        estimateResult = null
                    },
                    modifier = Modifier.weight(1f)
                )
                CapturedViewThumbnailCard(
                    title = strings.stepSideLabel,
                    bitmap = sideBitmap,
                    qualityScore = sideQuality,
                    isCaptured = sideMetrics != null,
                    retakeLabel = strings.retakePhoto,
                    onRetake = {
                        sideMetrics = null
                        sideBitmap = null
                        sideQuality = null
                        captureStep = CaptureStep.SIDE
                        estimateResult = null
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            // Calibration Controls Card
            AtelierCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(strings.calibrationMode, style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = calibrationMode == CalibrationMode.KNOWN_HEIGHT,
                            onClick = { calibrationMode = CalibrationMode.KNOWN_HEIGHT },
                            label = { Text(strings.calibrateHeight) }
                        )
                        FilterChip(
                            selected = calibrationMode == CalibrationMode.BANK_CARD,
                            onClick = { calibrationMode = CalibrationMode.BANK_CARD },
                            label = { Text(strings.calibrateCard) }
                        )
                        FilterChip(
                            selected = calibrationMode == CalibrationMode.FIXED_TAPE,
                            onClick = { calibrationMode = CalibrationMode.FIXED_TAPE },
                            label = { Text(strings.calibrateTape) }
                        )
                    }

                    if (calibrationMode == CalibrationMode.KNOWN_HEIGHT) {
                        OutlinedTextField(
                            value = realHeightInput,
                            onValueChange = { realHeightInput = it },
                            label = { Text(strings.enterRealHeightCm) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            text = "${strings.calibrationAdjustHint} (${refPixelSlider.toInt()} px)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = refPixelSlider,
                            onValueChange = { refPixelSlider = it },
                            valueRange = 60f..560f
                        )
                    }

                    Text(
                        text = "• ${strings.guideStandStraight}  • ${strings.guideDistance}\n• ${strings.guideLighting}  • ${strings.guideFittedClothes}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Compute Measurements Button
            Button(
                onClick = {
                    val front = frontMetrics ?: liveMetrics
                    if (front != null) {
                        val height = realHeightInput.toDoubleOrNull()?.coerceIn(90.0, 220.0) ?: 172.0
                        estimateResult = TailorCalculations.estimateBodyMeasurements(
                            frontFrame = front,
                            sideFrame = sideMetrics,
                            calibrationMode = calibrationMode,
                            realHeightCm = height,
                            referencePixelLength = refPixelSlider
                        )
                    }
                },
                enabled = (frontMetrics != null || liveMetrics != null),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("compute_camera_measure_btn")
            ) {
                Icon(Icons.Rounded.Straighten, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.computeMeasurements)
            }

            estimateResult?.let { est ->
                AtelierCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = BurgundyAlert
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(shape = MaterialTheme.shapes.small, color = BurgundySoft) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = BurgundyAlert)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = strings.approximateMeasureWarning,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BurgundyAlert,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Text("${strings.fieldTotalLength}: ${est.totalLengthCm} ${strings.unitCm}")
                        Text("${strings.fieldShoulder}: ${est.shoulderCm} ${strings.unitCm}")
                        Text("${strings.fieldChest}: ${est.chestCm} ${strings.unitCm}")
                        Text("${strings.fieldWaist}: ${est.waistCm} ${strings.unitCm}")
                        Text("${strings.fieldHip}: ${est.hipCm} ${strings.unitCm}")
                        Text("${strings.fieldSleeveLength}: ${est.sleeveLengthCm} ${strings.unitCm}")
                        Text("${strings.fieldTrouserLength}: ${est.trouserLengthCm} ${strings.unitCm}")

                        Button(
                            onClick = {
                                val cid = selectedClient?.id ?: return@Button
                                reviewMeasurement = MeasurementEntity(
                                    clientId = cid,
                                    category = "MEN",
                                    garmentTemplate = "SUIT",
                                    source = "CAMERA_ESTIMATE",
                                    totalLength = est.totalLengthCm,
                                    shoulder = est.shoulderCm,
                                    chest = est.chestCm,
                                    waist = est.waistCm,
                                    hip = est.hipCm,
                                    sleeveLength = est.sleeveLengthCm,
                                    trouserLength = est.trouserLengthCm,
                                    notes = strings.approximateMeasureWarning
                                )
                            },
                            enabled = selectedClient != null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("approve_camera_measure_btn")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.approveAndEditSave)
                        }
                    }
                }
            }
        }
    }

    reviewMeasurement?.let { m ->
        MeasurementEditorDialog(
            initial = m,
            onDismiss = { reviewMeasurement = null },
            onSave = { saved ->
                onSaveMeasurement(saved)
                reviewMeasurement = null
                onBack()
            }
        )
    }
}
