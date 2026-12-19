package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.PointF
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppSettings
import com.example.data.ClassroomEntity
import com.example.data.DocumentAndBackupManager
import com.example.data.ExamEntity
import com.example.data.LjsTemplateEntity
import com.example.data.MaleoDatabase
import com.example.data.MaleoJsonCodecs
import com.example.data.MaleoRepository
import com.example.data.ScanResultEntity
import com.example.data.SchoolEntity
import com.example.data.SettingsStore
import com.example.data.StudentEntity
import com.example.data.TeacherEntity
import com.example.data.ThemeMode
import com.example.data.XlsxCodec
import com.example.omr.BubbleClassifier
import com.example.omr.BubbleStatus
import com.example.omr.LjsPdfGenerator
import com.example.omr.MaleoOmrEngine
import com.example.omr.OmrOverlayRenderer
import com.example.omr.OmrScanOutput
import com.example.omr.OmrThresholds
import com.example.omr.QuestionDetection
import com.example.omr.ScoreSummary
import com.example.omr.ScoringEngine
import com.example.omr.TemplateCoordinateSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class ScanTargetMode {
    STUDENT_SHEET,
    ANSWER_KEY_SHEET
}

data class ActiveScanSession(
    val isProcessing: Boolean = false,
    val progressLabel: String = "",
    val mode: ScanTargetMode = ScanTargetMode.STUDENT_SHEET,
    val selectedExamId: Long? = null,
    val scanOutput: OmrScanOutput? = null,
    val scoreSummary: ScoreSummary? = null,
    val selectedStudentId: Long? = null,
    val studentNameInput: String = "",
    val studentNisInput: String = "",
    val studentClassInput: String = "",
    val batchCountInSession: Int = 0,
    val pendingPdfQueue: List<Bitmap> = emptyList(),
    val currentPdfIndex: Int = 0
)

class MaleoViewModel(application: Application) : AndroidViewModel(application) {

    private val database = MaleoDatabase.getInstance(application)
    private val repository = MaleoRepository(database.maleoDao())
    private val settingsStore = SettingsStore(application)

