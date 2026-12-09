package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.CameraController.COORDINATE_SYSTEM_VIEW_REFERENCED
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.ClientEntity
import com.example.data.local.MeasurementEntity
import com.example.domain.CalibrationMode
import com.example.domain.EstimatedBodyMeasurements
import com.example.domain.PoseFrameMetrics
import com.example.domain.PosePoint
import com.example.domain.TailorCalculations
import com.example.i18n.LocalAppStrings
import com.example.ui.components.AtelierCard
import com.example.ui.theme.BurgundyAlert
import com.example.ui.theme.BurgundySoft
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.NavyDeep
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.PoseLandmark
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions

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
    var refPixelSlider by remember { mutableFloatStateOf(160f) }

    var livePosePoints by remember { mutableStateOf<List<Pair<PosePoint, PosePoint>>>(emptyList()) }
    var liveMetrics by remember { mutableStateOf<PoseFrameMetrics?>(null) }
    var frontMetrics by remember { mutableStateOf<PoseFrameMetrics?>(null) }
    var sideMetrics by remember { mutableStateOf<PoseFrameMetrics?>(null) }
    var estimateResult by remember { mutableStateOf<EstimatedBodyMeasurements?>(null) }
    var reviewMeasurement by remember { mutableStateOf<MeasurementEntity?>(null) }
    var poseStatusMessage by remember { mutableStateOf(strings.poseSearching) }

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

    // Also allow analyzing a photo via zero-permission Photo Picker for calibration/testing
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

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val inputImage = InputImage.fromFilePath(context, uri)
                staticPhotoDetector.process(inputImage).addOnSuccessListener { pose ->
                    extractPoseMetrics(pose)?.let { (metrics, segments) ->
                        liveMetrics = metrics
                        livePosePoints = segments
                        if (frontMetrics == null) frontMetrics = metrics else sideMetrics = metrics
                    }
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(strings.cameraMeasureTitle) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.close)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Privacy Notice
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = EmeraldSoft
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.PrivacyTip, contentDescription = null, tint = EmeraldSuccess)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.privacyLocalOnlyNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldSuccess
                    )
                }
            }

            // Client Picker + Calibration Mode
            AtelierCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.selectClientForMeasure, style = MaterialTheme.typography.labelLarge)
                        Box {
                            OutlinedButton(onClick = { clientMenuOpen = true }) {
                                Text(selectedClient?.name ?: strings.selectClient)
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
                            text = "${strings.calibrationMode}: ${refPixelSlider.toInt()} px",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Slider(
                            value = refPixelSlider,
                            onValueChange = { refPixelSlider = it },
                            valueRange = 40f..480f
                        )
                    }

                    Text(
                        text = "• ${strings.guideStandStraight}  • ${strings.guideDistance}\n• ${strings.guideLighting}  • ${strings.guideFittedClothes}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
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
                            modifier = Modifier.size(42.dp)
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
                // Live CameraX + ML Kit Pose Detection Viewport
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(MaterialTheme.shapes.large)
                        .background(NavyDeep)
                ) {
                    val cameraController = remember {
                        LifecycleCameraController(context).apply {
                            cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                        }
                    }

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
                                val extracted = pose?.let { extractPoseMetrics(it) }
                                if (extracted != null) {
                                    liveMetrics = extracted.first
                                    livePosePoints = extracted.second
                                    poseStatusMessage = strings.poseDetectedReady
                                } else {
                                    livePosePoints = emptyList()
                                    poseStatusMessage = strings.poseSearching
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
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Pose Skeleton & Calibration Overlay
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        livePosePoints.forEach { (a, b) ->
                            drawLine(
                                color = GoldPrimary,
                                start = Offset(a.x, a.y),
                                end = Offset(b.x, b.y),
                                strokeWidth = 6f
                            )
                            drawCircle(Color.White, radius = 8f, center = Offset(a.x, a.y))
                            drawCircle(Color.White, radius = 8f, center = Offset(b.x, b.y))
                        }
                        if (calibrationMode != CalibrationMode.KNOWN_HEIGHT) {
                            val cx = size.width / 2f
                            val y = size.height * 0.85f
                            drawLine(
                                color = Color(0xFF4ADE80),
                                start = Offset(cx - refPixelSlider / 2f, y),
                                end = Offset(cx + refPixelSlider / 2f, y),
                                strokeWidth = 5f
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(10.dp),
                        shape = MaterialTheme.shapes.small,
                        color = NavyDeep.copy(alpha = 0.78f)
                    ) {
                        Text(
                            text = if (liveMetrics != null) strings.poseDetectedReady else poseStatusMessage,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (liveMetrics != null) Color(0xFF86EFAC) else GoldSoft,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Capture Front & Side Actions + Photo Picker fallback
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { liveMetrics?.let { frontMetrics = it } },
                    enabled = liveMetrics != null,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (frontMetrics != null) strings.frontCaptured else strings.captureFrontView)
                }
                OutlinedButton(
                    onClick = { liveMetrics?.let { sideMetrics = it } },
                    enabled = liveMetrics != null,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (sideMetrics != null) strings.sideCaptured else strings.captureSideView)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.pickPhoto)
                }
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
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Straighten, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.computeMeasurements)
                }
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

private fun extractPoseMetrics(pose: Pose): Pair<PoseFrameMetrics, List<Pair<PosePoint, PosePoint>>>? {
    fun pt(type: Int): PosePoint? {
        val lm = pose.getPoseLandmark(type) ?: return null
        if (lm.inFrameLikelihood < 0.35f) return null
        return PosePoint(lm.position.x, lm.position.y)
    }

    val nose = pt(PoseLandmark.NOSE) ?: return null
    val lShoulder = pt(PoseLandmark.LEFT_SHOULDER) ?: return null
    val rShoulder = pt(PoseLandmark.RIGHT_SHOULDER) ?: return null
    val lElbow = pt(PoseLandmark.LEFT_ELBOW) ?: lShoulder
    val rElbow = pt(PoseLandmark.RIGHT_ELBOW) ?: rShoulder
    val lWrist = pt(PoseLandmark.LEFT_WRIST) ?: lElbow
    val rWrist = pt(PoseLandmark.RIGHT_WRIST) ?: rElbow
    val lHip = pt(PoseLandmark.LEFT_HIP) ?: return null
    val rHip = pt(PoseLandmark.RIGHT_HIP) ?: return null
    val lKnee = pt(PoseLandmark.LEFT_KNEE) ?: lHip
    val rKnee = pt(PoseLandmark.RIGHT_KNEE) ?: rHip
    val lAnkle = pt(PoseLandmark.LEFT_ANKLE) ?: lKnee
    val rAnkle = pt(PoseLandmark.RIGHT_ANKLE) ?: rKnee

    val metrics = TailorCalculations.buildPoseMetricsFromPoints(
        nose = nose,
        leftShoulder = lShoulder,
        rightShoulder = rShoulder,
        leftElbow = lElbow,
        rightElbow = rElbow,
        leftWrist = lWrist,
        rightWrist = rWrist,
        leftHip = lHip,
        rightHip = rHip,
        leftKnee = lKnee,
        rightKnee = rKnee,
        leftAnkle = lAnkle,
        rightAnkle = rAnkle
    )

    val segments = listOf(
        lShoulder to rShoulder,
        lShoulder to lElbow,
        lElbow to lWrist,
        rShoulder to rElbow,
        rElbow to rWrist,
        lShoulder to lHip,
        rShoulder to rHip,
        lHip to rHip,
        lHip to lKnee,
        lKnee to lAnkle,
        rHip to rKnee,
        rKnee to rAnkle
    )
    return metrics to segments
}
