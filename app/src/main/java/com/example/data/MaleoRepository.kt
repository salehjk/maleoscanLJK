package com.example.data

import com.example.omr.QuestionDetection
import com.example.omr.ScoringEngine
import com.example.omr.TemplateCoordinateSpec
import kotlinx.coroutines.flow.Flow

/**
 * Repository terpusat Maleo Scan.
 * Hanya mengisi template LJS bawaan standar pada inisialisasi pertama (tanpa data siswa/ujian palsu).
 * Menjamin koreksi ulang otomatis (Auto-Regrading) setiap kali kunci jawaban, bobot, atau KKM diubah.
 */
class MaleoRepository(private val dao: MaleoDao) {

    val schools: Flow<List<SchoolEntity>> = dao.observeSchools()
    val teachers: Flow<List<TeacherEntity>> = dao.observeTeachers()
    val classrooms: Flow<List<ClassroomEntity>> = dao.observeClassrooms()
    val students: Flow<List<StudentEntity>> = dao.observeStudents()
    val templates: Flow<List<LjsTemplateEntity>> = dao.observeTemplates()
    val exams: Flow<List<ExamEntity>> = dao.observeExams()
    val allScanResults: Flow<List<ScanResultEntity>> = dao.observeAllScanResults()

    fun observeScanResultsByExam(examId: Long): Flow<List<ScanResultEntity>> =
        dao.observeScanResultsByExam(examId)

    suspend fun ensureBuiltInTemplatesSeeded() {
        val existingByCode = dao.getAllTemplatesOnce().associateBy { it.code }
        for (spec in TemplateCoordinateSpec.allBuiltInTemplates()) {
            val freshJson = spec.toJson()
            val current = existingByCode[spec.code]
            if (current == null) {
                dao.upsertTemplate(
                    LjsTemplateEntity(
                        code = spec.code,
                        name = spec.name,
                        questionCount = spec.questionCount,
                        optionCount = spec.optionCount,
                        isBuiltIn = true,
                        specJson = freshJson
                    )
                )
            } else if (current.isBuiltIn && current.specJson != freshJson) {
                // Perbarui koordinat kalibrasi terbaru sambil mempertahankan ID template agar ujian lama tetap terhubung
                dao.upsertTemplate(
                    current.copy(
                        name = spec.name,
                        questionCount = spec.questionCount,
                        optionCount = spec.optionCount,
                        specJson = freshJson
                    )
                )
            }
        }
    }

    // Master Data CRUD
    suspend fun saveSchool(school: SchoolEntity): Long = dao.upsertSchool(school)
    suspend fun deleteSchool(school: SchoolEntity) = dao.deleteSchool(school)

    suspend fun saveTeacher(teacher: TeacherEntity): Long = dao.upsertTeacher(teacher)
    suspend fun deleteTeacher(teacher: TeacherEntity) = dao.deleteTeacher(teacher)

    suspend fun saveClassroom(classroom: ClassroomEntity): Long = dao.upsertClassroom(classroom)
    suspend fun deleteClassroom(classroom: ClassroomEntity) = dao.deleteClassroom(classroom)

    suspend fun saveStudent(student: StudentEntity): Long = dao.upsertStudent(student)
    suspend fun saveStudents(students: List<StudentEntity>) = dao.upsertStudents(students)
    suspend fun deleteStudent(student: StudentEntity) = dao.deleteStudent(student)

    // Templates
    suspend fun saveCustomTemplate(spec: TemplateCoordinateSpec): Long {
        val existing = dao.getTemplateByCode(spec.code)
        return dao.upsertTemplate(
            LjsTemplateEntity(
                id = existing?.id ?: 0,
                code = spec.code,
                name = spec.name,
                questionCount = spec.questionCount,
                optionCount = spec.optionCount,
                isBuiltIn = false,
                specJson = spec.toJson()
            )
        )
    }

    suspend fun deleteTemplate(template: LjsTemplateEntity) {
        if (!template.isBuiltIn) dao.deleteTemplate(template)
    }

    suspend fun getTemplateSpecById(id: Long): TemplateCoordinateSpec? =
        dao.getTemplateById(id)?.let { TemplateCoordinateSpec.fromJson(it.specJson) }

    suspend fun getAllTemplateSpecs(): List<TemplateCoordinateSpec> =
        dao.getAllTemplatesOnce().map { TemplateCoordinateSpec.fromJson(it.specJson) }

    // Exams & Auto-Regrading
    suspend fun saveExam(exam: ExamEntity): Long = dao.upsertExam(exam)

