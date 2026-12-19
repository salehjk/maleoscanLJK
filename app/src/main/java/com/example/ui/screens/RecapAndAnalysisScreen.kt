package com.example.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ExamEntity
import com.example.data.MaleoJsonCodecs
import com.example.data.ScanResultEntity
import com.example.omr.BubbleStatus
import com.example.omr.QuestionDetection
import com.example.omr.ScoringEngine
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MaleoGlassCard
import com.example.ui.components.MaleoIcons
import com.example.ui.components.MaleoPrimaryGreenButton
import com.example.ui.components.MaleoSecondaryNavyButton
import com.example.ui.components.ScoreDistributionBarChart
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMaleoDarkTheme
import com.example.ui.theme.MaleoElectricBlue
import com.example.ui.theme.MaleoGold
import com.example.ui.theme.MaleoGoldBright
import com.example.ui.theme.MaleoGreen
import com.example.ui.theme.MaleoGreenBright
import com.example.ui.theme.MaleoNavy
import com.example.ui.theme.MaleoSkyGlow
import com.example.ui.theme.StatusBenar
import com.example.ui.theme.StatusGanda
import com.example.ui.theme.StatusKosong
import com.example.ui.theme.StatusMeragukan
import com.example.ui.theme.StatusSalah
import java.io.File

@Composable
fun RecapAndAnalysisScreen(
    exams: List<ExamEntity>,
    allScanResults: List<ScanResultEntity>,
    initialTab: Int = 0, // 0 = Rekap Nilai, 1 = Analisis Butir Soal
    onExportExcel: (ExamEntity, Uri) -> Unit,
    onExportCsv: (ExamEntity, Uri) -> Unit,
    onExportPdf: (ExamEntity, Uri) -> Unit,
    onDeleteScanResult: (ScanResultEntity) -> Unit,
    onUpdateSavedScan: (ScanResultEntity, ExamEntity, List<QuestionDetection>, Long?, String, String, String) -> Unit
) {
    val isDark = LocalMaleoDarkTheme.current
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var selectedExamId by remember(exams) { mutableStateOf(exams.firstOrNull()?.id) }
    var inspectingScanId by remember { mutableStateOf<Long?>(null) }

    val activeExam = exams.firstOrNull { it.id == selectedExamId } ?: exams.firstOrNull()
    val inspectingScan = allScanResults.firstOrNull { it.id == inspectingScanId }

    if (activeExam != null && inspectingScan != null) {
        BackHandler { inspectingScanId = null }
        SavedScanDetailEditor(
            exam = activeExam,
            scan = inspectingScan,
            onBack = { inspectingScanId = null },
            onSave = { updatedDets, name, nis, cls ->
                onUpdateSavedScan(inspectingScan, activeExam, updatedDets, inspectingScan.studentId, name, nis, cls)
                inspectingScanId = null
            }
        )
        return
    }

    val examResults = remember(allScanResults, activeExam?.id) {
        if (activeExam == null) emptyList()
        else allScanResults.filter { it.examId == activeExam.id }.sortedByDescending { it.score }
    }

    val excelLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri -> if (uri != null && activeExam != null) onExportExcel(activeExam, uri) }

    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> if (uri != null && activeExam != null) onExportCsv(activeExam, uri) }

    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri -> if (uri != null && activeExam != null) onExportPdf(activeExam, uri) }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = "Rekap Nilai & Analisis Butir",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
            )
            if (activeExam != null) {
                Spacer(Modifier.height(4.dp))
                StatusPill(
                    text = "LJK ${activeExam.effectiveTemplateCapacity} Nomor • Soal Aktif ${activeExam.activeRangeText} (${activeExam.questionCount} soal) • Skala 0–100",
                    color = if (isDark) MaleoGoldBright else MaleoGold
                )
            }
            if (exams.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(exams, key = { it.id }) { ex ->
                        FilterChip(
                            selected = ex.id == activeExam?.id,
                            onClick = { selectedExamId = ex.id },
                            label = { Text(ex.title) }
                        )
                    }
                }
            }
        }

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.Transparent,
            contentColor = if (isDark) MaleoGoldBright else MaterialTheme.colorScheme.primary,
            indicator = { tabPositions ->
                if (selectedTab < tabPositions.size) {
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = if (isDark) MaleoGoldBright else MaterialTheme.colorScheme.primary
                    )
                }
            }
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Rekap Nilai", fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Analisis Butir Soal", fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium) }
            )
        }

        if (activeExam == null) {
            Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                EmptyStateCard(
                    icon = MaleoIcons.Assessment,
                    title = "Belum Ada Ujian",
                    description = "Buat ujian dan pindai LJS siswa untuk melihat statistik nilai dan analisis butir soal."
                )
            }
            return
        }

        if (selectedTab == 0) {
            GradeRecapTabContent(
                exam = activeExam,
                results = examResults,
                onExportExcel = { excelLauncher.launch("Rekap_${activeExam.title.replace(" ", "_")}.xlsx") },
                onExportCsv = { csvLauncher.launch("Rekap_${activeExam.title.replace(" ", "_")}.csv") },
                onExportPdf = { pdfLauncher.launch("Laporan_${activeExam.title.replace(" ", "_")}.pdf") },
                onInspectScan = { inspectingScanId = it.id },
                onDeleteScan = onDeleteScanResult
            )
        } else {
            ItemAnalysisTabContent(
                exam = activeExam,
                results = examResults
            )
        }
    }
}

