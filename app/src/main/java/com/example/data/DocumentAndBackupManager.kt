package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.example.omr.ExamStatistics
import com.example.omr.ItemAnalysisEntry
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.OutputStream

/**
 * Pengelola impor PDF LJS (PdfRenderer), ekspor laporan PDF A4, dan Backup/Restore lokal JSON.
 */
object DocumentAndBackupManager {

    /**
     * Merender halaman-halaman dari file PDF LJS yang diimpor guru menjadi Bitmap beresolusi tinggi.
     */
    fun renderPdfPagesFromUri(context: Context, uri: Uri, maxPages: Int = 40): List<Bitmap> {
        val bitmaps = mutableListOf<Bitmap>()
        val pfd: ParcelFileDescriptor = context.contentResolver.openFileDescriptor(uri, "r") ?: return emptyList()
        pfd.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                val count = minOf(renderer.pageCount, maxPages)
                for (i in 0 until count) {
                    renderer.openPage(i).use { page ->
                        val targetW = 1400
                        val scale = targetW.toFloat() / page.width.coerceAtLeast(1).toFloat()
                        val targetH = (page.height * scale).toInt().coerceAtLeast(100)
                        val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(bmp)
                        canvas.drawColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmaps.add(bmp)
                    }
                }
            }
        }
        return bitmaps
    }

    /**
     * Menyimpan bitmap hasil scan ke direktori internal privat aplikasi (perlindungan privasi siswa).
     */
    fun saveScanBitmap(context: Context, bitmap: Bitmap, prefix: String): String {
        val dir = File(context.filesDir, "scans").apply { mkdirs() }
        val file = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
        file.outputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        return file.absolutePath
    }

    /**
     * Menyalin aset logo WebP transparan Maleo Scan ke OutputStream yang dipilih pengguna.
     */
    fun exportTransparentLogoWebp(context: Context, outputStream: OutputStream) {
        context.assets.open("logo_maleo_scan.webp").use { input ->
            input.copyTo(outputStream)
        }
    }

    /**
     * Menghasilkan laporan Rekap Nilai & Analisis Butir Soal dalam format PDF A4 profesional.
     */
    fun exportExamReportPdf(
        exam: ExamEntity,
        schoolName: String,
        className: String,
        stats: ExamStatistics,
        results: List<ScanResultEntity>,
        itemAnalysis: List<ItemAnalysisEntry>,
        outputStream: OutputStream
    ) {
        val document = PdfDocument()
        val pageW = 595
        val pageH = 842
        val margin = 40f

        val navyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 37, 71)
            style = Paint.Style.FILL
        }
        val whiteBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 15f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val goldText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(242, 193, 78)
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(25, 33, 46)
            textSize = 9.5f
        }
        val boldBody = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 37, 71)
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val greenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 142, 90)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val redPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(217, 56, 58)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val linePaint = Paint().apply {
            color = Color.rgb(214, 222, 234)
            strokeWidth = 0.8f
        }

        var pageNum = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
        var canvas = page.canvas

        // Header Navy Banner
        canvas.drawRect(0f, 0f, pageW.toFloat(), 84f, navyPaint)
        canvas.drawText("MALEO SCAN — LAPORAN REKAP NILAI UJIAN", margin, 36f, whiteBold)
        canvas.drawText(
            "${exam.title}  •  ${exam.subject}  •  ${exam.examDate}",
            margin, 56f, goldText
        )
        val infoSub = listOfNotNull(
            schoolName.takeIf { it.isNotBlank() },
            className.takeIf { it.isNotBlank() }?.let { "Kelas $it" },
            "Format LJK: ${exam.effectiveTemplateCapacity} Nomor • Soal Aktif: ${exam.activeRangeText} (${exam.questionCount}) • KKM ${exam.kkm.toInt()}"
        ).joinToString("  |  ")
        canvas.drawText(infoSub, margin, 73f, Paint(bodyPaint).apply { color = Color.rgb(220, 230, 245); textSize = 8.5f })

        // Ringkasan Statistik
        var y = 108f
        canvas.drawText(
            "Peserta: ${stats.totalParticipants}   |   Rata-rata: ${"%.2f".format(stats.averageScore)}   |   " +
                "Tertinggi: ${"%.2f".format(stats.highestScore)}   |   Terendah: ${"%.2f".format(stats.lowestScore)}   |   " +
                "Tuntas: ${stats.passedCount}/${stats.totalParticipants} (${"%.1f".format(stats.passRatePercent)}%)",
            margin, y, boldBody
        )
        y += 18f
        canvas.drawLine(margin, y, pageW - margin, y, linePaint)
        y += 18f

        // Tabel Rekap Nilai Siswa
        fun drawResultHeader(c: Canvas, startY: Float): Float {
            c.drawText("No", margin, startY, boldBody)
            c.drawText("NIS", margin + 28f, startY, boldBody)
            c.drawText("Nama Siswa", margin + 92f, startY, boldBody)
            c.drawText("Benar", margin + 290f, startY, boldBody)
            c.drawText("Salah", margin + 332f, startY, boldBody)
            c.drawText("Kosong", margin + 374f, startY, boldBody)
            c.drawText("Nilai", margin + 422f, startY, boldBody)
            c.drawText("Status", margin + 468f, startY, boldBody)
            c.drawLine(margin, startY + 5f, pageW - margin, startY + 5f, linePaint)
            return startY + 20f
        }

        y = drawResultHeader(canvas, y)
        results.forEachIndexed { index, r ->
            if (y > pageH - 54f) {
                document.finishPage(page)
                pageNum++
                page = document.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
                canvas = page.canvas
                y = drawResultHeader(canvas, 48f)
            }
            canvas.drawText("${index + 1}", margin, y, bodyPaint)
            canvas.drawText(r.studentNis.ifBlank { "-" }.take(12), margin + 28f, y, bodyPaint)
            canvas.drawText(r.studentName.take(30), margin + 92f, y, bodyPaint)
            canvas.drawText("${r.correctCount}", margin + 296f, y, bodyPaint)
            canvas.drawText("${r.wrongCount}", margin + 338f, y, bodyPaint)
            canvas.drawText("${r.emptyCount}", margin + 382f, y, bodyPaint)
            canvas.drawText("%.1f".format(r.score), margin + 422f, y, boldBody)
            canvas.drawText(if (r.passed) "Tuntas" else "Belum", margin + 468f, y, if (r.passed) greenPaint else redPaint)
            y += 16f
        }

        // Halaman Analisis Butir Soal jika tersedia
        if (itemAnalysis.isNotEmpty()) {
            document.finishPage(page)
            pageNum++
            page = document.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
            canvas = page.canvas
            y = 48f
            canvas.drawText("ANALISIS BUTIR SOAL — ${exam.title}", margin, y, boldBody)
            y += 20f

            fun drawItemHeader(c: Canvas, startY: Float): Float {
                c.drawText("No", margin, startY, boldBody)
                c.drawText("Kunci", margin + 32f, startY, boldBody)
                c.drawText("Benar", margin + 76f, startY, boldBody)
                c.drawText("Salah", margin + 120f, startY, boldBody)
                c.drawText("Kosong", margin + 166f, startY, boldBody)
                c.drawText("Indeks P", margin + 216f, startY, boldBody)
                c.drawText("Kesukaran", margin + 276f, startY, boldBody)
                c.drawText("Daya Beda", margin + 356f, startY, boldBody)
                c.drawText("Kategori", margin + 426f, startY, boldBody)
                c.drawLine(margin, startY + 5f, pageW - margin, startY + 5f, linePaint)
                return startY + 20f
            }

            y = drawItemHeader(canvas, y)
            for (item in itemAnalysis) {
                if (y > pageH - 54f) {
                    document.finishPage(page)
                    pageNum++
                    page = document.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
                    canvas = page.canvas
                    y = drawItemHeader(canvas, 48f)
                }
                canvas.drawText("${item.questionNumber}", margin, y, bodyPaint)
                canvas.drawText(item.answerKey.ifBlank { "-" }, margin + 38f, y, boldBody)
                canvas.drawText("${item.correctCount}", margin + 82f, y, bodyPaint)
                canvas.drawText("${item.wrongCount}", margin + 126f, y, bodyPaint)
                canvas.drawText("${item.emptyCount}", margin + 174f, y, bodyPaint)
                canvas.drawText("%.2f".format(item.difficultyIndex), margin + 220f, y, bodyPaint)
                canvas.drawText(item.difficultyCategory, margin + 276f, y, bodyPaint)
                canvas.drawText("%.2f".format(item.discriminationIndex), margin + 362f, y, bodyPaint)
                canvas.drawText(item.discriminationCategory, margin + 426f, y, bodyPaint)
                y += 15f
            }
        }

        document.finishPage(page)
        document.writeTo(outputStream)
        document.close()
    }

    /**
     * Ekspor seluruh data lokal Maleo Scan ke JSON backup terstruktur.
     */
    suspend fun createBackupJson(dao: MaleoDao): String {
        val root = JSONObject()
        root.put("app", "Maleo Scan")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        root.put("schools", JSONArray().apply {
            dao.getAllSchoolsOnce().forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id); put("name", s.name); put("npsn", s.npsn)
                    put("address", s.address); put("academicYear", s.academicYear)
                })
            }
        })
        root.put("teachers", JSONArray().apply {
            dao.getAllTeachersOnce().forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id); put("name", t.name); put("nip", t.nip)
                    put("subject", t.subject); put("schoolId", t.schoolId ?: JSONObject.NULL)
                })
            }
        })
        root.put("classrooms", JSONArray().apply {
            dao.getAllClassroomsOnce().forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id); put("name", c.name); put("gradeLevel", c.gradeLevel)
                    put("schoolId", c.schoolId ?: JSONObject.NULL); put("homeroomTeacher", c.homeroomTeacher)
                })
            }
        })
        root.put("students", JSONArray().apply {
            dao.getAllStudentsOnce().forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id); put("nis", s.nis); put("name", s.name); put("classroomId", s.classroomId)
                })
            }
        })
        root.put("customTemplates", JSONArray().apply {
            dao.getAllTemplatesOnce().filter { !it.isBuiltIn }.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id); put("code", t.code); put("name", t.name)
                    put("questionCount", t.questionCount); put("optionCount", t.optionCount)
                    put("specJson", t.specJson); put("createdAt", t.createdAt)
                })
            }
        })
        root.put("exams", JSONArray().apply {
            dao.getAllExamsOnce().forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id); put("title", e.title); put("subject", e.subject); put("examDate", e.examDate)
                    put("schoolId", e.schoolId ?: JSONObject.NULL); put("teacherId", e.teacherId ?: JSONObject.NULL)
                    put("classroomId", e.classroomId ?: JSONObject.NULL); put("templateId", e.templateId)
                    put("templateCapacity", e.effectiveTemplateCapacity)
                    put("questionCount", e.questionCount); put("optionCount", e.optionCount)
                    put("kkm", e.kkm); put("answerKeysJson", e.answerKeysJson); put("weightsJson", e.weightsJson)
                    put("createdAt", e.createdAt)
                })
            }
        })
        root.put("scanResults", JSONArray().apply {
            dao.getAllScanResultsOnce().forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id); put("examId", r.examId); put("studentId", r.studentId ?: JSONObject.NULL)
                    put("studentName", r.studentName); put("studentNis", r.studentNis); put("studentClass", r.studentClass)
                    put("scannedAt", r.scannedAt); put("correctCount", r.correctCount); put("wrongCount", r.wrongCount)
                    put("emptyCount", r.emptyCount); put("doubleCount", r.doubleCount); put("doubtfulCount", r.doubtfulCount)
                    put("score", r.score); put("passed", r.passed); put("detailsJson", r.detailsJson)
                    put("engineName", r.engineName)
                })
            }
        })
        return root.toString(2)
    }

    /**
     * Memulihkan seluruh data dari JSON backup secara bersih.
     */
    suspend fun restoreFromBackupJson(dao: MaleoDao, jsonText: String): Int {
        val root = JSONObject(jsonText)
        require(root.optString("app") == "Maleo Scan") { "Format file backup bukan milik Maleo Scan." }

        dao.clearScanResults()
        dao.clearExams()
        dao.clearStudents()
        dao.clearClassrooms()
        dao.clearTeachers()
        dao.clearSchools()
        dao.clearCustomTemplates()

        var restoredCount = 0

        root.optJSONArray("schools")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                dao.upsertSchool(
                    SchoolEntity(
                        id = o.getLong("id"),
                        name = o.getString("name"),
                        npsn = o.optString("npsn", ""),
                        address = o.optString("address", ""),
                        academicYear = o.optString("academicYear", "2025/2026")
                    )
                )
                restoredCount++
            }
        }
        root.optJSONArray("teachers")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                dao.upsertTeacher(
                    TeacherEntity(
                        id = o.getLong("id"),
                        name = o.getString("name"),
                        nip = o.optString("nip", ""),
                        subject = o.optString("subject", ""),
                        schoolId = if (o.isNull("schoolId")) null else o.getLong("schoolId")
                    )
                )
                restoredCount++
            }
        }
        root.optJSONArray("classrooms")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                dao.upsertClassroom(
                    ClassroomEntity(
                        id = o.getLong("id"),
                        name = o.getString("name"),
                        gradeLevel = o.optString("gradeLevel", ""),
                        schoolId = if (o.isNull("schoolId")) null else o.getLong("schoolId"),
                        homeroomTeacher = o.optString("homeroomTeacher", "")
                    )
                )
                restoredCount++
            }
        }
        root.optJSONArray("students")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                dao.upsertStudent(
                    StudentEntity(
                        id = o.getLong("id"),
                        nis = o.optString("nis", ""),
                        name = o.getString("name"),
                        classroomId = o.getLong("classroomId")
                    )
                )
                restoredCount++
            }
        }
        root.optJSONArray("customTemplates")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                dao.upsertTemplate(
                    LjsTemplateEntity(
                        id = o.getLong("id"),
                        code = o.getString("code"),
                        name = o.getString("name"),
                        questionCount = o.getInt("questionCount"),
                        optionCount = o.getInt("optionCount"),
                        isBuiltIn = false,
                        specJson = o.getString("specJson"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
                restoredCount++
            }
        }
        root.optJSONArray("exams")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                dao.upsertExam(
                    ExamEntity(
                        id = o.getLong("id"),
                        title = o.getString("title"),
                        subject = o.optString("subject", ""),
                        examDate = o.optString("examDate", ""),
                        schoolId = if (o.isNull("schoolId")) null else o.getLong("schoolId"),
                        teacherId = if (o.isNull("teacherId")) null else o.getLong("teacherId"),
                        classroomId = if (o.isNull("classroomId")) null else o.getLong("classroomId"),
                        templateId = o.getLong("templateId"),
                        templateCapacity = o.optInt("templateCapacity", o.getInt("questionCount")),
                        questionCount = o.getInt("questionCount"),
                        optionCount = o.getInt("optionCount"),
                        kkm = o.optDouble("kkm", 75.0),
                        answerKeysJson = o.optString("answerKeysJson", "{}"),
                        weightsJson = o.optString("weightsJson", "{}"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
                restoredCount++
            }
        }
        root.optJSONArray("scanResults")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                dao.upsertScanResult(
                    ScanResultEntity(
                        id = o.getLong("id"),
                        examId = o.getLong("examId"),
                        studentId = if (o.isNull("studentId")) null else o.getLong("studentId"),
                        studentName = o.getString("studentName"),
                        studentNis = o.optString("studentNis", ""),
                        studentClass = o.optString("studentClass", ""),
                        scannedAt = o.optLong("scannedAt", System.currentTimeMillis()),
                        correctCount = o.getInt("correctCount"),
                        wrongCount = o.getInt("wrongCount"),
                        emptyCount = o.getInt("emptyCount"),
                        doubleCount = o.getInt("doubleCount"),
                        doubtfulCount = o.getInt("doubtfulCount"),
                        score = o.getDouble("score"),
                        passed = o.getBoolean("passed"),
                        detailsJson = o.optString("detailsJson", "[]"),
                        engineName = o.optString("engineName", "OpenCV")
                    )
                )
                restoredCount++
            }
        }
        return restoredCount
    }
}