    /**
     * Menyimpan ujian (baru atau ubah pengaturan Jumlah Soal Aktif / Format LJK / KKM)
     * serta mengoreksi ulang hasil pindaian yang sudah ada agar nilai selalu mengikuti Jumlah Soal Aktif.
     */
    suspend fun saveExamAndRegradeIfNeeded(exam: ExamEntity): Pair<Long, Int> {
        val sanitized = exam.copy(
            templateCapacity = exam.effectiveTemplateCapacity,
            questionCount = exam.questionCount.coerceIn(1, exam.effectiveTemplateCapacity)
        )
        val savedId = if (sanitized.id == 0L) {
            dao.upsertExam(sanitized)
        } else {
            dao.updateExam(sanitized)
            sanitized.id
        }
        if (sanitized.id == 0L) return savedId to 0

        val existingScans = dao.getScanResultsByExamOnce(savedId)
        if (existingScans.isEmpty()) return savedId to 0

        val keys = MaleoJsonCodecs.decodeAnswerKeys(sanitized.answerKeysJson)
        val weights = MaleoJsonCodecs.decodeWeights(sanitized.weightsJson)
        val regraded = existingScans.map { scan ->
            val detections = MaleoJsonCodecs.decodeDetections(scan.detailsJson)
            val summary = ScoringEngine.gradeDetections(
                detections = detections,
                answerKeys = keys,
                questionWeights = weights,
                totalQuestions = sanitized.questionCount,
                kkm = sanitized.kkm
            )
            scan.copy(
                correctCount = summary.correctCount,
                wrongCount = summary.wrongCount,
                emptyCount = summary.emptyCount,
                doubleCount = summary.doubleCount,
                doubtfulCount = summary.doubtfulCount,
                score = summary.score,
                passed = summary.passed,
                detailsJson = MaleoJsonCodecs.encodeDetections(summary.evaluatedQuestions)
            )
        }
        dao.updateScanResults(regraded)
        return savedId to regraded.size
    }

    suspend fun deleteExam(exam: ExamEntity) {
        dao.deleteScanResultsByExam(exam.id)
        dao.deleteExam(exam)
    }

    /**
     * Memperbarui kunci jawaban, bobot soal, dan KKM lalu SECARA OTOMATIS mengoreksi ulang
     * seluruh lembar hasil scan siswa untuk ujian tersebut.
     */
    suspend fun updateExamKeysAndRegrade(
        exam: ExamEntity,
        newKeys: Map<Int, String>,
        newWeights: Map<Int, Double>,
        newKkm: Double = exam.kkm
    ): Int {
        val updatedExam = exam.copy(
            kkm = newKkm,
            answerKeysJson = MaleoJsonCodecs.encodeAnswerKeys(newKeys),
            weightsJson = MaleoJsonCodecs.encodeWeights(newWeights)
        )
        dao.updateExam(updatedExam)

        val existingScans = dao.getScanResultsByExamOnce(exam.id)
        if (existingScans.isEmpty()) return 0

        val regraded = existingScans.map { scan ->
            val detections = MaleoJsonCodecs.decodeDetections(scan.detailsJson)
            val summary = ScoringEngine.gradeDetections(
                detections = detections,
                answerKeys = newKeys,
                questionWeights = newWeights,
                totalQuestions = updatedExam.questionCount,
                kkm = newKkm
            )
            scan.copy(
                correctCount = summary.correctCount,
                wrongCount = summary.wrongCount,
                emptyCount = summary.emptyCount,
                doubleCount = summary.doubleCount,
                doubtfulCount = summary.doubtfulCount,
                score = summary.score,
                passed = summary.passed,
                detailsJson = MaleoJsonCodecs.encodeDetections(summary.evaluatedQuestions)
            )
        }
        dao.updateScanResults(regraded)
        return regraded.size
    }

    // Scan Results
    suspend fun saveScanResult(result: ScanResultEntity): Long = dao.upsertScanResult(result)

    suspend fun deleteScanResult(result: ScanResultEntity) = dao.deleteScanResult(result)

    suspend fun updateScanResultManualAnswers(
        scan: ScanResultEntity,
        exam: ExamEntity,
        updatedDetections: List<QuestionDetection>,
        studentId: Long?,
        studentName: String,
        studentNis: String,
        studentClass: String
    ): ScanResultEntity {
        val keys = MaleoJsonCodecs.decodeAnswerKeys(exam.answerKeysJson)
        val weights = MaleoJsonCodecs.decodeWeights(exam.weightsJson)
        val summary = ScoringEngine.gradeDetections(
            detections = updatedDetections,
            answerKeys = keys,
            questionWeights = weights,
            totalQuestions = exam.questionCount,
            kkm = exam.kkm
        )
        val updated = scan.copy(
            studentId = studentId,
            studentName = studentName,
            studentNis = studentNis,
            studentClass = studentClass,
            correctCount = summary.correctCount,
            wrongCount = summary.wrongCount,
            emptyCount = summary.emptyCount,
            doubleCount = summary.doubleCount,
            doubtfulCount = summary.doubtfulCount,
            score = summary.score,
            passed = summary.passed,
            detailsJson = MaleoJsonCodecs.encodeDetections(summary.evaluatedQuestions)
        )
        dao.upsertScanResult(updated)
        return updated
    }

    // Backup & Restore
    suspend fun exportBackupJson(): String = DocumentAndBackupManager.createBackupJson(dao)

    suspend fun restoreBackupJson(jsonText: String): Int {
        val restored = DocumentAndBackupManager.restoreFromBackupJson(dao, jsonText)
        ensureBuiltInTemplatesSeeded()
        return restored
    }
}
