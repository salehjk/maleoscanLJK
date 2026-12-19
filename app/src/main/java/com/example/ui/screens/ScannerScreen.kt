package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.ExamEntity
import com.example.data.StudentEntity
import com.example.omr.BubbleStatus
import com.example.omr.PureKotlinOmrEngine
import com.example.ui.ActiveScanSession
import com.example.ui.ScanTargetMode
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MaleoGlassCard
import com.example.ui.components.MaleoIcons
import com.example.ui.components.MaleoPrimaryGreenButton
import com.example.ui.components.MaleoSecondaryNavyButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMaleoDarkTheme
import com.example.ui.theme.MaleoGold
import com.example.ui.theme.MaleoGoldBright
import com.example.ui.theme.MaleoGreen
import com.example.ui.theme.MaleoGreenBright
import com.example.ui.theme.MaleoGreenDeep
import com.example.ui.theme.MaleoNavy
import com.example.ui.theme.MaleoSkyGlow
import com.example.ui.theme.StatusBenar
import com.example.ui.theme.StatusGanda
import com.example.ui.theme.StatusKosong
import com.example.ui.theme.StatusMeragukan
import com.example.ui.theme.StatusSalah
import java.nio.ByteBuffer
import java.util.concurrent.Executors
import kotlin.math.hypot
import kotlin.math.max