    val schools: StateFlow<List<SchoolEntity>> = repository.schools
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val teachers: StateFlow<List<TeacherEntity>> = repository.teachers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val classrooms: StateFlow<List<ClassroomEntity>> = repository.classrooms
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val students: StateFlow<List<StudentEntity>> = repository.students
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val templates: StateFlow<List<LjsTemplateEntity>> = repository.templates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val exams: StateFlow<List<ExamEntity>> = repository.exams
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allScanResults: StateFlow<List<ScanResultEntity>> = repository.allScanResults
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val appSettings: StateFlow<AppSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    private val _scanSession = MutableStateFlow(ActiveScanSession())
    val scanSession: StateFlow<ActiveScanSession> = _scanSession.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _openCvStatus = MutableStateFlow(false)
    val openCvStatus: StateFlow<Boolean> = _openCvStatus.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureBuiltInTemplatesSeeded()
            _openCvStatus.value = MaleoOmrEngine.ensureOpenCvLoaded()
        }
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun clearMessage() {
        _snackbarMessage.value = null
    }

    // --- Pengaturan Tema & Ambang Batas OMR ---
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsStore.setThemeMode(mode) }
    }

    fun updateOmrThresholds(thresholds: OmrThresholds) {
        viewModelScope.launch {
            settingsStore.updateThresholds(thresholds)
            showMessage("Kalibrasi sensitivitas OMR berhasil disimpan.")
        }
    }

    // --- CRUD Sekolah, Guru, Kelas, Siswa ---
    fun saveSchool(school: SchoolEntity) {
        viewModelScope.launch {
            repository.saveSchool(school)
            showMessage("Data sekolah tersimpan.")
        }
    }

    fun deleteSchool(school: SchoolEntity) {
        viewModelScope.launch {
            repository.deleteSchool(school)
            showMessage("Sekolah dihapus.")
        }
    }

    fun saveTeacher(teacher: TeacherEntity) {
        viewModelScope.launch {
            repository.saveTeacher(teacher)
            showMessage("Data guru tersimpan.")
        }
    }

    fun deleteTeacher(teacher: TeacherEntity) {
        viewModelScope.launch {
            repository.deleteTeacher(teacher)
            showMessage("Data guru dihapus.")
        }
    }

    fun saveClassroom(classroom: ClassroomEntity) {
        viewModelScope.launch {
            repository.saveClassroom(classroom)
            showMessage("Kelas ${classroom.name} tersimpan.")
        }
    }

    fun deleteClassroom(classroom: ClassroomEntity) {
        viewModelScope.launch {
            repository.deleteClassroom(classroom)
            showMessage("Kelas dihapus.")
        }
    }

    fun saveStudent(student: StudentEntity) {
        viewModelScope.launch {
            repository.saveStudent(student)
            showMessage("Siswa ${student.name} tersimpan.")
        }
    }

    fun deleteStudent(student: StudentEntity) {
        viewModelScope.launch {
            repository.deleteStudent(student)
            showMessage("Siswa dihapus.")
        }
    }

    /**
     * Impor data siswa dari Excel (.xlsx) atau CSV.
     * Format kolom: [NIS, Nama, Kelas] atau [Nama, NIS].
     */
    fun importStudentsFromUri(uri: Uri, defaultClassroomId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val resolver = getApplication<Application>().contentResolver
                val rows = resolver.openInputStream(uri)?.use { stream ->
                    XlsxCodec.readSpreadsheet(stream, uri.lastPathSegment.orEmpty())
                }.orEmpty()

                if (rows.isEmpty()) {
                    showMessage("File kosong atau format tidak dikenali.")
                    return@launch
                }

                // Cek apakah baris pertama adalah header
                val firstRowJoined = rows.first().joinToString(" ").lowercase()
                val startIndex = if (firstRowJoined.contains("nama") || firstRowJoined.contains("nis")) 1 else 0

                val existingClasses = classrooms.value.associateBy { it.name.trim().lowercase() }.toMutableMap()
                val toInsert = mutableListOf<StudentEntity>()

                for (i in startIndex until rows.size) {
                    val cols = rows[i]
                    if (cols.isEmpty() || cols.all { it.isBlank() }) continue
                    val nis = cols.getOrNull(0)?.trim().orEmpty()
                    val name = cols.getOrNull(1)?.trim().orEmpty().ifBlank { nis }
                    val className = cols.getOrNull(2)?.trim().orEmpty()

                    val targetClassId = if (className.isNotBlank()) {
                        val key = className.lowercase()
                        existingClasses[key]?.id ?: run {
                            val newId = repository.saveClassroom(ClassroomEntity(name = className))
                            val created = ClassroomEntity(id = newId, name = className)
                            existingClasses[key] = created
                            newId
                        }
                    } else {
                        defaultClassroomId
                    }

                    if (name.isNotBlank()) {
                        toInsert.add(
                            StudentEntity(
                                nis = if (cols.size >= 2) nis else "",
                                name = name,
                                classroomId = targetClassId
                            )
                        )
                    }
                }

                if (toInsert.isNotEmpty()) {
                    repository.saveStudents(toInsert)
                    showMessage("Berhasil mengimpor ${toInsert.size} data siswa dari Excel/CSV.")
                } else {
                    showMessage("Tidak ada baris siswa yang valid ditemukan.")
                }
            } catch (e: Exception) {
                showMessage("Gagal mengimpor siswa: ${e.localizedMessage ?: "format file tidak sesuai"}")
            }
        }
    }

    // --- Template LJS & PDF Generator ---
    fun exportTemplatePdfToUri(
        template: LjsTemplateEntity,
        uri: Uri,
        examTitle: String = "LEMBAR JAWABAN SCAN (LJS)",
        subtitle: String = "UJIAN SEKOLAH",
        schoolName: String = schools.value.firstOrNull()?.name.orEmpty(),
        subject: String = ""
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val spec = TemplateCoordinateSpec.fromJson(template.specJson)
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    LjsPdfGenerator.generatePdf(
                        spec = spec,
                        header = LjsPdfGenerator.SheetHeaderInfo(
                            title = examTitle,
                            subtitle = subtitle,
                            schoolName = schoolName,
                            footerSubject = subject
                        ),
                        outputStream = out
                    )
                }
                showMessage("Template PDF A4 (${template.code}) berhasil disimpan.")
            } catch (e: Exception) {
                showMessage("Gagal menyimpan PDF template: ${e.localizedMessage}")
            }
        }
    }

    fun saveCustomTemplate(spec: TemplateCoordinateSpec) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveCustomTemplate(spec)
            showMessage("Template kustom '${spec.name}' tersimpan & siap dipindai.")
        }
    }

    fun deleteCustomTemplate(template: LjsTemplateEntity) {
        viewModelScope.launch {
            repository.deleteTemplate(template)
            showMessage("Template kustom dihapus.")
        }
    }

    // --- Manajemen Ujian & Kunci Jawaban (dengan Koreksi Ulang Otomatis) ---
    fun saveExam(exam: ExamEntity, onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            val (id, regraded) = repository.saveExamAndRegradeIfNeeded(exam)
            val regradeNote = if (regraded > 0) " ($regraded lembar dikoreksi ulang otomatis)" else ""
            showMessage("Ujian '${exam.title}' tersimpan$regradeNote.")
            withContext(Dispatchers.Main) { onSaved(id) }
        }
    }

    fun deleteExam(exam: ExamEntity) {
        viewModelScope.launch {
            repository.deleteExam(exam)
            showMessage("Ujian '${exam.title}' dan hasil pindaiannya dihapus.")
        }
    }

    fun updateExamAnswerKeysAndRegrade(
        exam: ExamEntity,
        keys: Map<Int, String>,
        weights: Map<Int, Double>,
        kkm: Double = exam.kkm
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val regradedCount = repository.updateExamKeysAndRegrade(exam, keys, weights, kkm)
            val suffix = if (regradedCount > 0) " ($regradedCount lembar dikoreksi ulang otomatis)" else ""
            showMessage("Kunci jawaban tersimpan$suffix.")
        }
    }

    /**
     * Impor kunci jawaban dari Excel (.xlsx) atau CSV.
     * Format kolom: [Nomor, Kunci, Bobot (opsional)].
     */
    fun importAnswerKeysFromUri(exam: ExamEntity, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val rows = getApplication<Application>().contentResolver.openInputStream(uri)?.use {
                    XlsxCodec.readSpreadsheet(it, uri.lastPathSegment.orEmpty())
                }.orEmpty()
                val validOpts = listOf("A", "B", "C", "D", "E").take(exam.optionCount).toSet()
                val keys = MaleoJsonCodecs.decodeAnswerKeys(exam.answerKeysJson).toMutableMap()
                val weights = MaleoJsonCodecs.decodeWeights(exam.weightsJson).toMutableMap()
                var imported = 0

                for (row in rows) {
                    val qNum = row.getOrNull(0)?.trim()?.toIntOrNull() ?: continue
                    val opt = row.getOrNull(1)?.trim()?.uppercase() ?: continue
                    if (qNum in 1..exam.questionCount && opt in validOpts) {
                        keys[qNum] = opt
                        row.getOrNull(2)?.trim()?.replace(",", ".")?.toDoubleOrNull()?.let { w ->
                            if (w > 0.0) weights[qNum] = w
                        }
                        imported++
                    }
                }
                if (imported > 0) {
                    val regraded = repository.updateExamKeysAndRegrade(exam, keys, weights, exam.kkm)
                    showMessage("Berhasil impor $imported kunci jawaban ($regraded lembar dikoreksi ulang).")
                } else {
                    showMessage("Tidak ada kunci valid. Gunakan kolom: Nomor, Kunci (A-E), Bobot.")
                }
            } catch (e: Exception) {
                showMessage("Gagal mengimpor kunci jawaban: ${e.localizedMessage}")
            }
        }
    }

    // --- Mesin Pemindai OMR (Kamera, Galeri, PDF) ---
    fun prepareScanSession(examId: Long?, mode: ScanTargetMode = ScanTargetMode.STUDENT_SHEET) {
        _scanSession.update {
            it.copy(
                selectedExamId = examId ?: it.selectedExamId ?: exams.value.firstOrNull()?.id,
                mode = mode,
                scanOutput = null,
                scoreSummary = null
            )
        }
    }

    fun clearActiveScanPreview() {
        _scanSession.update {
            it.copy(
                scanOutput = null,
                scoreSummary = null,
                selectedStudentId = null,
                studentNameInput = "",
                studentNisInput = "",
                studentClassInput = ""
            )
        }
    }

    fun scanBitmap(bitmap: Bitmap, examId: Long, mode: ScanTargetMode, manualCorners: List<PointF>? = null) {
        viewModelScope.launch(Dispatchers.Default) {
            _scanSession.update {
                it.copy(
                    isProcessing = true,
                    progressLabel = "Mendeteksi sudut LJS & membaca bulatan OMR...",
                    selectedExamId = examId,
                    mode = mode
                )
            }

            try {
                val exam = exams.value.firstOrNull { it.id == examId }
                val allSpecs = repository.getAllTemplateSpecs()
                val defaultSpec = exam?.let { repository.getTemplateSpecById(it.templateId) }
                    ?: allSpecs.firstOrNull()
                    ?: TemplateCoordinateSpec.standard50(5)

                val answerKeys = if (mode == ScanTargetMode.STUDENT_SHEET && exam != null) {
                    MaleoJsonCodecs.decodeAnswerKeys(exam.answerKeysJson)
                } else {
                    emptyMap()
                }
                val weights = if (exam != null) MaleoJsonCodecs.decodeWeights(exam.weightsJson) else emptyMap()

                val output = MaleoOmrEngine.scanSheet(
                    source = bitmap,
                    defaultSpec = defaultSpec,
                    availableTemplates = allSpecs,
                    answerKeys = answerKeys,
                    thresholds = appSettings.value.thresholds,
                    manualCorners = manualCorners,
                    activeQuestionCount = exam?.questionCount
                )

                val summary = if (mode == ScanTargetMode.STUDENT_SHEET && exam != null) {
                    ScoringEngine.gradeDetections(
                        detections = output.questions,
                        answerKeys = answerKeys,
                        questionWeights = weights,
                        totalQuestions = exam.questionCount,
                        kkm = exam.kkm
                    )
                } else {
                    null
                }

                val defaultClass = exam?.classroomId?.let { cid ->
                    classrooms.value.firstOrNull { it.id == cid }?.name
                }.orEmpty()

                _scanSession.update {
                    it.copy(
                        isProcessing = false,
                        progressLabel = "",
                        scanOutput = output,
                        scoreSummary = summary,
                        studentClassInput = defaultClass
                    )
                }
            } catch (e: Exception) {
                _scanSession.update { it.copy(isProcessing = false, progressLabel = "") }
                showMessage("Gagal memproses gambar LJS: ${e.localizedMessage}")
            }
        }
    }

    fun scanImageFromUri(uri: Uri, examId: Long, mode: ScanTargetMode) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val bitmap = getApplication<Application>().contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it)
                }
                if (bitmap != null) {
                    scanBitmap(bitmap, examId, mode)
                } else {
                    showMessage("Gambar tidak dapat dibaca.")
                }
            } catch (e: Exception) {
                showMessage("Gagal membuka gambar: ${e.localizedMessage}")
            }
        }
    }

    fun scanPdfFromUri(uri: Uri, examId: Long, mode: ScanTargetMode) {
        viewModelScope.launch(Dispatchers.IO) {
            _scanSession.update { it.copy(isProcessing = true, progressLabel = "Merender halaman PDF LJS...") }
            try {
                val pages = DocumentAndBackupManager.renderPdfPagesFromUri(getApplication(), uri)
                if (pages.isEmpty()) {
                    _scanSession.update { it.copy(isProcessing = false, progressLabel = "") }
                    showMessage("File PDF tidak memiliki halaman yang dapat dibaca.")
                    return@launch
                }
                _scanSession.update {
                    it.copy(pendingPdfQueue = pages, currentPdfIndex = 0)
                }
                scanBitmap(pages.first(), examId, mode)
                if (pages.size > 1) {
                    showMessage("PDF berisi ${pages.size} halaman. Halaman 1 siap diperiksa.")
                }
            } catch (e: Exception) {
                _scanSession.update { it.copy(isProcessing = false, progressLabel = "") }
                showMessage("Gagal mengimpor PDF: ${e.localizedMessage}")
            }
        }
    }

    fun updateScanStudentSelection(student: StudentEntity?) {
        val clsName = student?.let { st -> classrooms.value.firstOrNull { it.id == st.classroomId }?.name }.orEmpty()
        _scanSession.update {
            it.copy(
                selectedStudentId = student?.id,
                studentNameInput = student?.name ?: it.studentNameInput,
                studentNisInput = student?.nis ?: "",
                studentClassInput = clsName.ifBlank { it.studentClassInput }
            )
        }
    }

    fun updateScanStudentManualFields(name: String, nis: String, className: String) {
        _scanSession.update {
            it.copy(
                selectedStudentId = null,
                studentNameInput = name,
                studentNisInput = nis,
                studentClassInput = className
            )
        }
    }

    /**
     * Koreksi manual satu nomor soal langsung pada layar hasil scan & perbarui overlay visual.
     */
    fun overrideScannedQuestion(questionNumber: Int, newOption: String?) {
        val current = _scanSession.value
        val output = current.scanOutput ?: return
        val exam = exams.value.firstOrNull { it.id == current.selectedExamId }
        val keys = if (current.mode == ScanTargetMode.STUDENT_SHEET && exam != null) {
            MaleoJsonCodecs.decodeAnswerKeys(exam.answerKeysJson)
        } else {
            emptyMap()
        }
        val weights = if (exam != null) MaleoJsonCodecs.decodeWeights(exam.weightsJson) else emptyMap()

        val updatedQuestions = output.questions.map { q ->
            if (q.questionNumber == questionNumber) {
                val rawStatus = if (newOption.isNullOrBlank()) BubbleStatus.KOSONG else BubbleStatus.TERBACA
                val finalStatus = if (current.mode == ScanTargetMode.STUDENT_SHEET) {
                    BubbleClassifier.evaluateAgainstKey(rawStatus, newOption, keys[questionNumber])
                } else {
                    rawStatus
                }
                q.copy(
                    detectedOption = newOption,
                    markedOptions = if (newOption.isNullOrBlank()) emptyList() else listOf(newOption),
                    status = finalStatus,
                    confidence = 1f,
                    isManualOverride = true
                )
            } else {
                q
            }
        }

        val newOverlay = OmrOverlayRenderer.renderOverlay(
            warpedBitmap = output.warpedBitmap,
            spec = output.usedSpec,
            detections = updatedQuestions,
            answerKeys = keys,
            activeQuestionCount = exam?.questionCount ?: output.usedSpec.questionCount,
            refinedBubbles = output.refinedBubbles
        )
        val newSummary = if (current.mode == ScanTargetMode.STUDENT_SHEET && exam != null) {
            ScoringEngine.gradeDetections(
                detections = updatedQuestions,
                answerKeys = keys,
                questionWeights = weights,
                totalQuestions = exam.questionCount,
                kkm = exam.kkm
            )
        } else {
            null
        }

        _scanSession.update {
            it.copy(
                scanOutput = output.copy(questions = updatedQuestions, overlayBitmap = newOverlay),
                scoreSummary = newSummary
            )
        }
    }

    /**
     * Menyimpan hasil pindaian siswa ke database lokal atau menerapkan hasil pindaian sebagai kunci jawaban.
     */
    fun commitActiveScan(continueNext: Boolean) {
        val session = _scanSession.value
        val output = session.scanOutput ?: return
        val exam = exams.value.firstOrNull { it.id == session.selectedExamId } ?: return

        viewModelScope.launch(Dispatchers.IO) {
            if (session.mode == ScanTargetMode.ANSWER_KEY_SHEET) {
                val scannedKeys = output.questions
                    .filter {
                        it.questionNumber in 1..exam.questionCount &&
                            !it.detectedOption.isNullOrBlank() &&
                            it.status != BubbleStatus.GANDA
                    }
                    .associate { it.questionNumber to it.detectedOption!! }
                val existingWeights = MaleoJsonCodecs.decodeWeights(exam.weightsJson)
                val regraded = repository.updateExamKeysAndRegrade(exam, scannedKeys, existingWeights, exam.kkm)
                showMessage("Kunci jawaban dari scan diterapkan (${scannedKeys.size}/${exam.questionCount} soal aktif, $regraded lembar dikoreksi ulang).")
                _scanSession.update { it.copy(scanOutput = null, scoreSummary = null) }
                return@launch
            }

            val summary = session.scoreSummary ?: return@launch
            val warpedPath = DocumentAndBackupManager.saveScanBitmap(getApplication(), output.warpedBitmap, "warped")
            val overlayPath = DocumentAndBackupManager.saveScanBitmap(getApplication(), output.overlayBitmap, "overlay")

            val finalName = session.studentNameInput.trim().ifBlank {
                "Peserta #${allScanResults.value.count { it.examId == exam.id } + 1}"
            }

            repository.saveScanResult(
                ScanResultEntity(
                    examId = exam.id,
                    studentId = session.selectedStudentId,
                    studentName = finalName,
                    studentNis = session.studentNisInput.trim(),
                    studentClass = session.studentClassInput.trim(),
                    warpedImagePath = warpedPath,
                    overlayImagePath = overlayPath,
                    correctCount = summary.correctCount,
                    wrongCount = summary.wrongCount,
                    emptyCount = summary.emptyCount,
                    doubleCount = summary.doubleCount,
                    doubtfulCount = summary.doubtfulCount,
                    score = summary.score,
                    passed = summary.passed,
                    detailsJson = MaleoJsonCodecs.encodeDetections(summary.evaluatedQuestions),
                    engineName = output.engineName
                )
            )

            val nextPdfIdx = session.currentPdfIndex + 1
            val hasMorePdf = nextPdfIdx < session.pendingPdfQueue.size

            _scanSession.update {
                it.copy(
                    scanOutput = null,
                    scoreSummary = null,
                    selectedStudentId = null,
                    studentNameInput = "",
                    studentNisInput = "",
                    batchCountInSession = it.batchCountInSession + 1,
                    currentPdfIndex = if (hasMorePdf) nextPdfIdx else 0,
                    pendingPdfQueue = if (hasMorePdf) it.pendingPdfQueue else emptyList()
                )
            }

            showMessage("Nilai $finalName (${"%.1f".format(summary.score)}) tersimpan.")

            if (continueNext && hasMorePdf) {
                val nextPage = session.pendingPdfQueue[nextPdfIdx]
                scanBitmap(nextPage, exam.id, ScanTargetMode.STUDENT_SHEET)
            }
        }
    }

    fun deleteScanResult(scan: ScanResultEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            if (scan.warpedImagePath.isNotBlank()) runCatching { File(scan.warpedImagePath).delete() }
            if (scan.overlayImagePath.isNotBlank()) runCatching { File(scan.overlayImagePath).delete() }
            repository.deleteScanResult(scan)
            showMessage("Hasil scan ${scan.studentName} dihapus.")
        }
    }

    fun updateSavedScanManual(
        scan: ScanResultEntity,
        exam: ExamEntity,
        updatedDetections: List<QuestionDetection>,
        studentId: Long?,
        studentName: String,
        studentNis: String,
        studentClass: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateScanResultManualAnswers(
                scan = scan,
                exam = exam,
                updatedDetections = updatedDetections,
                studentId = studentId,
                studentName = studentName,
                studentNis = studentNis,
                studentClass = studentClass
            )
            showMessage("Koreksi manual untuk $studentName tersimpan.")
        }
    }

    // --- Ekspor Rekap Nilai & Analisis Butir (Excel .xlsx, CSV, PDF) ---
    fun exportExamExcel(exam: ExamEntity, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val results = allScanResults.value.filter { it.examId == exam.id }
                    .sortedByDescending { it.score }
                val keys = MaleoJsonCodecs.decodeAnswerKeys(exam.answerKeysJson)
                val labels = listOf("A", "B", "C", "D", "E").take(exam.optionCount)
                val analysis = ScoringEngine.computeItemAnalysis(
                    totalQuestions = exam.questionCount,
                    optionLabels = labels,
                    answerKeys = keys,
                    studentResults = results.map { it.score to MaleoJsonCodecs.decodeDetections(it.detailsJson) }
                )

                val recapRows = mutableListOf(
                    listOf("Ujian", exam.title, "Mapel", exam.subject, "Tanggal", exam.examDate),
                    listOf(
                        "Format LJK", "${exam.effectiveTemplateCapacity} Nomor",
                        "Jumlah Soal Aktif", "${exam.questionCount}",
                        "Nomor Dinilai", exam.activeRangeText,
                        "Skala Nilai", "0-100",
                        "KKM", "${exam.kkm.toInt()}"
                    ),
                    emptyList(),
                    listOf("No", "NIS", "Nama Siswa", "Kelas", "Benar", "Salah", "Kosong", "Ganda", "Meragukan", "Nilai", "Status")
                )
                results.forEachIndexed { idx, r ->
                    recapRows.add(
                        listOf(
                            "${idx + 1}", r.studentNis, r.studentName, r.studentClass,
                            "${r.correctCount}", "${r.wrongCount}", "${r.emptyCount}",
                            "${r.doubleCount}", "${r.doubtfulCount}", "%.2f".format(r.score),
                            if (r.passed) "Tuntas" else "Belum Tuntas"
                        )
                    )
                }

                val analysisRows = mutableListOf(
                    listOf("No Soal", "Kunci", "Benar", "Salah", "Kosong", "Ganda", "Meragukan", "Indeks Kesukaran (P)", "Kategori Kesukaran", "Daya Beda (D)", "Kategori Daya Beda")
                )
                analysis.forEach { a ->
                    analysisRows.add(
                        listOf(
                            "${a.questionNumber}", a.answerKey, "${a.correctCount}", "${a.wrongCount}",
                            "${a.emptyCount}", "${a.doubleCount}", "${a.doubtfulCount}",
                            "%.2f".format(a.difficultyIndex), a.difficultyCategory,
                            "%.2f".format(a.discriminationIndex), a.discriminationCategory
                        )
                    )
                }

                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    XlsxCodec.writeXlsx(
                        sheets = listOf("Rekap Nilai" to recapRows, "Analisis Butir" to analysisRows),
                        outputStream = out
                    )
                }
                showMessage("Rekap Excel (.xlsx) berhasil diekspor.")
            } catch (e: Exception) {
                showMessage("Gagal mengekspor Excel: ${e.localizedMessage}")
            }
        }
    }

    fun exportExamCsv(exam: ExamEntity, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val results = allScanResults.value.filter { it.examId == exam.id }.sortedByDescending { it.score }
                val rows = mutableListOf(
                    listOf("Ujian", exam.title, "Format LJK", "${exam.effectiveTemplateCapacity} Nomor", "Soal Aktif", "${exam.questionCount} (${exam.activeRangeText})", "Skala Nilai", "0-100"),
                    listOf("No", "NIS", "Nama Siswa", "Kelas", "Benar", "Salah", "Kosong", "Ganda", "Meragukan", "Nilai", "Status")
                )
                results.forEachIndexed { idx, r ->
                    rows.add(
                        listOf(
                            "${idx + 1}", r.studentNis, r.studentName, r.studentClass,
                            "${r.correctCount}", "${r.wrongCount}", "${r.emptyCount}",
                            "${r.doubleCount}", "${r.doubtfulCount}", "%.2f".format(r.score),
                            if (r.passed) "Tuntas" else "Belum Tuntas"
                        )
                    )
                }
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    XlsxCodec.writeCsv(rows, out)
                }
                showMessage("Rekap CSV berhasil diekspor.")
            } catch (e: Exception) {
                showMessage("Gagal mengekspor CSV: ${e.localizedMessage}")
            }
        }
    }

    fun exportExamPdf(exam: ExamEntity, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val results = allScanResults.value.filter { it.examId == exam.id }.sortedByDescending { it.score }
                val stats = ScoringEngine.computeExamStatistics(results.map { it.score }, exam.kkm)
                val keys = MaleoJsonCodecs.decodeAnswerKeys(exam.answerKeysJson)
                val labels = listOf("A", "B", "C", "D", "E").take(exam.optionCount)
                val analysis = ScoringEngine.computeItemAnalysis(
                    totalQuestions = exam.questionCount,
                    optionLabels = labels,
                    answerKeys = keys,
                    studentResults = results.map { it.score to MaleoJsonCodecs.decodeDetections(it.detailsJson) }
                )
                val schoolName = exam.schoolId?.let { id -> schools.value.firstOrNull { it.id == id }?.name }.orEmpty()
                val className = exam.classroomId?.let { id -> classrooms.value.firstOrNull { it.id == id }?.name }.orEmpty()

                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    DocumentAndBackupManager.exportExamReportPdf(
                        exam = exam,
                        schoolName = schoolName,
                        className = className,
                        stats = stats,
                        results = results,
                        itemAnalysis = analysis,
                        outputStream = out
                    )
                }
                showMessage("Laporan PDF A4 berhasil diekspor.")
            } catch (e: Exception) {
                showMessage("Gagal mengekspor PDF: ${e.localizedMessage}")
            }
        }
    }

    // --- Backup, Restore, & Ekspor Logo WebP Transparan ---
    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val json = repository.exportBackupJson()
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                showMessage("Backup lokal Maleo Scan berhasil disimpan.")
            } catch (e: Exception) {
                showMessage("Gagal membuat backup: ${e.localizedMessage}")
            }
        }
    }

    fun restoreBackupFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val jsonText = getApplication<Application>().contentResolver.openInputStream(uri)?.use {
                    it.bufferedReader(Charsets.UTF_8).readText()
                } ?: throw IllegalArgumentException("Berkas kosong.")
                val count = repository.restoreBackupJson(jsonText)
                showMessage("Restore selesai ($count data berhasil dipulihkan).")
            } catch (e: Exception) {
                showMessage("Gagal memulihkan backup: ${e.localizedMessage}")
            }
        }
    }

    fun exportTransparentLogoWebp(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    DocumentAndBackupManager.exportTransparentLogoWebp(getApplication(), out)
                }
                showMessage("Logo WebP transparan Maleo Scan berhasil disimpan.")
            } catch (e: Exception) {
                showMessage("Gagal menyimpan logo WebP: ${e.localizedMessage}")
            }
        }
    }
}
