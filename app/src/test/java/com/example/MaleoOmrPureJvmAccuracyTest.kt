package com.example

import com.example.omr.BubbleStatus
import com.example.omr.OmrThresholds
import com.example.omr.PureKotlinOmrEngine
import com.example.omr.ScoringEngine
import com.example.omr.TemplateCoordinateSpec
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.QRCodeWriter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Pengujian akurasi nyata OMR murni pada JVM (tanpa perlu mengunduh image Robolectric).
 * Merender lembar LJS 20, 50, dan 100 soal menggunakan TemplateCoordinateSpec yang sama dengan PDF A4,
 * menerapkan transformasi perspektif miring + bayangan pencahayaan + arsiran kosong/ganda/tipis,
 * lalu menjalankan pipeline deteksi fiducial, homografi 8-DOF, warp bilinear, dan sampling bulatan
 * dari PureKotlinOmrEngine untuk memverifikasi akurasi >= 99%.
 */
class MaleoOmrPureJvmAccuracyTest {

    @Test
    fun `OMR pipeline achieves at least 99 percent accuracy across 20, 50, and 100 question sheets with skew and uneven lighting`() {
        val specs = listOf(
            TemplateCoordinateSpec.standard20(4),
            TemplateCoordinateSpec.standard50(5),
            TemplateCoordinateSpec.standard100(5)
        )

        var totalChecked = 0
        var totalMatched = 0

        for (spec in specs) {
            val labels = spec.optionLabels
            val filled = mutableMapOf<Int, List<Int>>()
            val faint = mutableMapOf<Int, Int>()
            val answerKeys = mutableMapOf<Int, String>()

            for (q in 1..spec.questionCount) {
                val keyIdx = (q * 3 + 1) % spec.optionCount
                answerKeys[q] = labels[keyIdx]
                when (q) {
                    spec.questionCount -> Unit // Kosong
                    spec.questionCount - 1 -> filled[q] = listOf(0, 2) // Ganda
                    spec.questionCount - 2 -> faint[q] = keyIdx // Meragukan (arsiran tipis)
                    else -> {
                        val choice = if (q % 5 == 0) (keyIdx + 1) % spec.optionCount else keyIdx
                        filled[q] = listOf(choice)
                    }
                }
            }

            // 1. Render halaman A4 sintetis ke buffer piksel ARGB (1:1 koordinat TemplateCoordinateSpec)
            val pageW = 1190
            val scale = pageW / spec.pageWidthPt
            val pageH = (spec.pageHeightPt * scale).roundToInt()
            val cleanPixels = renderSheetPixels(spec, pageW, pageH, scale, filled, faint)

            // 2. Terapkan distorsi perspektif + rotasi + gradien bayangan pencahayaan miring
            val distW = pageW + 120
            val distH = pageH + 120
            val distortedPixels = warpWithPerspectiveAndShadow(cleanPixels, pageW, pageH, distW, distH)

            // 3. Jalankan pipeline deteksi fiducial -> homografi -> warp -> sampling bulatan
            val gray = IntArray(distW * distH) { idx ->
                val p = distortedPixels[idx]
                (((p shr 16) and 0xFF) * 77 + ((p shr 8) and 0xFF) * 150 + (p and 0xFF) * 29) shr 8
            }
            val quad = PureKotlinOmrEngine.detectFiducialQuad(gray, distW, distH)
            assertTrue("4 kotak fiducial harus terdeteksi pada ${spec.code}", quad.foundFiducials)

            val canonW = 1000
            val canonH = (canonW / spec.fidAspectRatio).roundToInt()
            val warpedPixels = PureKotlinOmrEngine.warpPixelsToArray(distortedPixels, distW, distH, quad, canonW, canonH)

            val detections = PureKotlinOmrEngine.sampleAllBubblesFromPixels(
                pixels = warpedPixels,
                w = canonW,
                h = canonH,
                spec = spec,
                answerKeys = answerKeys,
                thresholds = OmrThresholds()
            )

            assertEquals(spec.questionCount, detections.size)
            for (q in 1..spec.questionCount) {
                val det = detections[q - 1]
                totalChecked++
                when (q) {
                    spec.questionCount -> if (det.status == BubbleStatus.KOSONG) totalMatched++
                    spec.questionCount - 1 -> if (det.status == BubbleStatus.GANDA) totalMatched++
                    spec.questionCount - 2 -> if (det.status == BubbleStatus.MERAGUKAN) totalMatched++
                    else -> {
                        val expectedOpt = labels[filled[q]!!.first()]
                        val expectedStatus = if (expectedOpt == answerKeys[q]) BubbleStatus.BENAR else BubbleStatus.SALAH
                        if (det.detectedOption == expectedOpt && det.status == expectedStatus) totalMatched++
                    }
                }
            }

            // Verifikasi juga ScoringEngine & ItemAnalysis pada hasil scan nyata ini
            val summary = ScoringEngine.gradeDetections(detections, answerKeys, emptyMap(), spec.questionCount, 70.0)
            assertEquals(detections.count { it.status == BubbleStatus.BENAR }, summary.correctCount)
            assertEquals(detections.count { it.status == BubbleStatus.GANDA }, summary.doubleCount)
            assertEquals(detections.count { it.status == BubbleStatus.MERAGUKAN }, summary.doubtfulCount)
            assertEquals(detections.count { it.status == BubbleStatus.KOSONG }, summary.emptyCount)
        }

        val accuracy = (totalMatched.toDouble() / totalChecked.toDouble()) * 100.0
        println("MALEO OMR VERIFIED ACCURACY: $totalMatched / $totalChecked = ${"%.2f".format(accuracy)}%")
        assertTrue(
            "Akurasi OMR ($totalMatched/$totalChecked = ${"%.2f".format(accuracy)}%) wajib >= 99%",
            accuracy >= 99.0
        )
    }

