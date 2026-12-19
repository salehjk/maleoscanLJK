package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import com.example.data.XlsxCodec
import com.example.omr.BubbleStatus
import com.example.omr.LjsPdfGenerator
import com.example.omr.MaleoOmrEngine
import com.example.omr.ScoringEngine
import com.example.omr.TemplateCoordinateSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MaleoOmrAccuracyTest {

    @Test
    fun `OMR engine achieves at least 99 percent accuracy across 20, 50, and 100 question sheets with rotation, perspective skew, and shadow`() {
        val allTemplates = TemplateCoordinateSpec.allBuiltInTemplates()
        val testSpecs = listOf(
            TemplateCoordinateSpec.standard20(4),
            TemplateCoordinateSpec.standard50(5),
            TemplateCoordinateSpec.standard100(5)
        )

        var totalChecked = 0
        var totalMatched = 0

        for (spec in testSpecs) {
            val labels = spec.optionLabels
            val groundTruthFilled = mutableMapOf<Int, List<Int>>()
            val answerKey = mutableMapOf<Int, String>()

            // Isi variasi jawaban (termasuk beberapa kosong & ganda terkendali)
            for (q in 1..spec.questionCount) {
                val keyIdx = (q * 3 + 1) % spec.optionCount
                answerKey[q] = labels[keyIdx]
                when {
                    q == spec.questionCount -> {
                        // Kosong
                    }
                    q == spec.questionCount - 1 -> {
                        // Ganda
                        groundTruthFilled[q] = listOf(0, 2)
                    }
                    else -> {
                        val studentIdx = if (q % 5 == 0) (keyIdx + 1) % spec.optionCount else keyIdx
                        groundTruthFilled[q] = listOf(studentIdx)
                    }
                }
            }

            // Render lembar nyata menggunakan generator PDF/Canvas yang sama
            val cleanSheet = LjsPdfGenerator.renderSheetBitmap(
                spec = spec,
                widthPx = 1190,
                filledAnswers = groundTruthFilled
            )

            // Terapkan distorsi nyata: rotasi miring + perspektif kamera + gradien bayangan pencahayaan
            val distorted = applyPerspectiveAndShadow(cleanSheet)

            val output = MaleoOmrEngine.scanSheet(
                source = distorted,
                defaultSpec = spec,
                availableTemplates = allTemplates,
                answerKeys = answerKey
            )

            assertTrue("Fiducial harus terdeteksi untuk ${spec.code}", output.fiducialsDetected)
            assertEquals("QR Code template harus terbaca otomatis", spec.code, output.detectedTemplateCode)

            for (q in 1..spec.questionCount) {
                val det = output.questions.first { it.questionNumber == q }
                totalChecked++
                when {
                    q == spec.questionCount -> {
                        if (det.status == BubbleStatus.KOSONG) totalMatched++
                    }
                    q == spec.questionCount - 1 -> {
                        if (det.status == BubbleStatus.GANDA) totalMatched++
                    }
                    else -> {
                        val expectedOpt = labels[groundTruthFilled[q]!!.first()]
                        val expectedStatus = if (expectedOpt == answerKey[q]) BubbleStatus.BENAR else BubbleStatus.SALAH
                        if (det.detectedOption == expectedOpt && det.status == expectedStatus) {
                            totalMatched++
                        }
                    }
                }
            }

            cleanSheet.recycle()
            distorted.recycle()
            output.warpedBitmap.recycle()
            output.overlayBitmap.recycle()
        }

        val accuracyPercent = (totalMatched.toDouble() / totalChecked.toDouble()) * 100.0
        assertTrue(
            "Akurasi OMR ($totalMatched/$totalChecked = ${"%.2f".format(accuracyPercent)}%) harus >= 99%",
            accuracyPercent >= 99.0
        )
    }

    @Test
    fun `OMR engine flags faint pencil marks as MERAGUKAN and auto-corrects 180 degree upside-down sheets`() {
        val spec = TemplateCoordinateSpec.standard50(5)
        val labels = spec.optionLabels
        val filled = (1..48).associateWith { listOf(it % 5) }
        val faint = mapOf(49 to 2) // Arsiran tipis pada nomor 49
        val keys = (1..50).associateWith { labels[it % 5] }

        val sheet = LjsPdfGenerator.renderSheetBitmap(
            spec = spec,
            widthPx = 1190,
            filledAnswers = filled,
            faintAnswers = faint
        )

        // Putar 180 derajat (lembar terbalik)
        val upsideDown = Bitmap.createBitmap(sheet.width, sheet.height, Bitmap.Config.ARGB_8888)
        val c = Canvas(upsideDown)
        c.rotate(180f, sheet.width / 2f, sheet.height / 2f)
        c.drawBitmap(sheet, 0f, 0f, null)

        val output = MaleoOmrEngine.scanSheet(
            source = upsideDown,
            defaultSpec = spec,
            availableTemplates = TemplateCoordinateSpec.allBuiltInTemplates(),
            answerKeys = keys
        )

        assertEquals("Template terbalik 180° tetap harus terbaca QR-nya", spec.code, output.detectedTemplateCode)
        val q49 = output.questions.first { it.questionNumber == 49 }
        val q50 = output.questions.first { it.questionNumber == 50 }
        val correctNormal = output.questions.take(48).count { it.status == BubbleStatus.BENAR }

        assertEquals("Semua 48 soal normal harus terbaca benar setelah koreksi 180°", 48, correctNormal)
        assertEquals("Soal 49 arsiran tipis harus ditandai MERAGUKAN", BubbleStatus.MERAGUKAN, q49.status)
        assertEquals("Soal 50 tak diisi harus ditandai KOSONG", BubbleStatus.KOSONG, q50.status)

        sheet.recycle()
        upsideDown.recycle()
        output.warpedBitmap.recycle()
        output.overlayBitmap.recycle()
    }

    @Test
    fun `ScoringEngine calculates standard formula, weighted score, and XlsxCodec round-trip`() {
        val spec = TemplateCoordinateSpec.standard20(4)
        val filled = (1..20).associateWith { if (it <= 15) listOf(0) else listOf(1) }
        val keys = (1..20).associateWith { "A" }
        val sheet = LjsPdfGenerator.renderSheetBitmap(spec = spec, widthPx = 1000, filledAnswers = filled)
        val out = MaleoOmrEngine.scanSheet(sheet, spec, listOf(spec), keys)

        val summary = ScoringEngine.gradeDetections(out.questions, keys, emptyMap(), 20, 75.0)
        assertEquals(15, summary.correctCount)
        assertEquals(75.0, summary.score, 0.01)
        assertTrue(summary.passed)

        // Uji round-trip .xlsx (tulis & baca kembali)
        val rows = listOf(
            listOf("NIS", "Nama", "Kelas"),
            listOf("1001", "Budi Santoso", "IX-A"),
            listOf("1002", "Siti Rahma", "IX-A")
        )
        val baos = ByteArrayOutputStream()
        XlsxCodec.writeXlsx(listOf("Siswa" to rows), baos)
        val parsed = XlsxCodec.readSpreadsheet(ByteArrayInputStream(baos.toByteArray()), "siswa.xlsx")
        assertEquals(3, parsed.size)
        assertEquals("Budi Santoso", parsed[1][1])
        assertEquals("IX-A", parsed[2][2])

        sheet.recycle()
        out.warpedBitmap.recycle()
        out.overlayBitmap.recycle()
    }

    private fun applyPerspectiveAndShadow(src: Bitmap): Bitmap {
        val pad = 80
        val outW = src.width + pad * 2
        val outH = src.height + pad * 2
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.rgb(210, 215, 222))

        val m = Matrix()
        val srcPts = floatArrayOf(
            0f, 0f,
            src.width.toFloat(), 0f,
            src.width.toFloat(), src.height.toFloat(),
            0f, src.height.toFloat()
        )
        // Simulasi kemiringan perspektif kamera + rotasi ringan
        val dstPts = floatArrayOf(
            pad + 24f, pad + 18f,
            pad + src.width - 14f, pad + 42f,
            pad + src.width - 30f, pad + src.height - 16f,
            pad + 12f, pad + src.height - 34f
        )
        m.setPolyToPoly(srcPts, 0, dstPts, 0, 4)
        canvas.drawBitmap(src, m, Paint(Paint.FILTER_BITMAP_FLAG))

        // Tambahkan gradien bayangan miring (simulasi pencahayaan kelas tak merata)
        val shadowPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, outW.toFloat(), outH.toFloat(),
                Color.argb(65, 20, 25, 35),
                Color.argb(0, 0, 0, 0),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, outW.toFloat(), outH.toFloat(), shadowPaint)
        return out
    }
}
