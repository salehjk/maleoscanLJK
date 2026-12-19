package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ClassroomEntity
import com.example.data.ExamEntity
import com.example.data.LjsTemplateEntity
import com.example.data.MaleoJsonCodecs
import com.example.data.ScanResultEntity
import com.example.data.SchoolEntity
import com.example.data.TeacherEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MaleoGlassCard
import com.example.ui.components.MaleoIcons
import com.example.ui.components.MaleoPrimaryGreenButton
import com.example.ui.components.MaleoSecondaryNavyButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMaleoDarkTheme
import com.example.ui.theme.MaleoElectricBlue
import com.example.ui.theme.MaleoGold
import com.example.ui.theme.MaleoGoldBright
import com.example.ui.theme.MaleoGoldWarm
import com.example.ui.theme.MaleoGreen
import com.example.ui.theme.MaleoGreenBright
import com.example.ui.theme.MaleoNavyDarkSurface
import com.example.ui.theme.MaleoSkyGlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExamsAndKeysScreen(
    exams: List<ExamEntity>,
    templates: List<LjsTemplateEntity>,
    schools: List<SchoolEntity>,
    teachers: List<TeacherEntity>,
    classrooms: List<ClassroomEntity>,
    scanResults: List<ScanResultEntity>,
    initialKeyExamId: Long? = null,
    onSaveExam: (ExamEntity) -> Unit,
    onDeleteExam: (ExamEntity) -> Unit,
    onSaveKeysAndRegrade: (ExamEntity, Map<Int, String>, Map<Int, Double>, Double) -> Unit,
    onImportKeysUri: (ExamEntity, android.net.Uri) -> Unit,
    onScanAnswerKey: (Long) -> Unit,
    onScanStudentForExam: (Long) -> Unit,
    onClearInitialExamId: () -> Unit
) {
    val isDark = LocalMaleoDarkTheme.current
    var editingKeysExamId by remember(initialKeyExamId) { mutableStateOf(initialKeyExamId) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingExam by remember { mutableStateOf<ExamEntity?>(null) }

    val activeKeyExam = exams.firstOrNull { it.id == editingKeysExamId }
    if (activeKeyExam != null) {
        BackHandler {
            editingKeysExamId = null
            onClearInitialExamId()
        }
        AnswerKeyEditorView(
            exam = activeKeyExam,
            scannedCount = scanResults.count { it.examId == activeKeyExam.id },
            onBack = {
                editingKeysExamId = null
                onClearInitialExamId()
            },
            onSaveKeys = { keys, weights, kkm ->
                onSaveKeysAndRegrade(activeKeyExam, keys, weights, kkm)
            },
            onImportExcel = { uri -> onImportKeysUri(activeKeyExam, uri) },
            onScanKeySheet = { onScanAnswerKey(activeKeyExam.id) }
        )
        return
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingExam = null
                    showCreateDialog = true
                },
                containerColor = MaleoGreen,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("fab_add_exam")
            ) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.cd_tambah))
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Manajemen Ujian & Kunci Jawaban",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "Format LJK dan Jumlah Soal Aktif dipisahkan: satu LJK 50 nomor dapat dipakai untuk ujian 10–50 soal.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (exams.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = MaleoIcons.Assignment,
                        title = "Belum Ada Daftar Ujian",
                        description = "Tambahkan ujian baru, pilih Format LJK dan Jumlah Soal Aktif, lalu atur kunci jawaban atau langsung pindai.",
                        action = {
                            MaleoPrimaryGreenButton(
                                text = "Buat Ujian",
                                icon = Icons.Default.Add,
                                onClick = {
                                    editingExam = null
                                    showCreateDialog = true
                                },
                                modifier = Modifier.fillMaxWidth(0.65f)
                            )
                        }
                    )
                }
            } else {
                items(exams, key = { it.id }) { exam ->
                    val keyCount = MaleoJsonCodecs.decodeAnswerKeys(exam.answerKeysJson)
                        .count { (q, _) -> q in 1..exam.questionCount }
                    val scans = scanResults.count { it.examId == exam.id }
                    val templateName = templates.firstOrNull { it.id == exam.templateId }?.code ?: "LJK"
                    val className = exam.classroomId?.let { id -> classrooms.firstOrNull { it.id == id }?.name }

                    MaleoGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        accentColor = MaleoSkyGlow,
                        cornerRadius = 18.dp,
                        showBottomWave = true
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = exam.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                val sub = listOfNotNull(
                                    exam.subject.takeIf { it.isNotBlank() },
                                    className?.let { "Kelas $it" },
                                    exam.examDate
                                ).joinToString(" • ")
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        editingExam = exam
                                        showCreateDialog = true
                                    },
                                    modifier = Modifier.testTag("edit_exam_${exam.id}")
                                ) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = "Ubah Ujian",
                                        tint = if (isDark) MaleoGoldBright else MaleoElectricBlue
                                    )
                                }
                                IconButton(onClick = { onDeleteExam(exam) }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = stringResource(R.string.cd_hapus),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusPill(
                                text = "LJK ${exam.effectiveTemplateCapacity} ($templateName)",
                                color = if (isDark) MaleoSkyGlow else MaleoElectricBlue
                            )
                            StatusPill(
                                text = "Dinilai ${exam.activeRangeText} (${exam.questionCount} soal)",
                                color = if (isDark) MaleoGoldBright else MaleoGold
                            )
                            StatusPill(
                                text = "Kunci $keyCount/${exam.questionCount}",
                                color = if (keyCount == exam.questionCount) {
                                    if (isDark) MaleoGreenBright else MaleoGreen
                                } else {
                                    if (isDark) MaleoGoldBright else MaleoGold
                                }
                            )
                            StatusPill(
                                text = "Skala 0–100 • KKM ${exam.kkm.toInt()}",
                                color = if (isDark) Color(0xFF9DB8E0) else Color(0xFF475569)
                            )
                        }

                        exam.ignoredRangeText?.let { ignored ->
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Nomor $ignored pada lembar LJK diabaikan otomatis saat pemindaian & penilaian.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MaleoSecondaryNavyButton(
                                text = "Kunci Jawaban",
                                icon = MaleoIcons.Key,
                                onClick = { editingKeysExamId = exam.id },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            )
                            MaleoPrimaryGreenButton(
                                text = "Scan ($scans)",
                                icon = MaleoIcons.DocumentScanner,
                                onClick = { onScanStudentForExam(exam.id) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(76.dp)) }
        }
    }

    if (showCreateDialog) {
        ExamEditorDialog(
            initial = editingExam,
            templates = templates,
            schools = schools,
            teachers = teachers,
            classrooms = classrooms,
            onDismiss = { showCreateDialog = false },
            onConfirm = { newExam ->
                onSaveExam(newExam)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun AnswerKeyEditorView(
    exam: ExamEntity,
    scannedCount: Int,
    onBack: () -> Unit,
    onSaveKeys: (Map<Int, String>, Map<Int, Double>, Double) -> Unit,
    onImportExcel: (android.net.Uri) -> Unit,
    onScanKeySheet: () -> Unit
) {
    val isDark = LocalMaleoDarkTheme.current
    val initialKeys = remember(exam.id, exam.answerKeysJson, exam.questionCount) {
        MaleoJsonCodecs.decodeAnswerKeys(exam.answerKeysJson)
            .filterKeys { it in 1..exam.questionCount }
    }
    val initialWeights = remember(exam.id, exam.weightsJson, exam.questionCount) {
        MaleoJsonCodecs.decodeWeights(exam.weightsJson)
    }

    val keyState = remember(exam.id, exam.answerKeysJson, exam.questionCount) {
        mutableStateMapOf<Int, String>().apply { putAll(initialKeys) }
    }
    val weightState = remember(exam.id, exam.weightsJson, exam.questionCount) {
        mutableStateMapOf<Int, String>().apply {
            (1..exam.questionCount).forEach { q ->
                val w = initialWeights[q] ?: 1.0
                put(q, if (w == 1.0) "1" else w.toString())
            }
        }
    }
    var kkmInput by remember(exam.id, exam.kkm) { mutableStateOf(exam.kkm.toInt().toString()) }
    var showWeightColumn by remember { mutableStateOf(false) }

    val excelPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportExcel(uri)
    }

    val options = listOf("A", "B", "C", "D", "E").take(exam.optionCount)

    Column(modifier = Modifier.fillMaxSize()) {
        // Header Bar Kaca
        MaleoGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            accentColor = MaleoGoldBright,
            cornerRadius = 18.dp,
            contentPadding = PaddingValues(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_kembali),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kunci Jawaban",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "${exam.title} • ${keyState.size}/${exam.questionCount} soal aktif (${exam.activeRangeText})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                MaleoPrimaryGreenButton(
                    text = "Simpan",
                    icon = MaleoIcons.Save,
                    onClick = {
                        val parsedWeights = weightState
                            .filterKeys { it in 1..exam.questionCount }
                            .mapValues { (_, v) ->
                                v.replace(",", ".").toDoubleOrNull()?.coerceAtLeast(0.0) ?: 1.0
                            }
                        val parsedKkm = kkmInput.toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: exam.kkm
                        val filteredKeys = keyState.filterKeys { it in 1..exam.questionCount }
                        onSaveKeys(filteredKeys, parsedWeights, parsedKkm)
                    },
                    modifier = Modifier
                        .height(42.dp)
                        .testTag("save_answer_keys_button")
                )
            }

            if (exam.ignoredRangeText != null) {
                Spacer(Modifier.height(6.dp))
                StatusPill(
                    text = "Format LJK ${exam.effectiveTemplateCapacity} • Dinilai ${exam.activeRangeText} • Diabaikan ${exam.ignoredRangeText}",
                    color = if (isDark) MaleoGoldBright else MaleoGold
                )
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MaleoSecondaryNavyButton(
                    text = "Scan Kunci",
                    icon = MaleoIcons.DocumentScanner,
                    onClick = onScanKeySheet,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                )
                MaleoSecondaryNavyButton(
                    text = "Impor Excel",
                    icon = MaleoIcons.UploadFile,
                    onClick = {
                        excelPicker.launch(
                            arrayOf(
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                "text/csv",
                                "text/comma-separated-values",
                                "*/*"
                            )
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                )
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = kkmInput,
                    onValueChange = { kkmInput = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("KKM") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(104.dp)
                )
                FilterChip(
                    selected = showWeightColumn,
                    onClick = { showWeightColumn = !showWeightColumn },
                    label = { Text("Atur Bobot Soal") }
                )
                if (scannedCount > 0) {
                    Text(
                        text = "Auto-regrade $scannedCount LJS",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isDark) MaleoGreenBright else MaleoGreen
                    )
                }
            }
        }

        // Daftar Nomor Soal Aktif (1..exam.questionCount) & Pilihan Bulatan A-E
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items((1..exam.questionCount).toList(), key = { it }) { qNum ->
                val selected = keyState[qNum]
                MaleoGlassCard(
                    accentColor = if (selected != null) MaleoGoldBright else MaleoSkyGlow,
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = qNum.toString().padStart(2, '0'),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (selected != null && isDark) MaleoGoldBright else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.width(34.dp)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            options.forEach { opt ->
                                val isSel = selected == opt
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSel) {
                                                Brush.verticalGradient(listOf(MaleoGoldBright, MaleoGoldWarm))
                                            } else {
                                                Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                                            }
                                        )
                                        .border(
                                            width = 1.5.dp,
                                            color = if (isSel) Color(0xFFFEF08A) else MaterialTheme.colorScheme.outline,
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            if (isSel) keyState.remove(qNum) else keyState[qNum] = opt
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = opt,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (isSel) Color(0xFF1F1300) else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        if (showWeightColumn) {
                            OutlinedTextField(
                                value = weightState[qNum] ?: "1",
                                onValueChange = { weightState[qNum] = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text("Bobot") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.width(72.dp)
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun ExamEditorDialog(
    initial: ExamEntity?,
    templates: List<LjsTemplateEntity>,
    schools: List<SchoolEntity>,
    teachers: List<TeacherEntity>,
    classrooms: List<ClassroomEntity>,
    onDismiss: () -> Unit,
    onConfirm: (ExamEntity) -> Unit
) {
    val isDark = LocalMaleoDarkTheme.current
    val today = remember { SimpleDateFormat("dd/MM/yyyy", Locale("id", "ID")).format(Date()) }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var subject by remember { mutableStateOf(initial?.subject ?: "") }
    var examDate by remember { mutableStateOf(initial?.examDate ?: today) }
    var kkm by remember { mutableStateOf((initial?.kkm ?: 75.0).toInt().toString()) }
    var selectedTemplateId by remember {
        mutableStateOf(
            initial?.templateId
                ?: templates.firstOrNull { it.questionCount == 50 }?.id
                ?: templates.firstOrNull()?.id
                ?: 0L
        )
    }

    val selectedTemplate = templates.firstOrNull { it.id == selectedTemplateId }
    val templateCapacity = selectedTemplate?.questionCount ?: initial?.effectiveTemplateCapacity ?: 50

    var activeQuestionsInput by remember(initial?.id) {
        mutableStateOf((initial?.questionCount ?: templateCapacity).coerceIn(1, templateCapacity).toString())
    }
    var selectedClassId by remember { mutableStateOf(initial?.classroomId ?: classrooms.firstOrNull()?.id) }
    var selectedSchoolId by remember { mutableStateOf(initial?.schoolId ?: schools.firstOrNull()?.id) }
    var selectedTeacherId by remember { mutableStateOf(initial?.teacherId ?: teachers.firstOrNull()?.id) }

    val parsedActiveCount = (activeQuestionsInput.toIntOrNull() ?: templateCapacity).coerceIn(1, templateCapacity)
    val presetChoices = remember(templateCapacity) {
        val candidates = when {
            templateCapacity <= 20 -> listOf(10, 15, 20)
            templateCapacity <= 50 -> listOf(10, 20, 25, 30, 35, 40, 50)
            else -> listOf(20, 30, 40, 50, 60, 75, 80, 100)
        }
        (candidates.filter { it <= templateCapacity } + templateCapacity).distinct().sorted()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isDark) MaleoNavyDarkSurface else MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = if (initial == null) "Buat Ujian Baru" else "Ubah Pengaturan Ujian",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Judul Ujian (mis. UAS IPA Terpadu)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("exam_title_input")
                )
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Mata Pelajaran") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = examDate,
                        onValueChange = { examDate = it },
                        label = { Text("Tanggal") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = kkm,
                        onValueChange = { kkm = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("KKM") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(96.dp)
                    )
                }

                // 1. Format LJK (Kapasitas Template Fisik)
                Text(
                    text = "Format LJK (Kapasitas Lembar)",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (isDark) MaleoSkyGlow else MaleoElectricBlue
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(templates, key = { it.id }) { tpl ->
                        FilterChip(
                            selected = selectedTemplateId == tpl.id,
                            onClick = {
                                selectedTemplateId = tpl.id
                                val currentVal = activeQuestionsInput.toIntOrNull()
                                if (currentVal == null || currentVal > tpl.questionCount) {
                                    activeQuestionsInput = tpl.questionCount.toString()
                                }
                            },
                            label = { Text("${tpl.questionCount} Nomor (${tpl.code})") }
                        )
                    }
                }

                // 2. Jumlah Soal Aktif (Terpisah dari Format LJK)
                Text(
                    text = "Jumlah Soal Aktif (1–$templateCapacity)",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (isDark) MaleoGoldBright else MaleoGold
                )
                OutlinedTextField(
                    value = activeQuestionsInput,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }
                        val num = digits.toIntOrNull()
                        activeQuestionsInput = when {
                            digits.isEmpty() -> ""
                            num != null && num > templateCapacity -> templateCapacity.toString()
                            else -> digits
                        }
                    },
                    label = { Text("Jumlah Soal Ujian Aktif (maks. $templateCapacity)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("exam_active_questions_input")
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(presetChoices) { preset ->
                        FilterChip(
                            selected = parsedActiveCount == preset,
                            onClick = { activeQuestionsInput = preset.toString() },
                            label = { Text("$preset Soal") }
                        )
                    }
                }

                // Ringkasan Penilaian Langsung (sesuai spesifikasi pengguna)
                MaleoGlassCard(
                    accentColor = MaleoGoldBright,
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Text(
                        text = "Ringkasan Penilaian",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (isDark) MaleoGoldBright else MaleoGold
                    )
                    Spacer(Modifier.height(4.dp))
                    SummarySpecRow("Format LJK", "$templateCapacity Nomor")
                    SummarySpecRow("Jumlah Soal Aktif", "$parsedActiveCount Soal")
                    SummarySpecRow("Nomor Dinilai", "1–$parsedActiveCount")
                    SummarySpecRow(
                        "Nomor Diabaikan",
                        if (parsedActiveCount < templateCapacity) "${parsedActiveCount + 1}–$templateCapacity (tidak dihitung)" else "Tidak ada"
                    )
                    SummarySpecRow("Skala Nilai", "0–100  (Benar ÷ $parsedActiveCount × 100)")
                }

                if (classrooms.isNotEmpty()) {
                    Text("Kelas", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(classrooms, key = { it.id }) { cls ->
                            FilterChip(
                                selected = selectedClassId == cls.id,
                                onClick = { selectedClassId = cls.id },
                                label = { Text(cls.name) }
                            )
                        }
                    }
                }

                if (schools.isNotEmpty()) {
                    Text("Sekolah", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(schools, key = { it.id }) { s ->
                            FilterChip(
                                selected = selectedSchoolId == s.id,
                                onClick = { selectedSchoolId = s.id },
                                label = { Text(s.name) }
                            )
                        }
                    }
                }

                if (teachers.isNotEmpty()) {
                    Text("Guru Pengampu", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(teachers, key = { it.id }) { t ->
                            FilterChip(
                                selected = selectedTeacherId == t.id,
                                onClick = { selectedTeacherId = t.id },
                                label = { Text(t.name) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank() && selectedTemplateId != 0L && parsedActiveCount >= 1,
                colors = ButtonDefaults.buttonColors(containerColor = MaleoGreen, contentColor = Color.White),
                onClick = {
                    val tpl = templates.firstOrNull { it.id == selectedTemplateId } ?: return@Button
                    val safeActive = parsedActiveCount.coerceIn(1, tpl.questionCount)
                    onConfirm(
                        ExamEntity(
                            id = initial?.id ?: 0,
                            title = title.trim(),
                            subject = subject.trim().ifBlank { "Umum" },
                            examDate = examDate.trim().ifBlank { today },
                            schoolId = selectedSchoolId,
                            teacherId = selectedTeacherId,
                            classroomId = selectedClassId,
                            templateId = tpl.id,
                            templateCapacity = tpl.questionCount,
                            questionCount = safeActive,
                            optionCount = tpl.optionCount,
                            kkm = kkm.toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: 75.0,
                            answerKeysJson = initial?.answerKeysJson ?: "{}",
                            weightsJson = initial?.weightsJson ?: "{}",
                            createdAt = initial?.createdAt ?: System.currentTimeMillis()
                        )
                    )
                },
                modifier = Modifier.testTag("confirm_save_exam_button")
            ) {
                Text("Simpan Ujian")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun SummarySpecRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.5.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.SemiBold
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