@Composable
private fun GradeRecapTabContent(
    exam: ExamEntity,
    results: List<ScanResultEntity>,
    onExportExcel: () -> Unit,
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit,
    onInspectScan: (ScanResultEntity) -> Unit,
    onDeleteScan: (ScanResultEntity) -> Unit
) {
    val isDark = LocalMaleoDarkTheme.current
    val stats = remember(results, exam.kkm) {
        ScoringEngine.computeExamStatistics(results.map { it.score }, exam.kkm)
    }
    var search by remember { mutableStateOf("") }
    var filterStatus by remember { mutableStateOf("SEMUA") }

    val filtered = remember(results, search, filterStatus) {
        results.filter { r ->
            val matchQuery = search.isBlank() ||
                r.studentName.contains(search, ignoreCase = true) ||
                r.studentNis.contains(search, ignoreCase = true)
            val matchStatus = when (filterStatus) {
                "TUNTAS" -> r.passed
                "BELUM" -> !r.passed
                "RAGU" -> r.doubtfulCount > 0 || r.doubleCount > 0
                else -> true
            }
            matchQuery && matchStatus
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Statistik & Grafik Distribusi Nilai
        item {
            MaleoGlassCard(
                accentColor = MaleoSkyGlow,
                cornerRadius = 18.dp,
                showBottomWave = true
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatBadge("Peserta", stats.totalParticipants.toString(), if (isDark) MaleoSkyGlow else MaleoElectricBlue)
                    StatBadge("Rata-rata", "%.1f".format(stats.averageScore), if (isDark) MaleoGreenBright else MaleoGreen)
                    StatBadge("Tertinggi", "%.1f".format(stats.highestScore), if (isDark) MaleoGoldBright else MaleoGold)
                    StatBadge("Terendah", "%.1f".format(stats.lowestScore), StatusSalah)
                }
                Spacer(Modifier.height(12.dp))
                ScoreDistributionBarChart(buckets = stats.scoreBuckets)
            }
        }

        // Bar Ekspor Excel, CSV, PDF
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MaleoPrimaryGreenButton(
                    text = "Excel",
                    icon = MaleoIcons.TableChart,
                    onClick = onExportExcel,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("export_excel_btn")
                )
                MaleoSecondaryNavyButton(
                    text = "CSV",
                    icon = MaleoIcons.Download,
                    onClick = onExportCsv,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("export_csv_btn")
                )
                MaleoSecondaryNavyButton(
                    text = "PDF",
                    icon = MaleoIcons.PictureAsPdf,
                    iconTint = MaleoGoldBright,
                    onClick = onExportPdf,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("export_pdf_btn")
                )
            }
        }

        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Cari nama siswa / NIS...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val filters = listOf("SEMUA" to "Semua", "TUNTAS" to "Tuntas", "BELUM" to "Belum Tuntas", "RAGU" to "Perlu Cek")
                items(filters) { (key, label) ->
                    FilterChip(selected = filterStatus == key, onClick = { filterStatus = key }, label = { Text(label) })
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = MaleoIcons.Assessment,
                    title = "Belum Ada Hasil Pindaian",
                    description = "Pindai lembar jawaban siswa pada ujian ini untuk melihat rekap nilai otomatis berdasarkan ${exam.questionCount} soal aktif."
                )
            }
        } else {
            items(filtered, key = { it.id }) { res ->
                MaleoGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentColor = if (res.passed) MaleoGreenBright else StatusSalah,
                    cornerRadius = 16.dp,
                    contentPadding = PaddingValues(14.dp),
                    onClick = { onInspectScan(res) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(res.studentName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Text(
                                text = listOfNotNull(
                                    res.studentNis.takeIf { it.isNotBlank() }?.let { "NIS $it" },
                                    res.studentClass.takeIf { it.isNotBlank() }?.let { "Kelas $it" },
                                    "B:${res.correctCount}/${exam.questionCount} S:${res.wrongCount} K:${res.emptyCount}"
                                ).joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (res.doubtfulCount > 0 || res.doubleCount > 0) {
                                Spacer(Modifier.height(4.dp))
                                StatusPill(
                                    text = "Ragu: ${res.doubtfulCount} • Ganda: ${res.doubleCount}",
                                    color = StatusMeragukan
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "%.1f".format(res.score),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (res.passed) {
                                    if (isDark) MaleoGreenBright else StatusBenar
                                } else StatusSalah
                            )
                            StatusPill(
                                text = if (res.passed) "Tuntas" else "Belum",
                                color = if (res.passed) {
                                    if (isDark) MaleoGreenBright else StatusBenar
                                } else StatusSalah
                            )
                        }
                        IconButton(onClick = { onDeleteScan(res) }) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.cd_hapus), tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun ItemAnalysisTabContent(
    exam: ExamEntity,
    results: List<ScanResultEntity>
) {
    val isDark = LocalMaleoDarkTheme.current
    val keys = remember(exam.answerKeysJson) { MaleoJsonCodecs.decodeAnswerKeys(exam.answerKeysJson) }
    val labels = remember(exam.optionCount) { listOf("A", "B", "C", "D", "E").take(exam.optionCount) }
    val analysis = remember(results, keys, exam.questionCount) {
        ScoringEngine.computeItemAnalysis(
            totalQuestions = exam.questionCount,
            optionLabels = labels,
            answerKeys = keys,
            studentResults = results.map { it.score to MaleoJsonCodecs.decodeDetections(it.detailsJson) }
        )
    }

    val hardest = remember(analysis, results) {
        if (results.isEmpty()) null else analysis.minByOrNull { it.difficultyIndex }
    }
    val easiest = remember(analysis, results) {
        if (results.isEmpty()) null else analysis.maxByOrNull { it.difficultyIndex }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (results.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = MaleoIcons.Analytics,
                    title = "Belum Ada Data Analisis Butir",
                    description = "Setelah minimal satu LJS siswa dipindai, Maleo Scan otomatis menghitung tingkat kesukaran, daya pembeda, dan sebaran opsi untuk soal aktif ${exam.activeRangeText}."
                )
            }
            return@LazyColumn
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MaleoGlassCard(
                    modifier = Modifier.weight(1f),
                    accentColor = MaleoGreenBright,
                    cornerRadius = 16.dp,
                    showBottomWave = true,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Text("Soal Termudah", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = easiest?.let { "No. ${it.questionNumber}" } ?: "-",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                        color = if (isDark) MaleoGreenBright else StatusBenar
                    )
                    Text(
                        text = easiest?.let { "Benar ${(it.difficultyIndex * 100).toInt()}%" } ?: "",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                MaleoGlassCard(
                    modifier = Modifier.weight(1f),
                    accentColor = StatusSalah,
                    cornerRadius = 16.dp,
                    showBottomWave = true,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Text("Soal Tersulit", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = hardest?.let { "No. ${it.questionNumber}" } ?: "-",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                        color = StatusSalah
                    )
                    Text(
                        text = hardest?.let { "Benar ${(it.difficultyIndex * 100).toInt()}%" } ?: "",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        items(analysis, key = { it.questionNumber }) { item ->
            val diffColor = when (item.difficultyCategory) {
                "Mudah" -> if (isDark) MaleoGreenBright else StatusBenar
                "Sedang" -> if (isDark) MaleoGoldBright else MaleoGold
                else -> StatusSalah
            }
            MaleoGlassCard(
                accentColor = diffColor,
                cornerRadius = 16.dp,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Soal #${item.questionNumber.toString().padStart(2, '0')}  •  Kunci: ${item.answerKey.ifBlank { "-" }}",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold)
                    )
                    StatusPill(text = "${item.difficultyCategory} (P=${"%.2f".format(item.difficultyIndex)})", color = diffColor)
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { item.difficultyIndex.toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = diffColor
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    labels.forEach { opt ->
                        val cnt = item.optionDistribution[opt] ?: 0
                        val isKey = opt == item.answerKey
                        Text(
                            text = "$opt:$cnt",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isKey) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = if (isKey) {
                                if (isDark) MaleoGreenBright else StatusBenar
                            } else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "D=${"%.2f".format(item.discriminationIndex)} (${item.discriminationCategory})",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isDark) MaleoSkyGlow else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun SavedScanDetailEditor(
    exam: ExamEntity,
    scan: ScanResultEntity,
    onBack: () -> Unit,
    onSave: (List<QuestionDetection>, String, String, String) -> Unit
) {
    val isDark = LocalMaleoDarkTheme.current
    var studentName by remember(scan.id) { mutableStateOf(scan.studentName) }
    var studentNis by remember(scan.id) { mutableStateOf(scan.studentNis) }
    var studentClass by remember(scan.id) { mutableStateOf(scan.studentClass) }
    var detections by remember(scan.id, exam.questionCount) {
        mutableStateOf(
            MaleoJsonCodecs.decodeDetections(scan.detailsJson)
                .filter { it.questionNumber in 1..exam.questionCount }
        )
    }
    val overlayBitmap = remember(scan.overlayImagePath) {
        if (scan.overlayImagePath.isNotBlank() && File(scan.overlayImagePath).exists()) {
            BitmapFactory.decodeFile(scan.overlayImagePath)
        } else null
    }
    val options = listOf("A", "B", "C", "D", "E").take(exam.optionCount)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_kembali))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Koreksi Manual LJS", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                    Text(
                        text = "Dinilai: ${exam.activeRangeText} (Format LJK ${exam.effectiveTemplateCapacity})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                MaleoPrimaryGreenButton(
                    text = "Simpan",
                    icon = MaleoIcons.Save,
                    onClick = { onSave(detections, studentName, studentNis, studentClass) },
                    modifier = Modifier.height(42.dp)
                )
            }
        }

        if (overlayBitmap != null) {
            item {
                MaleoGlassCard(
                    accentColor = MaleoSkyGlow,
                    cornerRadius = 16.dp,
                    contentPadding = PaddingValues(10.dp)
                ) {
                    Image(
                        bitmap = overlayBitmap.asImageBitmap(),
                        contentDescription = "Foto overlay LJS tersimpan",
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(overlayBitmap.width.toFloat() / overlayBitmap.height.coerceAtLeast(1).toFloat())
                            .clip(RoundedCornerShape(10.dp)),
                        contentScale = ContentScale.Fit
                    )
                }
            }
        }

        item {
            MaleoGlassCard(
                accentColor = MaleoSkyGlow,
                cornerRadius = 16.dp,
                contentPadding = PaddingValues(14.dp)
            ) {
                OutlinedTextField(
                    value = studentName,
                    onValueChange = { studentName = it },
                    label = { Text("Nama Siswa") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = studentNis, onValueChange = { studentNis = it }, label = { Text("NIS") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = studentClass, onValueChange = { studentClass = it }, label = { Text("Kelas") }, singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        }

        items(detections, key = { it.questionNumber }) { q ->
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
                    Column(modifier = Modifier.width(66.dp)) {
                        Text(
                            text = "#${q.questionNumber.toString().padStart(2, '0')}",
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold)
                        )
                        Text(q.status.labelId, style = MaterialTheme.typography.labelMedium, color = badgeColor)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        options.forEach { opt ->
                            val isSel = q.detectedOption == opt
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (isSel) badgeColor else Color.Transparent)
                                    .border(1.2.dp, if (isSel) badgeColor else MaterialTheme.colorScheme.outline, CircleShape)
                                    .clickable {
                                        val nextOpt = if (isSel) null else opt
                                        detections = detections.map {
                                            if (it.questionNumber == q.questionNumber) {
                                                it.copy(
                                                    detectedOption = nextOpt,
                                                    markedOptions = if (nextOpt == null) emptyList() else listOf(nextOpt),
                                                    isManualOverride = true
                                                )
                                            } else it
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = opt,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBadge(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
            color = color
        )
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