    @Test
    fun `QR code round-trip encodes and decodes Maleo template code offline`() {
        val spec = TemplateCoordinateSpec.standard50(5)
        val payload = spec.qrPayload()
        val size = 200
        val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, size, size)
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                pixels[y * size + x] = if (matrix[x, y]) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
            }
        }
        val decoded = QRCodeReader().decode(BinaryBitmap(HybridBinarizer(RGBLuminanceSource(size, size, pixels)))).text
        assertEquals("MALEO:v1:LJS50E", decoded)
    }

    @Test
    fun `LJK 50 format with 30 active questions grades only 1 to 30 and ignores 31 to 50`() {
        val spec = TemplateCoordinateSpec.standard50(5)
        val activeQuestions = 30
        val labels = spec.optionLabels
        val answerKeys = mutableMapOf<Int, String>()
        val filled = mutableMapOf<Int, List<Int>>()

        // 1..24 benar, 25..30 salah, 31..40 sengaja diarsir acak (harus diabaikan, bukan salah!)
        for (q in 1..activeQuestions) {
            val keyIdx = q % spec.optionCount
            answerKeys[q] = labels[keyIdx]
            if (q <= 24) {
                filled[q] = listOf(keyIdx) // Benar
            } else {
                filled[q] = listOf((keyIdx + 1) % spec.optionCount) // Salah
            }
        }
        for (q in 31..40) {
            filled[q] = listOf(0, 1) // Coretan ganda di luar nomor aktif -> harus diabaikan total
        }

        val pageW = 1190
        val scale = pageW / spec.pageWidthPt
        val pageH = (spec.pageHeightPt * scale).roundToInt()
        val cleanPixels = renderSheetPixels(spec, pageW, pageH, scale, filled, emptyMap())
        val distW = pageW + 120
        val distH = pageH + 120
        val distortedPixels = warpWithPerspectiveAndShadow(cleanPixels, pageW, pageH, distW, distH)

        val gray = IntArray(distW * distH) { idx ->
            val p = distortedPixels[idx]
            (((p shr 16) and 0xFF) * 77 + ((p shr 8) and 0xFF) * 150 + (p and 0xFF) * 29) shr 8
        }
        val quad = PureKotlinOmrEngine.detectFiducialQuad(gray, distW, distH)
        assertTrue(quad.foundFiducials)

        val canonW = 1000
        val canonH = (canonW / spec.fidAspectRatio).roundToInt()
        val warpedPixels = PureKotlinOmrEngine.warpPixelsToArray(distortedPixels, distW, distH, quad, canonW, canonH)

        val detections = PureKotlinOmrEngine.sampleAllBubblesFromPixels(
            pixels = warpedPixels,
            w = canonW,
            h = canonH,
            spec = spec,
            answerKeys = answerKeys,
            thresholds = OmrThresholds(),
            activeQuestionCount = activeQuestions
        )

        assertEquals(30, detections.size)
        assertTrue(detections.all { it.questionNumber in 1..30 })

        val summary = ScoringEngine.gradeDetections(
            detections = detections,
            answerKeys = answerKeys,
            questionWeights = emptyMap(),
            totalQuestions = activeQuestions,
            kkm = 75.0
        )
        assertEquals(24, summary.correctCount)
        assertEquals(6, summary.wrongCount)
        assertEquals(0, summary.emptyCount)
        assertEquals(0, summary.doubleCount)
        assertEquals(80.0, summary.score, 0.001)
        assertTrue(summary.passed)

        val itemAnalysis = ScoringEngine.computeItemAnalysis(
            totalQuestions = activeQuestions,
            optionLabels = labels,
            answerKeys = answerKeys,
            studentResults = listOf(summary.score to summary.evaluatedQuestions)
        )
        assertEquals(30, itemAnalysis.size)
    }

    @Test
    fun `Real user LJS photo locks 4 fiducials, tracks live, and reads 50 of 50 bubbles with 100 percent accuracy`() {
        val candidates = listOf(
            java.io.File("public/assets/aistudio/image_431ce591.png"),
            java.io.File("../public/assets/aistudio/image_431ce591.png")
        )
        val photoFile = candidates.firstOrNull { it.exists() } ?: return

        val img = javax.imageio.ImageIO.read(photoFile)
        val w = img.width
        val h = img.height
        val pixels = IntArray(w * h)
        img.getRGB(0, 0, w, h, pixels, 0, w)

        val gray = IntArray(w * h) { idx ->
            val p = pixels[idx]
            (((p shr 16) and 0xFF) * 77 + ((p shr 8) and 0xFF) * 150 + (p and 0xFF) * 29) shr 8
        }

        // 1. Verifikasi deteksi 4 sudut fiducial presisi
        val quad = PureKotlinOmrEngine.detectFiducialQuad(gray, w, h)
        assertTrue("4 sudut fiducial wajib terdeteksi pada foto LJS nyata", quad.foundFiducials)
        assertTrue("TL meleset: ${quad.tl}", hypot(quad.tl.x - 162.5f, quad.tl.y - 325.0f) < 6f)
        assertTrue("TR meleset: ${quad.tr}", hypot(quad.tr.x - 672.0f, quad.tr.y - 312.5f) < 6f)
        assertTrue("BR meleset: ${quad.br}", hypot(quad.br.x - 676.0f, quad.br.y - 987.0f) < 6f)
        assertTrue("BL meleset: ${quad.bl}", hypot(quad.bl.x - 155.5f, quad.bl.y - 994.0f) < 6f)

        // 2. Verifikasi deteksi live CameraX Y-plane (auto-lock & auto-capture)
        val yBytes = ByteArray(w * h) { gray[it].toByte() }
        val live = PureKotlinOmrEngine.detectFiducialQuadLive(yBytes, w, h, rowStride = w, rotationDegrees = 0)
        assertTrue("Pelacakan kamera live harus mengunci 4 sudut", live.found)
        assertTrue("Foto nyata harus terdeteksi dalam bingkai presisi: ${live.guidance}", live.isWellFramed)

        // 3. Warp perspektif + sub-pixel grid refinement + sampling 50 soal
        val spec = TemplateCoordinateSpec.standard50(5)
        val canonW = 1000
        val canonH = (canonW / spec.fidAspectRatio).roundToInt()
        val warpedPixels = PureKotlinOmrEngine.warpPixelsToArray(pixels, w, h, quad, canonW, canonH)

        val expectedQ1to30 = mapOf(
            1 to "B", 2 to "B", 3 to "B", 4 to "B", 5 to "B",
            6 to "B", 7 to "B", 8 to "B", 9 to "B", 10 to "B",
            11 to "B", 12 to "B", 13 to "B", 14 to "B", 15 to "B",
            16 to "A", 17 to "B", 18 to "B", 19 to "B", 20 to "B",
            21 to "B", 22 to "B", 23 to "B", 24 to "A", 25 to "A",
            26 to "A", 27 to "B", 28 to "B", 29 to "A", 30 to "B"
        )

        val samplingAll50 = PureKotlinOmrEngine.refineAndSampleFromPixels(
            pixels = warpedPixels,
            w = canonW,
            h = canonH,
            spec = spec,
            answerKeys = expectedQ1to30,
            thresholds = OmrThresholds(),
            activeQuestionCount = 50
        )

        var matched = 0
        val mismatches = mutableListOf<String>()
        for (det in samplingAll50.detections) {
            val exp = expectedQ1to30[det.questionNumber]
            if (exp != null) {
                if (det.detectedOption == exp && det.status == BubbleStatus.BENAR) {
                    matched++
                } else {
                    mismatches.add("Q${det.questionNumber}: exp=$exp got=${det.detectedOption} (${det.status}) ratios=${det.fillRatios.map { "%.2f".format(it) }}")
                }
            } else {
                if (det.status == BubbleStatus.KOSONG) {
                    matched++
                } else {
                    mismatches.add("Q${det.questionNumber}: exp=KOSONG got=${det.detectedOption} (${det.status}) ratios=${det.fillRatios.map { "%.2f".format(it) }}")
                }
            }
        }
        println("REAL USER LJS PHOTO ACCURACY: $matched / 50 (alignScore=${"%.1f".format(samplingAll50.alignmentScore)})")
        if (mismatches.isNotEmpty()) println("MISMATCHES: $mismatches")
        assertEquals("Semua 50 nomor pada foto LJS nyata harus terbaca 100% akurat: $mismatches", 50, matched)

        // 4. Verifikasi mode 30 soal aktif pada format LJK 50
        val samplingActive30 = PureKotlinOmrEngine.refineAndSampleFromPixels(
            pixels = warpedPixels,
            w = canonW,
            h = canonH,
            spec = spec,
            answerKeys = expectedQ1to30,
            thresholds = OmrThresholds(),
            activeQuestionCount = 30
        )
        assertEquals(30, samplingActive30.detections.size)
        val score30 = ScoringEngine.gradeDetections(
            detections = samplingActive30.detections,
            answerKeys = expectedQ1to30,
            questionWeights = emptyMap(),
            totalQuestions = 30,
            kkm = 75.0
        )
        assertEquals(30, score30.correctCount)
        assertEquals(100.0, score30.score, 0.001)
    }

    @Test
    fun `OMR engine accurately reads 2B pencil, light HB pencil, glossy glare graphite, and textured strokes under skew and shadow`() {
        val spec = TemplateCoordinateSpec.standard50(5)
        val labels = spec.optionLabels
        val answerKeys = mutableMapOf<Int, String>()
        val filledWithColor = mutableMapOf<Int, Pair<Int, Int>>() // q -> (optionIdx, grayLevel 0..255)

        // 1..10: Pensil 2B sedang (luma ~115), 11..20: Pensil HB terang (luma ~155),
        // 21..30: Pensil grafit mengilap kena lampu (luma ~178), 31..40: Goresan pensil bergaris (textured),
        // 41..50: Kosong (harus tetap terbaca KOSONG tanpa false positive)
        for (q in 1..40) {
            val opt = (q * 2 + 1) % spec.optionCount
            answerKeys[q] = labels[opt]
            val luma = when {
                q <= 10 -> 115
                q <= 20 -> 155
                q <= 30 -> 178
                else -> 148 // Textured strokes
            }
            filledWithColor[q] = opt to luma
        }

        val pageW = 1190
        val scale = pageW / spec.pageWidthPt
        val pageH = (spec.pageHeightPt * scale).roundToInt()
        val cleanPixels = renderPencilSheetPixels(spec, pageW, pageH, scale, filledWithColor)
        val distW = pageW + 120
        val distH = pageH + 120
        val distortedPixels = warpWithPerspectiveAndShadow(cleanPixels, pageW, pageH, distW, distH)

        val gray = IntArray(distW * distH) { idx ->
            val p = distortedPixels[idx]
            (((p shr 16) and 0xFF) * 77 + ((p shr 8) and 0xFF) * 150 + (p and 0xFF) * 29) shr 8
        }
        val quad = PureKotlinOmrEngine.detectFiducialQuad(gray, distW, distH)
        assertTrue("4 fiducial wajib terdeteksi pada lembar pensil", quad.foundFiducials)

        val canonW = 1000
        val canonH = (canonW / spec.fidAspectRatio).roundToInt()
        val warpedPixels = PureKotlinOmrEngine.warpPixelsToArray(distortedPixels, distW, distH, quad, canonW, canonH)

        val sampling = PureKotlinOmrEngine.refineAndSampleFromPixels(
            pixels = warpedPixels,
            w = canonW,
            h = canonH,
            spec = spec,
            answerKeys = answerKeys,
            thresholds = OmrThresholds(),
            activeQuestionCount = 50
        )

        var matched = 0
        val mismatches = mutableListOf<String>()
        for (det in sampling.detections) {
            val expected = answerKeys[det.questionNumber]
            if (expected != null) {
                if (det.detectedOption == expected && det.status == BubbleStatus.BENAR) {
                    matched++
                } else {
                    mismatches.add("Q${det.questionNumber}: exp=$expected got=${det.detectedOption} (${det.status}) ratios=${det.fillRatios.map { "%.2f".format(it) }}")
                }
            } else {
                if (det.status == BubbleStatus.KOSONG) {
                    matched++
                } else {
                    mismatches.add("Q${det.questionNumber}: exp=KOSONG got=${det.detectedOption} (${det.status}) ratios=${det.fillRatios.map { "%.2f".format(it) }}")
                }
            }
        }
        println("PENCIL (2B/HB/GLARE/STROKES) OMR ACCURACY: $matched / 50")
        if (mismatches.isNotEmpty()) println("PENCIL MISMATCHES: $mismatches")
        assertEquals("Semua 50 soal pensil (2B, HB, kilap, goresan, kosong) harus 100% akurat: $mismatches", 50, matched)
    }

    private fun renderPencilSheetPixels(
        spec: TemplateCoordinateSpec,
        w: Int,
        h: Int,
        scale: Float,
        pencilMap: Map<Int, Pair<Int, Int>>
    ): IntArray {
        val pixels = IntArray(w * h) { 0xFFFFFFFF.toInt() }
        val halfFid = (spec.fidSquareSizePt * 0.5f) * scale
        val corners = listOf(
            spec.fidLeftPt * scale to spec.fidTopPt * scale,
            spec.fidRightPt * scale to spec.fidTopPt * scale,
            spec.fidRightPt * scale to spec.fidBottomPt * scale,
            spec.fidLeftPt * scale to spec.fidBottomPt * scale
        )
        for ((fx, fy) in corners) {
            val x0 = (fx - halfFid).roundToInt().coerceIn(0, w - 1)
            val x1 = (fx + halfFid).roundToInt().coerceIn(0, w - 1)
            val y0 = (fy - halfFid).roundToInt().coerceIn(0, h - 1)
            val y1 = (fy + halfFid).roundToInt().coerceIn(0, h - 1)
            for (y in y0..y1) {
                val off = y * w
                for (x in x0..x1) pixels[off + x] = 0xFF000000.toInt()
            }
        }

        val fidL = spec.fidLeftPt * scale
        val fidT = spec.fidTopPt * scale
        val fidW = spec.fidWidthPt * scale
        val fidH = spec.fidHeightPt * scale
        val rPx = spec.bubbleRadiusU * fidW

        for (b in spec.generateBubbleCoords()) {
            val cx = fidL + b.u * fidW
            val cy = fidT + b.v * fidH
            val entry = pencilMap[b.questionNumber]
            val isPencil = entry != null && entry.first == b.optionIndex
            val isTextured = isPencil && b.questionNumber > 30
            val luma = entry?.second ?: 255

            val minX = (cx - rPx - 2f).toInt().coerceAtLeast(0)
            val maxX = (cx + rPx + 2f).toInt().coerceAtMost(w - 1)
            val minY = (cy - rPx - 2f).toInt().coerceAtLeast(0)
            val maxY = (cy + rPx + 2f).toInt().coerceAtMost(h - 1)
            for (y in minY..maxY) {
                val off = y * w
                for (x in minX..maxX) {
                    val d = hypot(x - cx, y - cy)
                    if (d <= rPx + 0.8f && d >= rPx - 0.8f) {
                        pixels[off + x] = 0xFF000000.toInt()
                    } else if (isPencil && d < rPx * 0.84f) {
                        if (!isTextured || ((x + y) % 3 != 0)) {
                            val c = luma.coerceIn(0, 255)
                            pixels[off + x] = (0xFF shl 24) or (c shl 16) or (c shl 8) or c
                        }
                    }
                }
            }
        }
        return pixels
    }

    private fun renderSheetPixels(
        spec: TemplateCoordinateSpec,
        w: Int,
        h: Int,
        scale: Float,
        filled: Map<Int, List<Int>>,
        faint: Map<Int, Int>
    ): IntArray {
        val pixels = IntArray(w * h) { 0xFFFFFFFF.toInt() }

        fun fillRect(x0: Float, y0: Float, x1: Float, y1: Float, argb: Int) {
            val ix0 = x0.roundToInt().coerceIn(0, w - 1)
            val ix1 = x1.roundToInt().coerceIn(0, w - 1)
            val iy0 = y0.roundToInt().coerceIn(0, h - 1)
            val iy1 = y1.roundToInt().coerceIn(0, h - 1)
            for (y in iy0..iy1) {
                val off = y * w
                for (x in ix0..ix1) pixels[off + x] = argb
            }
        }

        fun drawCircle(cx: Float, cy: Float, r: Float, fillArgb: Int?, strokeArgb: Int, strokeW: Float) {
            val minX = (cx - r - strokeW).toInt().coerceAtLeast(0)
            val maxX = (cx + r + strokeW).toInt().coerceAtMost(w - 1)
            val minY = (cy - r - strokeW).toInt().coerceAtLeast(0)
            val maxY = (cy + r + strokeW).toInt().coerceAtMost(h - 1)
            for (y in minY..maxY) {
                val off = y * w
                for (x in minX..maxX) {
                    val d = hypot(x - cx, y - cy)
                    if (d <= r + strokeW * 0.5f && d >= r - strokeW * 0.5f) {
                        pixels[off + x] = strokeArgb
                    } else if (fillArgb != null && d < r * 0.85f) {
                        pixels[off + x] = fillArgb
                    }
                }
            }
        }

        // 4 kotak fiducial sudut (identik dengan LjsPdfGenerator)
        val halfFid = (spec.fidSquareSizePt * 0.5f) * scale
        val corners = listOf(
            spec.fidLeftPt * scale to spec.fidTopPt * scale,
            spec.fidRightPt * scale to spec.fidTopPt * scale,
            spec.fidRightPt * scale to spec.fidBottomPt * scale,
            spec.fidLeftPt * scale to spec.fidBottomPt * scale
        )
        for ((fx, fy) in corners) {
            fillRect(fx - halfFid, fy - halfFid, fx + halfFid, fy + halfFid, 0xFF000000.toInt())
        }

        // Gambar seluruh bulatan persis pada TemplateCoordinateSpec
        val fidL = spec.fidLeftPt * scale
        val fidT = spec.fidTopPt * scale
        val fidW = spec.fidWidthPt * scale
        val fidH = spec.fidHeightPt * scale
        val rPx = spec.bubbleRadiusU * fidW

        for (b in spec.generateBubbleCoords()) {
            val cx = fidL + b.u * fidW
            val cy = fidT + b.v * fidH
            val isFilled = b.optionIndex in filled[b.questionNumber].orEmpty()
            val isFaint = faint[b.questionNumber] == b.optionIndex
            val fillCol = when {
                isFilled -> 0xFF181818.toInt()
                isFaint -> 0xFFD4D4D4.toInt() // Bekas hapus / goresan sangat tipis ~17% kegelapan -> zona MERAGUKAN
                else -> null
            }
            drawCircle(cx, cy, rPx, fillCol, 0xFF000000.toInt(), strokeW = 1.6f)
        }
        return pixels
    }

    private fun warpWithPerspectiveAndShadow(
        src: IntArray,
        srcW: Int,
        srcH: Int,
        dstW: Int,
        dstH: Int
    ): IntArray {
        // Petakan persegi halaman sumber ke quad miring di dalam kanvas tujuan
        val pad = 60.0
        val dstQuad = arrayOf(
            (pad + 22.0) to (pad + 14.0),
            (pad + srcW - 12.0) to (pad + 34.0),
            (pad + srcW - 26.0) to (pad + srcH - 12.0),
            (pad + 10.0) to (pad + srcH - 28.0)
        )
        val srcRect = arrayOf(
            0.0 to 0.0,
            (srcW - 1).toDouble() to 0.0,
            (srcW - 1).toDouble() to (srcH - 1).toDouble(),
            0.0 to (srcH - 1).toDouble()
        )
        // Inverse homography: dst -> src
        val hMat = PureKotlinOmrEngine.computeHomography(dstQuad, srcRect)
        val out = IntArray(dstW * dstH) { 0xFFD4DAE2.toInt() }

        for (y in 0 until dstH) {
            val shadowFactor = 0.78f + 0.22f * ((xRatio(y, dstH))) // Bayangan miring 22%
            val rowOff = y * dstW
            for (x in 0 until dstW) {
                val denom = hMat[6] * x + hMat[7] * y + hMat[8]
                val sx = ((hMat[0] * x + hMat[1] * y + hMat[2]) / denom).roundToInt()
                val sy = ((hMat[3] * x + hMat[4] * y + hMat[5]) / denom).roundToInt()
                if (sx in 0 until srcW && sy in 0 until srcH) {
                    val p = src[sy * srcW + sx]
                    val localShadow = (shadowFactor - 0.12f * (x.toFloat() / dstW)).coerceIn(0.62f, 1.0f)
                    val r = (((p shr 16) and 0xFF) * localShadow).roundToInt().coerceIn(0, 255)
                    val g = (((p shr 8) and 0xFF) * localShadow).roundToInt().coerceIn(0, 255)
                    val b = ((p and 0xFF) * localShadow).roundToInt().coerceIn(0, 255)
                    out[rowOff + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                }
            }
        }
        return out
    }

    private fun xRatio(v: Int, maxV: Int): Float = v.toFloat() / maxV.coerceAtLeast(1).toFloat()
}