@Composable
fun ScannerScreen(
    exams: List<ExamEntity>,
    students: List<StudentEntity>,
    session: ActiveScanSession,
    onSelectExam: (Long) -> Unit,
    onChangeMode: (ScanTargetMode) -> Unit,
    onCapturedBitmap: (Bitmap, Long, ScanTargetMode) -> Unit,
    onPickGalleryUri: (android.net.Uri, Long, ScanTargetMode) -> Unit,
    onPickPdfUri: (android.net.Uri, Long, ScanTargetMode) -> Unit,
    onSelectStudent: (StudentEntity?) -> Unit,
    onManualStudentChange: (String, String, String) -> Unit,
    onOverrideQuestion: (Int, String?) -> Unit,
    onCommitScan: (Boolean) -> Unit,
    onDiscardScan: () -> Unit,
    onNavigateToExams: () -> Unit
) {
    val isDark = LocalMaleoDarkTheme.current
    val context = LocalContext.current
    val activeExam = exams.firstOrNull { it.id == session.selectedExamId } ?: exams.firstOrNull()

    if (activeExam == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            EmptyStateCard(
                icon = MaleoIcons.CameraAlt,
                title = "Pilih atau Buat Ujian Dulu",
                description = "Sebelum memindai lembar jawaban, buat minimal satu ujian agar Maleo Scan tahu format LJK, jumlah soal aktif, dan kunci jawabannya.",
                action = {
                    MaleoPrimaryGreenButton(
                        text = "Buka Manajemen Ujian",
                        icon = MaleoIcons.CameraAlt,
                        onClick = onNavigateToExams,
                        modifier = Modifier.fillMaxWidth(0.8f)
                    )
                }
            )
        }
        return
    }

    // Jika hasil scan sudah tersedia, tampilkan Layar Verifikasi Overlay & Koreksi Manual
    if (session.scanOutput != null) {
        ScanResultReviewPanel(
            exam = activeExam,
            students = students,
            session = session,
            onSelectStudent = onSelectStudent,
            onManualStudentChange = onManualStudentChange,
            onOverrideQuestion = onOverrideQuestion,
            onCommitScan = onCommitScan,
            onDiscardScan = onDiscardScan
        )
        return
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickGalleryUri(uri, activeExam.id, session.mode)
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onPickPdfUri(uri, activeExam.id, session.mode)
    }

    val haptic = LocalHapticFeedback.current
    var flashEnabled by remember { mutableStateOf(false) }
    var autoScanEnabled by remember { mutableStateOf(true) }
    var imageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }
    var cameraRef by remember { mutableStateOf<Camera?>(null) }

    var liveTracking by remember { mutableStateOf<PureKotlinOmrEngine.LiveFiducialResult?>(null) }
    var stableFrames by remember { mutableIntStateOf(0) }
    var isCapturing by remember { mutableStateOf(false) }
    var lastCaptureTimeMs by remember { mutableLongStateOf(0L) }
    var prevLockedTracking by remember { mutableStateOf<PureKotlinOmrEngine.LiveFiducialResult?>(null) }
    val requiredStableFrames = 3

    val latestAutoScan by rememberUpdatedState(autoScanEnabled)
    val latestIsProcessing by rememberUpdatedState(session.isProcessing)
    val latestExamId by rememberUpdatedState(activeExam.id)
    val latestScanMode by rememberUpdatedState(session.mode)
    val latestOnCaptured by rememberUpdatedState(onCapturedBitmap)

    fun captureNow() {
        val capture = imageCaptureRef ?: return
        if (isCapturing || latestIsProcessing) return
        isCapturing = true
        lastCaptureTimeMs = SystemClock.elapsedRealtime()
        capture.takePicture(
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    val bmp = imageProxyToBitmap(image)
                    image.close()
                    isCapturing = false
                    stableFrames = 0
                    if (bmp != null) {
                        latestOnCaptured(bmp, latestExamId, latestScanMode)
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    isCapturing = false
                    stableFrames = 0
                }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header Pemilih Ujian & Mode Scan
        MaleoGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            accentColor = MaleoSkyGlow,
            cornerRadius = 18.dp,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pemindai OMR",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(
                        text = "LJK ${activeExam.effectiveTemplateCapacity} • Aktif ${activeExam.activeRangeText}",
                        color = if (isDark) MaleoGoldBright else MaleoGold
                    )
                    if (session.batchCountInSession > 0) {
                        StatusPill(
                            text = "${session.batchCountInSession} LJS",
                            color = if (isDark) MaleoGreenBright else MaleoGreen
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(exams, key = { it.id }) { ex ->
                    FilterChip(
                        selected = ex.id == activeExam.id,
                        onClick = { onSelectExam(ex.id) },
                        label = { Text("${ex.title} (${ex.questionCount}/${ex.effectiveTemplateCapacity})") }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = session.mode == ScanTargetMode.STUDENT_SHEET,
                    onClick = { onChangeMode(ScanTargetMode.STUDENT_SHEET) },
                    label = { Text("Scan LJS Siswa") }
                )
                FilterChip(
                    selected = session.mode == ScanTargetMode.ANSWER_KEY_SHEET,
                    onClick = { onChangeMode(ScanTargetMode.ANSWER_KEY_SHEET) },
                    label = { Text("Scan Kunci Jawaban") }
                )
            }
        }

        // Viewport Kamera Real-time dengan Auto-Lock 4 Sudut Fiducial & Jepret Otomatis
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF040B1C))
                .border(
                    width = if (liveTracking?.isWellFramed == true) 2.dp else 1.2.dp,
                    color = when {
                        liveTracking?.isWellFramed == true -> MaleoGreenBright
                        liveTracking?.found == true -> MaleoGoldBright
                        else -> MaleoSkyGlow.copy(alpha = 0.45f)
                    },
                    shape = RoundedCornerShape(20.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (hasCameraPermission) {
                CameraXPreviewContainer(
                    flashEnabled = flashEnabled,
                    isAnalysisPaused = session.isProcessing || isCapturing,
                    onCameraReady = { cam, cap ->
                        cameraRef = cam
                        imageCaptureRef = cap
                    },
                    onLiveFiducialUpdate = { result ->
                        liveTracking = result
                        if (result.found && result.isWellFramed && !latestIsProcessing && !isCapturing) {
                            val prev = prevLockedTracking
                            val steady = prev != null && prev.found && maxCornerDelta(prev, result) < 0.032f
                            prevLockedTracking = result
                            val nextStable = if (steady) (stableFrames + 1).coerceAtMost(requiredStableFrames) else 1
                            stableFrames = nextStable
                            val now = SystemClock.elapsedRealtime()
                            if (latestAutoScan && nextStable >= requiredStableFrames && (now - lastCaptureTimeMs > 2200L)) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                captureNow()
                            }
                        } else {
                            stableFrames = 0
                            prevLockedTracking = if (result.found) result else null
                        }
                    }
                )
                FiducialGuideOverlay(
                    tracking = liveTracking,
                    stableFrames = stableFrames,
                    requiredStableFrames = requiredStableFrames
                )

                // Kontrol kanan atas: Auto-Scan toggle & Flash
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = if (autoScanEnabled) MaleoGreenDeep.copy(alpha = 0.88f) else Color(0xFF061129).copy(alpha = 0.76f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .border(
                                1.dp,
                                if (autoScanEnabled) MaleoGreenBright else MaleoSkyGlow.copy(alpha = 0.5f),
                                RoundedCornerShape(50)
                            )
                            .clickable { autoScanEnabled = !autoScanEnabled }
                            .testTag("toggle_auto_scan_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = MaleoIcons.CenterFocusStrong,
                                contentDescription = "Mode Auto-Scan",
                                tint = if (autoScanEnabled) Color.White else MaleoGoldBright,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (autoScanEnabled) "Auto" else "Manual",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            flashEnabled = !flashEnabled
                            cameraRef?.cameraControl?.enableTorch(flashEnabled)
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF061129).copy(alpha = 0.72f))
                            .border(1.dp, MaleoGoldBright.copy(alpha = 0.5f), CircleShape)
                    ) {
                        Icon(
                            imageVector = if (flashEnabled) MaleoIcons.FlashOn else MaleoIcons.FlashOff,
                            contentDescription = stringResource(R.string.cd_kamera_flash),
                            tint = if (flashEnabled) MaleoGoldBright else Color.White
                        )
                    }
                }

                // Pill status pelacakan presisi di kiri atas
                val pillAccent = when {
                    isCapturing -> MaleoGreenBright
                    liveTracking?.isWellFramed == true -> MaleoGreenBright
                    liveTracking?.found == true -> MaleoGoldBright
                    else -> MaleoSkyGlow
                }
                val statusText = when {
                    isCapturing -> "Mengambil gambar presisi..."
                    liveTracking?.isWellFramed == true && autoScanEnabled ->
                        "Terkunci ($stableFrames/$requiredStableFrames) • Tahan..."
                    liveTracking?.isWellFramed == true ->
                        "Posisi pas! Ketuk tombol kamera"
                    else -> liveTracking?.guidance ?: "Arahkan kamera ke 4 kotak hitam sudut LJS"
                }
                Surface(
                    color = Color(0xFF061129).copy(alpha = 0.80f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp, start = 14.dp, end = 14.dp)
                        .border(1.1.dp, pillAccent.copy(alpha = 0.75f), RoundedCornerShape(50))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(pillAccent)
                        )
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        MaleoIcons.CameraAlt,
                        contentDescription = null,
                        tint = MaleoGoldBright,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Izin Kamera Diperlukan untuk Scan Langsung",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Anda juga tetap bisa memindai dari Galeri Foto atau Impor PDF di bawah ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    Spacer(Modifier.height(14.dp))
                    MaleoPrimaryGreenButton(
                        text = "Aktifkan Kamera",
                        icon = MaleoIcons.CameraAlt,
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        modifier = Modifier
                            .fillMaxWidth(0.72f)
                            .testTag("grant_camera_permission_button")
                    )
                }
            }

            if (session.isProcessing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF040B1D).copy(alpha = 0.78f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = MaleoGoldBright)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = session.progressLabel.ifBlank { "Memproses OMR..." },
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }
            }
        }

        // Bilah Kontrol Bawah: Galeri, Tombol Jepret Kamera, Impor PDF
        MaleoGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            accentColor = MaleoSkyGlow,
            cornerRadius = 18.dp,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MaleoSecondaryNavyButton(
                    text = "Galeri",
                    icon = MaleoIcons.PhotoLibrary,
                    onClick = {
                        galleryLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("scan_pick_gallery_btn")
                )

                Spacer(Modifier.width(12.dp))

                // Tombol Shutter Kamera Utama Hijau Zamrud Bercahaya
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF34D399), MaleoGreen, MaleoGreenDeep)
                            )
                        )
                        .border(2.dp, Color(0xFFA7F3D0), CircleShape)
                        .clickable {
                            if (!hasCameraPermission) {
                                permissionLauncher.launch(Manifest.permission.CAMERA)
                                return@clickable
                            }
                            captureNow()
                        }
                        .testTag("scan_capture_camera_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        MaleoIcons.CameraAlt,
                        contentDescription = stringResource(R.string.cd_ambil_foto),
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Spacer(Modifier.width(12.dp))

                MaleoSecondaryNavyButton(
                    text = "PDF",
                    icon = MaleoIcons.PictureAsPdf,
                    iconTint = MaleoGoldBright,
                    onClick = { pdfLauncher.launch(arrayOf("application/pdf")) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("scan_import_pdf_btn")
                )
            }
        }
    }
}

