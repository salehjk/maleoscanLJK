package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DocumentAndBackupManager
import com.example.data.LjsTemplateEntity
import com.example.omr.LjsPdfGenerator
import com.example.omr.TemplateCoordinateSpec
import com.example.ui.components.MaleoGlassCard
import com.example.ui.components.MaleoIcons
import com.example.ui.components.MaleoPrimaryGreenButton
import com.example.ui.components.MaleoSecondaryNavyButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalMaleoDarkTheme
import com.example.ui.theme.MaleoGold
import com.example.ui.theme.MaleoGoldBright
import com.example.ui.theme.MaleoGreen
import com.example.ui.theme.MaleoGreenBright
import com.example.ui.theme.MaleoNavyDarkSurface
import com.example.ui.theme.MaleoSkyGlow

@Composable
fun TemplatesScreen(
    templates: List<LjsTemplateEntity>,
    defaultSchoolName: String,
    onExportPdf: (LjsTemplateEntity, Uri, String, String, String, String) -> Unit,
    onSaveCustomTemplate: (TemplateCoordinateSpec) -> Unit,
    onDeleteCustomTemplate: (LjsTemplateEntity) -> Unit
) {
    val isDark = LocalMaleoDarkTheme.current
    var filterCount by remember { mutableIntStateOf(0) } // 0 = Semua, 20, 50, 100, -1 = Kustom
    var pendingExportTemplate by remember { mutableStateOf<LjsTemplateEntity?>(null) }
    var showExportMetaDialog by remember { mutableStateOf(false) }
    var showCalibrationDialog by remember { mutableStateOf(false) }

    var pdfTitle by remember { mutableStateOf("LEMBAR JAWABAN SCAN (LJS)") }
    var pdfSubtitle by remember { mutableStateOf("UJIAN AKHIR SEKOLAH") }
    var pdfSchool by remember(defaultSchoolName) { mutableStateOf(defaultSchoolName) }
    var pdfSubject by remember { mutableStateOf("IPA TERPADU") }

    val pdfCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val tpl = pendingExportTemplate
        if (uri != null && tpl != null) {
            onExportPdf(tpl, uri, pdfTitle, pdfSubtitle, pdfSchool, pdfSubject)
        }
    }

    val filteredTemplates = remember(templates, filterCount) {
        when (filterCount) {
            20, 50, 100 -> templates.filter { it.questionCount == filterCount }
            -1 -> templates.filter { !it.isBuiltIn }
            else -> templates
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Format & Template LJS",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = "Template PDF A4 ber-QR Code dengan koordinat 1:1 terhadap mesin OMR. Satu format LJK dapat digunakan untuk jumlah soal aktif yang fleksibel.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            MaleoSecondaryNavyButton(
                text = "Unggah & Kalibrasi Template LJS Guru",
                icon = MaleoIcons.Tune,
                iconTint = MaleoGoldBright,
                onClick = { showCalibrationDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_custom_template_calibrator")
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val chips = listOf(0 to "Semua", 20 to "20 Nomor", 50 to "50 Nomor", 100 to "100 Nomor", -1 to "Kustom")
                items(chips) { (valFilter, label) ->
                    FilterChip(
                        selected = filterCount == valFilter,
                        onClick = { filterCount = valFilter },
                        label = { Text(label) }
                    )
                }
            }
        }

        items(filteredTemplates, key = { it.id }) { tpl ->
            val spec = remember(tpl.specJson) { TemplateCoordinateSpec.fromJson(tpl.specJson) }
            val previewBmp = remember(tpl.id, tpl.specJson) {
                LjsPdfGenerator.renderSheetBitmap(
                    spec = spec,
                    header = LjsPdfGenerator.SheetHeaderInfo(
                        schoolName = defaultSchoolName,
                        footerSubject = "MALEO SCAN"
                    ),
                    widthPx = 420
                )
            }

            MaleoGlassCard(
                accentColor = if (tpl.isBuiltIn) MaleoSkyGlow else MaleoGoldBright,
                cornerRadius = 18.dp,
                showBottomWave = true,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        bitmap = previewBmp.asImageBitmap(),
                        contentDescription = "Pratinjau ${tpl.name}",
                        modifier = Modifier
                            .width(88.dp)
                            .aspectRatio(595f / 842f)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, MaleoSkyGlow.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                text = if (tpl.isBuiltIn) "Standar • ${tpl.code}" else "Kustom • ${tpl.code}",
                                color = if (tpl.isBuiltIn) {
                                    if (isDark) MaleoGreenBright else MaleoGreen
                                } else {
                                    if (isDark) MaleoGoldBright else MaleoGold
                                }
                            )
                            if (!tpl.isBuiltIn) {
                                IconButton(onClick = { onDeleteCustomTemplate(tpl) }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = stringResource(R.string.cd_hapus),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = tpl.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Kapasitas ${tpl.questionCount} nomor • Opsi A–${if (tpl.optionCount == 4) "D" else "E"} • QR & 4 Fiducial",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        MaleoPrimaryGreenButton(
                            text = "Unduh PDF A4",
                            icon = MaleoIcons.Download,
                            onClick = {
                                pendingExportTemplate = tpl
                                showExportMetaDialog = true
                            },
                            modifier = Modifier.height(42.dp)
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    // Dialog Kustomisasi Kop LJS sebelum ekspor PDF A4
    if (showExportMetaDialog && pendingExportTemplate != null) {
        val tpl = pendingExportTemplate!!
        AlertDialog(
            onDismissRequest = { showExportMetaDialog = false },
            containerColor = if (isDark) MaleoNavyDarkSurface else MaterialTheme.colorScheme.surface,
            title = { Text("Cetak / Unduh PDF A4 (${tpl.code})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = pdfTitle, onValueChange = { pdfTitle = it }, label = { Text("Judul LJS") }, singleLine = true)
                    OutlinedTextField(value = pdfSubtitle, onValueChange = { pdfSubtitle = it }, label = { Text("Subjudul / Nama Ujian") }, singleLine = true)
                    OutlinedTextField(value = pdfSchool, onValueChange = { pdfSchool = it }, label = { Text("Nama Sekolah (opsional)") }, singleLine = true)
                    OutlinedTextField(value = pdfSubject, onValueChange = { pdfSubject = it }, label = { Text("Mata Pelajaran (Footer)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaleoGreen, contentColor = Color.White),
                    onClick = {
                        showExportMetaDialog = false
                        pdfCreateLauncher.launch("MaleoScan_${tpl.code}.pdf")
                    }
                ) {
                    Text("Simpan PDF A4")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportMetaDialog = false }) { Text("Batal") }
            }
        )
    }

    // Dialog Unggah & Kalibrasi Template Kustom Milik Guru
    if (showCalibrationDialog) {
        CustomTemplateCalibrationDialog(
            onDismiss = { showCalibrationDialog = false },
            onSave = { spec ->
                onSaveCustomTemplate(spec)
                showCalibrationDialog = false
            }
        )
    }
}

@Composable
private fun CustomTemplateCalibrationDialog(
    onDismiss: () -> Unit,
    onSave: (TemplateCoordinateSpec) -> Unit
) {
    val isDark = LocalMaleoDarkTheme.current
    val context = LocalContext.current
    var name by remember { mutableStateOf("Template LJS Kustom") }
    var questionCount by remember { mutableIntStateOf(40) }
    var optionCount by remember { mutableIntStateOf(5) }
    var columns by remember { mutableIntStateOf(2) }
    var gridLeft by remember { mutableFloatStateOf(0.10f) }
    var gridTop by remember { mutableFloatStateOf(0.22f) }
    var gridRight by remember { mutableFloatStateOf(0.92f) }
    var gridBottom by remember { mutableFloatStateOf(0.90f) }
    var bubbleRadius by remember { mutableFloatStateOf(0.015f) }
    var uploadedPreview by remember { mutableStateOf<Bitmap?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            uploadedPreview = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
        }
    }
    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            uploadedPreview = DocumentAndBackupManager.renderPdfPagesFromUri(context, uri, maxPages = 1).firstOrNull()
        }
    }

    val liveSpec = remember(name, questionCount, optionCount, columns, gridLeft, gridTop, gridRight, gridBottom, bubbleRadius) {
        TemplateCoordinateSpec.buildCustomGrid(
            code = "CUSTOM_${questionCount}${if (optionCount == 4) "D" else "E"}_${System.currentTimeMillis() % 1000}",
            name = name.ifBlank { "Template Kustom" },
            questionCount = questionCount,
            optionCount = optionCount,
            columns = columns,
            gridLeftU = gridLeft,
            gridTopU = gridTop,
            gridRightU = gridRight,
            gridBottomU = gridBottom,
            bubbleRadiusU = bubbleRadius
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isDark) MaleoNavyDarkSurface else MaterialTheme.colorScheme.surface,
        title = { Text("Kalibrasi Template LJS Guru") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Template") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(MaleoIcons.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Foto LJS")
                    }
                    OutlinedButton(
                        onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(MaleoIcons.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PDF LJS")
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.72f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFEDF2F7))
                        .border(1.dp, MaleoSkyGlow.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                ) {
                    uploadedPreview?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Template guru",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.FillBounds
                        )
                    }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val bubbles = liveSpec.generateBubbleCoords()
                        for (b in bubbles) {
                            drawCircle(
                                color = MaleoGreen,
                                radius = (b.radiusU * size.width).coerceAtLeast(3f),
                                center = Offset(b.u * size.width, b.v * size.height),
                                style = Stroke(width = 1.6.dp.toPx())
                            )
                        }
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(20, 30, 40, 50, 100)) { cnt ->
                        FilterChip(
                            selected = questionCount == cnt,
                            onClick = { questionCount = cnt },
                            label = { Text("$cnt") }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = optionCount == 4, onClick = { optionCount = 4 }, label = { Text("A–D") })
                    FilterChip(selected = optionCount == 5, onClick = { optionCount = 5 }, label = { Text("A–E") })
                    FilterChip(selected = columns == 2, onClick = { columns = 2 }, label = { Text("2 Kolom") })
                    FilterChip(selected = columns == 4, onClick = { columns = 4 }, label = { Text("4 Kolom") })
                }

                Text("Batas Kiri (${(gridLeft * 100).toInt()}%) — Kanan (${(gridRight * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium)
                Slider(value = gridLeft, onValueChange = { gridLeft = it.coerceAtMost(gridRight - 0.25f) }, valueRange = 0.04f..0.45f)
                Slider(value = gridRight, onValueChange = { gridRight = it.coerceAtLeast(gridLeft + 0.25f) }, valueRange = 0.50f..0.96f)

                Text("Batas Atas (${(gridTop * 100).toInt()}%) — Bawah (${(gridBottom * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium)
                Slider(value = gridTop, onValueChange = { gridTop = it.coerceAtMost(gridBottom - 0.20f) }, valueRange = 0.10f..0.60f)
                Slider(value = gridBottom, onValueChange = { gridBottom = it.coerceAtLeast(gridTop + 0.20f) }, valueRange = 0.45f..0.96f)

                Text("Radius Bulatan (${"%.3f".format(bubbleRadius)})", style = MaterialTheme.typography.labelMedium)
                Slider(value = bubbleRadius, onValueChange = { bubbleRadius = it }, valueRange = 0.009f..0.022f)
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = MaleoGreen, contentColor = Color.White),
                onClick = { onSave(liveSpec) }
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Simpan Template")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