private fun maxCornerDelta(
    a: PureKotlinOmrEngine.LiveFiducialResult,
    b: PureKotlinOmrEngine.LiveFiducialResult
): Float {
    val d1 = hypot(a.tl.x - b.tl.x, a.tl.y - b.tl.y)
    val d2 = hypot(a.tr.x - b.tr.x, a.tr.y - b.tr.y)
    val d3 = hypot(a.br.x - b.br.x, a.br.y - b.br.y)
    val d4 = hypot(a.bl.x - b.bl.x, a.bl.y - b.bl.y)
    return max(max(d1, d2), max(d3, d4))
}

@Composable
private fun CameraXPreviewContainer(
    flashEnabled: Boolean,
    isAnalysisPaused: Boolean,
    onCameraReady: (Camera, ImageCapture) -> Unit,
    onLiveFiducialUpdate: (PureKotlinOmrEngine.LiveFiducialResult) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    val pausedState by rememberUpdatedState(isAnalysisPaused)
    val callbackState by rememberUpdatedState(onLiveFiducialUpdate)

    DisposableEffect(lifecycleOwner) {
        val analysisExecutor = Executors.newSingleThreadExecutor()
        val mainExecutor = ContextCompat.getMainExecutor(context)
        val future = ProcessCameraProvider.getInstance(context)
        var lastAnalyzedMs = 0L

        val listener = Runnable {
            runCatching {
                val provider = future.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                    .build()
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()

                analysis.setAnalyzer(analysisExecutor) { image ->
                    try {
                        val now = SystemClock.elapsedRealtime()
                        if (!pausedState && now - lastAnalyzedMs >= 130L) {
                            lastAnalyzedMs = now
                            val yPlane = image.planes.firstOrNull()
                            if (yPlane != null) {
                                val buffer = yPlane.buffer
                                val bytes = ByteArray(buffer.remaining())
                                buffer.get(bytes)
                                val tracked = PureKotlinOmrEngine.detectFiducialQuadLive(
                                    yBytes = bytes,
                                    srcWidth = image.width,
                                    srcHeight = image.height,
                                    rowStride = yPlane.rowStride,
                                    rotationDegrees = image.imageInfo.rotationDegrees
                                )
                                mainExecutor.execute { callbackState(tracked) }
                            }
                        }
                    } finally {
                        image.close()
                    }
                }

                provider.unbindAll()
                val camera = provider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    capture,
                    analysis
                )
                camera.cameraControl.enableTorch(flashEnabled)
                onCameraReady(camera, capture)
            }
        }
        future.addListener(listener, mainExecutor)
        onDispose {
            runCatching { future.get().unbindAll() }
            analysisExecutor.shutdown()
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun FiducialGuideOverlay(
    tracking: PureKotlinOmrEngine.LiveFiducialResult?,
    stableFrames: Int,
    requiredStableFrames: Int
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        // 1. Bingkai pemandu ideal proporsional 0.767 (sesuai rasio 4 fiducial LJS nyata)
        val frameW = size.width * 0.76f
        val frameH = (frameW / 0.767f).coerceAtMost(size.height * 0.78f)
        val adjW = frameH * 0.767f
        val left = (size.width - adjW) / 2f
        val top = (size.height - frameH) / 2f
        val boxSize = 24.dp.toPx()

        val isLocked = tracking?.found == true && tracking.isWellFramed
        val guideAlpha = if (isLocked) 0.25f else 0.55f

        drawRect(
            color = MaleoSkyGlow.copy(alpha = guideAlpha * 0.65f),
            topLeft = Offset(left, top),
            size = Size(adjW, frameH),
            style = Stroke(width = 1.3.dp.toPx())
        )

        val guideCorners = listOf(
            Offset(left, top),
            Offset(left + adjW - boxSize, top),
            Offset(left, top + frameH - boxSize),
            Offset(left + adjW - boxSize, top + frameH - boxSize)
        )
        for (c in guideCorners) {
            drawRect(
                color = MaleoGoldBright.copy(alpha = guideAlpha),
                topLeft = c,
                size = Size(boxSize, boxSize),
                style = Stroke(width = 2.4.dp.toPx())
            )
        }

        // 2. Overlay poligon pelacakan real-time 4 sudut fiducial yang terdeteksi
        if (tracking != null && tracking.found && tracking.frameWidth > 0 && tracking.frameHeight > 0) {
            val scale = max(size.width / tracking.frameWidth.toFloat(), size.height / tracking.frameHeight.toFloat())
            val scaledW = tracking.frameWidth * scale
            val scaledH = tracking.frameHeight * scale
            val offsetX = (size.width - scaledW) * 0.5f
            val offsetY = (size.height - scaledH) * 0.5f

            fun mapPt(v: PureKotlinOmrEngine.Vec2) = Offset(
                x = offsetX + v.x * scaledW,
                y = offsetY + v.y * scaledH
            )

            val pTl = mapPt(tracking.tl)
            val pTr = mapPt(tracking.tr)
            val pBr = mapPt(tracking.br)
            val pBl = mapPt(tracking.bl)

            val activeColor = if (tracking.isWellFramed) MaleoGreenBright else MaleoGoldBright
            val quadPath = Path().apply {
                moveTo(pTl.x, pTl.y)
                lineTo(pTr.x, pTr.y)
                lineTo(pBr.x, pBr.y)
                lineTo(pBl.x, pBl.y)
                close()
            }

            // Fill lembut menandakan area LJS terkunci
            drawPath(
                path = quadPath,
                color = activeColor.copy(alpha = if (tracking.isWellFramed) 0.16f else 0.08f)
            )
            // Garis tepi poligon presisi
            drawPath(
                path = quadPath,
                color = activeColor,
                style = Stroke(width = if (tracking.isWellFramed) 3.2.dp.toPx() else 2.2.dp.toPx(), cap = StrokeCap.Round)
            )

            // Target lock-on di masing-masing 4 kotak hitam fiducial
            val targetR = 11.dp.toPx()
            for (pt in listOf(pTl, pTr, pBr, pBl)) {
                drawCircle(
                    color = activeColor.copy(alpha = 0.28f),
                    radius = targetR * 1.4f,
                    center = pt
                )
                drawCircle(
                    color = activeColor,
                    radius = targetR,
                    center = pt,
                    style = Stroke(width = 2.6.dp.toPx())
                )
                drawCircle(
                    color = Color.White,
                    radius = 3.dp.toPx(),
                    center = pt
                )
            }

            // Indikator garis progres kestabilan di atas bingkai saat hampir jepret otomatis
            if (tracking.isWellFramed && stableFrames > 0) {
                val progress = (stableFrames.toFloat() / requiredStableFrames.coerceAtLeast(1)).coerceIn(0f, 1f)
                val barW = size.width * 0.42f
                val barLeft = (size.width - barW) * 0.5f
                val barY = 18.dp.toPx()
                drawLine(
                    color = Color.White.copy(alpha = 0.28f),
                    start = Offset(barLeft, barY),
                    end = Offset(barLeft + barW, barY),
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = MaleoGreenBright,
                    start = Offset(barLeft, barY),
                    end = Offset(barLeft + barW * progress, barY),
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

private fun imageProxyToBitmap(image: ImageProxy): Bitmap? {
    val plane = image.planes.firstOrNull() ?: return null
    val buffer: ByteBuffer = plane.buffer
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
    val rotation = image.imageInfo.rotationDegrees
    if (rotation == 0) return raw
    val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
    val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
    raw.recycle()
    return rotated
}

@Composable
private fun ScanResultReviewPanel(
    exam: ExamEntity,
    students: List<StudentEntity>,
    session: ActiveScanSession,
    onSelectStudent: (StudentEntity?) -> Unit,
    onManualStudentChange: (String, String, String) -> Unit,
    onOverrideQuestion: (Int, String?) -> Unit,
    onCommitScan: (Boolean) -> Unit,
    onDiscardScan: () -> Unit
) {
    val isDark = LocalMaleoDarkTheme.current
    val output = session.scanOutput ?: return
    val summary = session.scoreSummary
    var showOverlay by remember { mutableStateOf(true) }
    var filterMode by remember { mutableStateOf("SEMUA") }

    val activeQuestions = remember(output.questions, exam.questionCount) {
        output.questions.filter { it.questionNumber in 1..exam.questionCount }
    }
    val filteredQuestions = remember(activeQuestions, filterMode) {
        when (filterMode) {
            "MERAGUKAN" -> activeQuestions.filter { it.status == BubbleStatus.MERAGUKAN || it.status == BubbleStatus.GANDA }
            "SALAH" -> activeQuestions.filter { it.status == BubbleStatus.SALAH || it.status == BubbleStatus.KOSONG }
            else -> activeQuestions
        }
    }

    val options = output.usedSpec.optionLabels
    val classStudents = remember(students, exam.classroomId) {
        if (exam.classroomId != null) {
            students.filter { it.classroomId == exam.classroomId }.ifEmpty { students }
        } else {
            students
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header hasil scan & informasi mesin OMR
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (session.mode == ScanTargetMode.ANSWER_KEY_SHEET) {
                            "Verifikasi Scan Kunci Jawaban"
                        } else {
                            "Hasil Pembacaan LJS"
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "${output.engineName} • ${output.processingTimeMs} ms • LJK ${exam.effectiveTemplateCapacity} • Dinilai ${exam.activeRangeText}" +
                            if (output.detectedTemplateCode != null) " (QR OK)" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDiscardScan) {
                    Icon(Icons.Default.Close, contentDescription = "Batal")
                }
            }
        }

        // Peringatan jika ada jawaban meragukan/ganda
        if (summary != null && (summary.doubtfulCount > 0 || summary.doubleCount > 0)) {
            item {
                MaleoGlassCard(
                    accentColor = StatusMeragukan,
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = StatusMeragukan)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Ditemukan ${summary.doubtfulCount} soal meragukan & ${summary.doubleCount} ganda. Periksa di bawah untuk koreksi manual.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Kartu Pratinjau Overlay Foto LJS
        item {
            MaleoGlassCard(
                accentColor = MaleoSkyGlow,
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = if (output.fiducialsDetected) "4 Sudut Terkalibrasi" else "Kalibrasi Standar",
                        color = if (output.fiducialsDetected) {
                            if (isDark) MaleoGreenBright else MaleoGreen
                        } else {
                            if (isDark) MaleoGoldBright else MaleoGold
                        }
                    )
                    FilterChip(
                        selected = showOverlay,
                        onClick = { showOverlay = !showOverlay },
                        label = { Text(if (showOverlay) "Overlay Aktif" else "Foto Asli") }
                    )
                }
                Spacer(Modifier.height(8.dp))
                val bmp = if (showOverlay) output.overlayBitmap else output.warpedBitmap
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Overlay hasil pemindaian LJS",
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat())
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Fit
                )
            }
        }

        // Ringkasan Skor (khusus mode Lembar Siswa)
        if (summary != null) {
            item {
                MaleoGlassCard(
                    accentColor = if (summary.passed) MaleoGreenBright else StatusSalah,
                    cornerRadius = 18.dp,
                    showBottomWave = true
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Nilai Akhir (${exam.activeRangeText})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "%.2f".format(summary.score),
                                style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = if (summary.passed) {
                                    if (isDark) MaleoGreenBright else StatusBenar
                                } else StatusSalah
                            )
                        }
                        StatusPill(
                            text = if (summary.passed) "TUNTAS (KKM ${exam.kkm.toInt()})" else "BELUM TUNTAS",
                            color = if (summary.passed) {
                                if (isDark) MaleoGreenBright else StatusBenar
                            } else StatusSalah
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = buildString {
                            append("Rumus: (${summary.correctCount} ÷ ${exam.questionCount}) × 100")
                            exam.ignoredRangeText?.let { append(" • No. $it diabaikan") }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MiniStatusCount("Benar", summary.correctCount, if (isDark) MaleoGreenBright else StatusBenar)
                        MiniStatusCount("Salah", summary.wrongCount, StatusSalah)
                        MiniStatusCount("Kosong", summary.emptyCount, StatusKosong)
                        MiniStatusCount("Ganda", summary.doubleCount, StatusGanda)
                        MiniStatusCount("Ragu", summary.doubtfulCount, StatusMeragukan)
                    }
                }
            }

            // Identitas Siswa
            item {
                MaleoGlassCard(
                    accentColor = MaleoSkyGlow,
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Text(
                        text = "Identitas Siswa",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(Modifier.height(8.dp))
                    if (classStudents.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(classStudents, key = { it.id }) { st ->
                                FilterChip(
                                    selected = session.selectedStudentId == st.id,
                                    onClick = { onSelectStudent(st) },
                                    label = { Text(st.name) }
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                    OutlinedTextField(
                        value = session.studentNameInput,
                        onValueChange = { onManualStudentChange(it, session.studentNisInput, session.studentClassInput) },
                        label = { Text("Nama Siswa") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = session.studentNisInput,
                            onValueChange = { onManualStudentChange(session.studentNameInput, it, session.studentClassInput) },
                            label = { Text("NIS / No. Peserta") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = session.studentClassInput,
                            onValueChange = { onManualStudentChange(session.studentNameInput, session.studentNisInput, it) },
                            label = { Text("Kelas") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Filter & Daftar Koreksi Manual per Nomor Soal Aktif
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filterMode == "SEMUA",
                    onClick = { filterMode = "SEMUA" },
                    label = { Text("Aktif (${activeQuestions.size})") }
                )
                FilterChip(
                    selected = filterMode == "MERAGUKAN",
                    onClick = { filterMode = "MERAGUKAN" },
                    label = { Text("Ragu/Ganda") }
                )
                FilterChip(
                    selected = filterMode == "SALAH",
                    onClick = { filterMode = "SALAH" },
                    label = { Text("Salah/Kosong") }
                )
            }
        }

        items(filteredQuestions, key = { it.questionNumber }) { q ->
            val badgeColor = when (q.status) {
                BubbleStatus.BENAR -> if (isDark) MaleoGreenBright else StatusBenar
                BubbleStatus.SALAH -> StatusSalah
                BubbleStatus.KOSONG -> StatusKosong
                BubbleStatus.GANDA -> StatusGanda
                BubbleStatus.MERAGUKAN -> StatusMeragukan
                BubbleStatus.TERBACA -> if (isDark) MaleoSkyGlow else MaleoNavy
            }
            MaleoGlassCard(
                accentColor = badgeColor,
                cornerRadius = 14.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.width(68.dp)) {
                        Text(
                            text = "#${q.questionNumber.toString().padStart(2, '0')}",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = q.status.labelId,
                            style = MaterialTheme.typography.labelMedium,
                            color = badgeColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        options.forEach { opt ->
                            val isSelected = q.detectedOption == opt
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) badgeColor else Color.Transparent)
                                    .border(
                                        1.2.dp,
                                        if (isSelected) badgeColor else MaterialTheme.colorScheme.outline,
                                        CircleShape
                                    )
                                    .clickable {
                                        onOverrideQuestion(q.questionNumber, if (isSelected) null else opt)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = opt,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Tombol Simpan / Lanjut Batch
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MaleoSecondaryNavyButton(
                    text = "Scan Ulang",
                    icon = Icons.Default.Refresh,
                    onClick = onDiscardScan,
                    modifier = Modifier.weight(1f)
                )
                MaleoPrimaryGreenButton(
                    text = if (session.mode == ScanTargetMode.ANSWER_KEY_SHEET) "Terapkan Kunci"
                    else if (session.currentPdfIndex + 1 < session.pendingPdfQueue.size) "Simpan & Lanjut"
                    else "Simpan & Scan Lagi",
                    icon = Icons.Default.Check,
                    onClick = { onCommitScan(true) },
                    modifier = Modifier
                        .weight(1.35f)
                        .testTag("commit_scan_result_btn")
                )
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun MiniStatusCount(label: String, count: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold
            ),
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
