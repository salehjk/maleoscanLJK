package com.example.omr

import android.graphics.Bitmap
import android.graphics.PointF
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Mesin OMR Matematis Deterministik (Pure Kotlin) dengan:
 * - Ekstraksi luminansi + integral-image local adaptive thresholding (tahan bayangan & pencahayaan miring)
 * - Deteksi 4 kotak fiducial sudut dengan verifikasi white quiet-zone (menolak QR finder & logo)
 *   serta pemilihan segi empat optimal berdasarkan konsistensi ukuran & simetri perspektif
 * - Mode deteksi cepat real-time (LiveFiducialResult) langsung dari Y-plane CameraX (< 15 ms)
 * - Solusi Homografi Perspektif 8-DOF + warp bilinear ke ruang kanonik 1:1 TemplateCoordinateSpec
 * - Sub-pixel Ring-Contrast Grid Refinement per blok & per baris untuk mengatasi kertas bergelombang
 *   sehingga setiap bulatan terbaca tepat di pusat lingkaran tanpa meleset
 */
object PureKotlinOmrEngine {

    data class Vec2(val x: Float, val y: Float)

    data class DetectedQuad(
        val tl: Vec2,
        val tr: Vec2,
        val br: Vec2,
        val bl: Vec2,
        val foundFiducials: Boolean
    )

    data class FiducialCandidate(
        val cx: Float,
        val cy: Float,
        val bw: Float,
        val bh: Float,
        val side: Float,
        val solidity: Float,
        val quietZoneRatio: Float
    )

    data class LiveFiducialResult(
        val found: Boolean,
        val tl: Vec2 = Vec2(0f, 0f),
        val tr: Vec2 = Vec2(0f, 0f),
        val br: Vec2 = Vec2(0f, 0f),
        val bl: Vec2 = Vec2(0f, 0f),
        val frameWidth: Int = 1,
        val frameHeight: Int = 1,
        val isWellFramed: Boolean = false,
        val guidance: String = "Arahkan kamera ke 4 kotak hitam sudut LJS"
    )

    data class BubbleSamplingResult(
        val detections: List<QuestionDetection>,
        val refinedBubbles: List<BubbleCoord>,
        val alignmentScore: Float
    )

    // Precomputed trig tables untuk ring-contrast sub-pixel refinement
    private val RING_COS = FloatArray(16) { i -> cos(2.0 * PI * i / 16.0).toFloat() }
    private val RING_SIN = FloatArray(16) { i -> sin(2.0 * PI * i / 16.0).toFloat() }
    private val OUTER_ANGLES_DEG = floatArrayOf(42f, 66f, 90f, 114f, 138f, 222f, 246f, 270f, 294f, 318f)
    private val OUTER_COS = FloatArray(OUTER_ANGLES_DEG.size) { i -> cos(OUTER_ANGLES_DEG[i] * PI / 180.0).toFloat() }
    private val OUTER_SIN = FloatArray(OUTER_ANGLES_DEG.size) { i -> sin(OUTER_ANGLES_DEG[i] * PI / 180.0).toFloat() }

    fun processBitmap(
        source: Bitmap,
        defaultSpec: TemplateCoordinateSpec,
        availableTemplates: List<TemplateCoordinateSpec>,
        answerKeys: Map<Int, String> = emptyMap(),
        thresholds: OmrThresholds = OmrThresholds(),
        manualCorners: List<PointF>? = null,
        activeQuestionCount: Int? = null
    ): OmrScanOutput {
        val startNs = System.nanoTime()

        val workBitmap = scaleDownIfNeeded(source, maxDim = 1600)
        val w = workBitmap.width
        val h = workBitmap.height
        val pixels = IntArray(w * h)
        workBitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        val gray = pixelsToGray(pixels)

        // 1. Deteksi 4 sudut kotak fiducial (atau gunakan titik manual)
        val quad = if (manualCorners != null && manualCorners.size == 4) {
            DetectedQuad(
                Vec2(manualCorners[0].x, manualCorners[0].y),
                Vec2(manualCorners[1].x, manualCorners[1].y),
                Vec2(manualCorners[2].x, manualCorners[2].y),
                Vec2(manualCorners[3].x, manualCorners[3].y),
                true
            )
        } else {
            detectFiducialQuad(gray, w, h)
        }

        // 2. Warp perspektif awal ke ruang kanonik
        val canonW = 1000
        val canonH = (canonW / defaultSpec.fidAspectRatio).roundToInt().coerceIn(800, 1800)
        var warpedBitmap = warpPerspective(pixels, w, h, quad, canonW, canonH)

        // 3. Deteksi QR Code otomatis & orientasi 180°
        var detectedCode = tryDecodeTemplateCode(warpedBitmap, defaultSpec)
        if (detectedCode == null) {
            val rotated180 = rotate180(warpedBitmap)
            val code180 = tryDecodeTemplateCode(rotated180, defaultSpec)
            if (code180 != null) {
                warpedBitmap.recycle()
                warpedBitmap = rotated180
                detectedCode = code180
            } else {
                // Cek apakah orientasi 180° memiliki kecocokan grid bulatan jauh lebih kuat (untuk LJS tanpa QR Maleo)
                val upScore = quickGridScore(warpedBitmap, defaultSpec)
                val rotScore = quickGridScore(rotated180, defaultSpec)
                if (rotScore > upScore * 1.28f + 12f) {
                    warpedBitmap.recycle()
                    warpedBitmap = rotated180
                } else {
                    rotated180.recycle()
                }
            }
        }

        val activeSpec = if (detectedCode != null) {
            availableTemplates.firstOrNull { it.code.equals(detectedCode, ignoreCase = true) }
                ?: defaultSpec
        } else {
            defaultSpec
        }

        if (abs(activeSpec.fidAspectRatio - defaultSpec.fidAspectRatio) > 0.02f) {
            val newH = (canonW / activeSpec.fidAspectRatio).roundToInt().coerceIn(800, 1800)
            val rewarped = warpPerspective(pixels, w, h, quad, canonW, newH)
            warpedBitmap.recycle()
            warpedBitmap = rewarped
        }

        val effectiveActiveCount = (activeQuestionCount ?: activeSpec.questionCount)
            .coerceIn(1, activeSpec.questionCount)

        // 4. Auto-refinement koordinat bulatan + sampling hanya soal aktif 1..effectiveActiveCount
        val sampling = refineAndSampleAllBubbles(
            warpedBitmap = warpedBitmap,
            spec = activeSpec,
            answerKeys = answerKeys,
            thresholds = thresholds,
            activeQuestionCount = effectiveActiveCount
        )

        // 5. Render overlay visual tepat di pusat bulatan terkalibrasi
        val overlayBitmap = OmrOverlayRenderer.renderOverlay(
            warpedBitmap = warpedBitmap,
            spec = activeSpec,
            detections = sampling.detections,
            answerKeys = answerKeys,
            activeQuestionCount = effectiveActiveCount,
            refinedBubbles = sampling.refinedBubbles
        )

        if (workBitmap !== source) {
            workBitmap.recycle()
        }

        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
        return OmrScanOutput(
            warpedBitmap = warpedBitmap,
            overlayBitmap = overlayBitmap,
            detectedTemplateCode = detectedCode,
            usedSpec = activeSpec,
            fiducialsDetected = quad.foundFiducials,
            detectedCorners = listOf(
                PointF(quad.tl.x, quad.tl.y),
                PointF(quad.tr.x, quad.tr.y),
                PointF(quad.br.x, quad.br.y),
                PointF(quad.bl.x, quad.bl.y)
            ),
            questions = sampling.detections,
            processingTimeMs = elapsedMs,
            engineName = "Maleo OMR Presisi",
            refinedBubbles = sampling.refinedBubbles
        )
    }

    /**
     * Pelacakan 4 sudut fiducial secara real-time langsung dari Y-plane CameraX (< 15 ms/frame).
     * Mengembalikan koordinat ternormalisasi [0..1] dalam orientasi tegak (sesuai layar kamera).
     */
    fun detectFiducialQuadLive(
        yBytes: ByteArray,
        srcWidth: Int,
        srcHeight: Int,
        rowStride: Int,
        rotationDegrees: Int
    ): LiveFiducialResult {
        if (srcWidth < 64 || srcHeight < 64) {
            return LiveFiducialResult(found = false)
        }
        val targetShortSide = 360
        val shortSide = min(srcWidth, srcHeight)
        val step = (shortSide / targetShortSide).coerceAtLeast(1)
        val rawW = srcWidth / step
        val rawH = srcHeight / step
        if (rawW < 40 || rawH < 40) return LiveFiducialResult(found = false)

        val rot = ((rotationDegrees % 360) + 360) % 360
        val outW = if (rot == 90 || rot == 270) rawH else rawW
        val outH = if (rot == 90 || rot == 270) rawW else rawH
        val gray = IntArray(outW * outH)

        for (ry in 0 until rawH) {
            val srcRowOffset = ry * step * rowStride
            for (rx in 0 until rawW) {
                val srcIdx = srcRowOffset + rx * step
                val luma = if (srcIdx in yBytes.indices) (yBytes[srcIdx].toInt() and 0xFF) else 255
                val dx: Int
                val dy: Int
                when (rot) {
                    90 -> {
                        dx = rawH - 1 - ry
                        dy = rx
                    }
                    180 -> {
                        dx = rawW - 1 - rx
                        dy = rawH - 1 - ry
                    }
                    270 -> {
                        dx = ry
                        dy = rawW - 1 - rx
                    }
                    else -> {
                        dx = rx
                        dy = ry
                    }
                }
                gray[dy * outW + dx] = luma
            }
        }

        val quad = detectFiducialQuad(gray, outW, outH)
        if (!quad.foundFiducials) {
            return LiveFiducialResult(
                found = false,
                frameWidth = outW,
                frameHeight = outH,
                guidance = "Arahkan kamera ke 4 kotak hitam sudut LJS"
            )
        }

        val tlN = Vec2(quad.tl.x / outW, quad.tl.y / outH)
        val trN = Vec2(quad.tr.x / outW, quad.tr.y / outH)
        val brN = Vec2(quad.br.x / outW, quad.br.y / outH)
        val blN = Vec2(quad.bl.x / outW, quad.bl.y / outH)

        val topW = hypot(quad.tr.x - quad.tl.x, quad.tr.y - quad.tl.y)
        val botW = hypot(quad.br.x - quad.bl.x, quad.br.y - quad.bl.y)
        val leftH = hypot(quad.bl.x - quad.tl.x, quad.bl.y - quad.tl.y)
        val rightH = hypot(quad.br.x - quad.tr.x, quad.br.y - quad.tr.y)
        val diag1 = hypot(quad.br.x - quad.tl.x, quad.br.y - quad.tl.y)
        val diag2 = hypot(quad.bl.x - quad.tr.x, quad.bl.y - quad.tr.y)

        val avgW = (topW + botW) * 0.5f
        val avgH = (leftH + rightH) * 0.5f
        val wCoverage = avgW / outW
        val hCoverage = avgH / outH
        val wSym = min(topW, botW) / max(topW, botW).coerceAtLeast(1f)
        val hSym = min(leftH, rightH) / max(leftH, rightH).coerceAtLeast(1f)
        val diagSym = min(diag1, diag2) / max(diag1, diag2).coerceAtLeast(1f)

        val marginOk = listOf(tlN, trN, brN, blN).all {
            it.x in 0.025f..0.975f && it.y in 0.025f..0.975f
        }

        val guidance: String
        val wellFramed: Boolean
        when {
            !marginOk || wCoverage > 0.94f || hCoverage > 0.94f -> {
                wellFramed = false
                guidance = "Mundurkan sedikit agar 4 sudut terlihat utuh"
            }
            wCoverage < 0.36f || hCoverage < 0.34f -> {
                wellFramed = false
                guidance = "Dekatkan kamera ke lembar jawaban"
            }
            wSym < 0.80f || hSym < 0.80f || diagSym < 0.84f -> {
                wellFramed = false
                guidance = "Sejajarkan kamera agar lurus di atas kertas"
            }
            else -> {
                wellFramed = true
                guidance = "4 sudut terkunci! Tahan sebentar..."
            }
        }

        return LiveFiducialResult(
            found = true,
            tl = tlN,
            tr = trN,
            br = brN,
            bl = blN,
            frameWidth = outW,
            frameHeight = outH,
            isWellFramed = wellFramed,
            guidance = guidance
        )
    }

    internal fun pixelsToGray(pixels: IntArray): IntArray = IntArray(pixels.size) { idx ->
        val p = pixels[idx]
        val r = (p shr 16) and 0xFF
        val g = (p shr 8) and 0xFF
        val b = p and 0xFF
        (r * 77 + g * 150 + b * 29) shr 8
    }

    internal fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / longest.toFloat()
        val nw = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val nh = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, nw, nh, true)
    }

    internal fun tryDecodeTemplateCode(warped: Bitmap, spec: TemplateCoordinateSpec): String? {
        val padU = 0.08f
        val padV = 0.08f
        val left = ((spec.qrRect.left - padU) * warped.width).roundToInt().coerceIn(0, warped.width - 1)
        val top = ((spec.qrRect.top - padV) * warped.height).roundToInt().coerceIn(0, warped.height - 1)
        val right = ((spec.qrRect.right + padU) * warped.width).roundToInt().coerceIn(left + 1, warped.width)
        val bottom = ((spec.qrRect.bottom + padV) * warped.height).roundToInt().coerceIn(top + 1, warped.height)

        val cropW = right - left
        val cropH = bottom - top
        if (cropW >= 40 && cropH >= 40) {
            val crop = Bitmap.createBitmap(warped, left, top, cropW, cropH)
            val decoded = QrCodeHelper.extractTemplateCode(QrCodeHelper.decodeQrFromBitmap(crop))
            crop.recycle()
            if (decoded != null) return decoded
        }

        val topHalf = Bitmap.createBitmap(warped, 0, 0, warped.width, (warped.height * 0.55f).roundToInt().coerceAtLeast(48))
        val fallbackDecoded = QrCodeHelper.extractTemplateCode(QrCodeHelper.decodeQrFromBitmap(topHalf))
        topHalf.recycle()
        return fallbackDecoded
    }

    internal fun rotate180(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        val out = IntArray(w * h)
        val last = pixels.size - 1
        for (i in pixels.indices) {
            out[i] = pixels[last - i]
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(out, 0, w, 0, 0, w, h)
        }
    }

    private fun quickGridScore(warped: Bitmap, spec: TemplateCoordinateSpec): Float {
        val w = warped.width
        val h = warped.height
        val pixels = IntArray(w * h)
        warped.getPixels(pixels, 0, w, 0, 0, w, h)
        val gray = pixelsToGray(pixels)
        val rPx = spec.bubbleRadiusU * w
        var sum = 0f
        var count = 0
        for (block in spec.blocks) {
            val stepRow = max(1, block.count / 4)
            var r = 0
            while (r < block.count) {
                val cy = (block.firstBubbleV + r * block.rowStepV) * h
                for (opt in 0 until spec.optionCount) {
                    val cx = (block.firstBubbleU + opt * block.optionStepU) * w
                    sum += evaluateBubbleRingContrast(gray, w, h, cx, cy, rPx)
                    count++
                }
                r += stepRow
            }
        }
        return if (count > 0) sum / count else 0f
    }

    /**
     * Deteksi 4 kotak fiducial hitam solid dengan:
     *  - Integral image local adaptive thresholding O(1)/piksel
     *  - BFS connected components dengan ambang area adaptif (mendukung jarak dekat maupun jauh)
     *  - Verifikasi white quiet-zone dua lapis (menolak kotak finder QR & logo header)
     *  - Pemilihan quad 4 sudut optimal berbasis konsistensi ukuran & simetri perspektif
     */
    internal fun detectFiducialQuad(gray: IntArray, w: Int, h: Int): DetectedQuad {
        val integral = LongArray((w + 1) * (h + 1))
        for (y in 0 until h) {
            var rowSum = 0L
            val rowOff = y * w
            val intRow = (y + 1) * (w + 1)
            val prevRow = y * (w + 1)
            for (x in 0 until w) {
                rowSum += gray[rowOff + x]
                integral[intRow + x + 1] = integral[prevRow + x + 1] + rowSum
            }
        }

        val winRadius = (min(w, h) * 0.042f).roundToInt().coerceIn(10, 44)
        val binary = BooleanArray(w * h)
        for (y in 0 until h) {
            val y1 = max(0, y - winRadius)
            val y2 = min(h - 1, y + winRadius)
            val rowOff = y * w
            val intY2 = (y2 + 1) * (w + 1)
            val intY1 = y1 * (w + 1)
            for (x in 0 until w) {
                val x1 = max(0, x - winRadius)
                val x2 = min(w - 1, x + winRadius)
                val count = (x2 - x1 + 1) * (y2 - y1 + 1)
                val sum = integral[intY2 + x2 + 1] -
                    integral[intY1 + x2 + 1] -
                    integral[intY2 + x1] +
                    integral[intY1 + x1]
                val localMean = (sum / count).toInt()
                val g = gray[rowOff + x]
                binary[rowOff + x] = g < (localMean - 26) && g < 168
            }
        }

        val visited = BooleanArray(w * h)
        val queue = IntArray(w * h)
        val imgArea = (w * h).toFloat()
        val minArea = (imgArea * 0.00006f).toInt().coerceAtLeast(20)
        val maxArea = (imgArea * 0.015f).toInt().coerceAtLeast(minArea + 10)

        val candidates = mutableListOf<FiducialCandidate>()

        for (y in 2 until h - 2) {
            for (x in 2 until w - 2) {
                val startIdx = y * w + x
                if (!binary[startIdx] || visited[startIdx]) continue

                var head = 0
                var tail = 0
                queue[tail++] = startIdx
                visited[startIdx] = true

                var minX = x
                var maxX = x
                var minY = y
                var maxY = y
                var area = 0
                var sumX = 0L
                var sumY = 0L

                while (head < tail) {
                    val idx = queue[head++]
                    val cy = idx / w
                    val cx = idx - cy * w
                    area++
                    sumX += cx
                    sumY += cy
                    if (cx < minX) minX = cx
                    if (cx > maxX) maxX = cx
                    if (cy < minY) minY = cy
                    if (cy > maxY) maxY = cy

                    if (cx > 0) {
                        val n = idx - 1
                        if (binary[n] && !visited[n]) { visited[n] = true; queue[tail++] = n }
                    }
                    if (cx < w - 1) {
                        val n = idx + 1
                        if (binary[n] && !visited[n]) { visited[n] = true; queue[tail++] = n }
                    }
                    if (cy > 0) {
                        val n = idx - w
                        if (binary[n] && !visited[n]) { visited[n] = true; queue[tail++] = n }
                    }
                    if (cy < h - 1) {
                        val n = idx + w
                        if (binary[n] && !visited[n]) { visited[n] = true; queue[tail++] = n }
                    }
                }

                if (area in minArea..maxArea) {
                    val bw = (maxX - minX + 1).toFloat()
                    val bh = (maxY - minY + 1).toFloat()
                    val aspect = bw / bh
                    val solidity = area.toFloat() / (bw * bh)
                    // Kotak hitam solid: solidity >= 0.82 (lingkaran bulatan ~0.785 tereliminasi)
                    if (aspect in 0.70f..1.42f && solidity >= 0.82f) {
                        val cx = sumX.toFloat() / area
                        val cy = sumY.toFloat() / area
                        val centerGray = meanGrayInBox(gray, w, h, cx, cy, max(1f, min(bw, bh) * 0.25f))
                        if (centerGray < 120f) {
                            val qzRatio = measureWhiteQuietZone(gray, w, h, cx, cy, bw, bh, centerGray)
                            if (qzRatio >= 0.68f) {
                                candidates.add(
                                    FiducialCandidate(
                                        cx = cx,
                                        cy = cy,
                                        bw = bw,
                                        bh = bh,
                                        side = (bw + bh) * 0.5f,
                                        solidity = solidity,
                                        quietZoneRatio = qzRatio
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        return selectBestFiducialQuad(candidates, w, h)
    }

    /**
     * Memeriksa apakah kotak fiducial dikelilingi margin putih bersih di 2 lapis luar
     * (1.30x dan 1.72x setengah sisi). Ini langsung membedakan fiducial kertas dari
     * kotak finder QR Code (yang selalu dikelilingi bingkai hitam pada lapisan 1.67x) maupun logo.
     */
    internal fun measureWhiteQuietZone(
        gray: IntArray,
        w: Int,
        h: Int,
        cx: Float,
        cy: Float,
        bw: Float,
        bh: Float,
        centerGray: Float
    ): Float {
        val hw = bw * 0.5f
        val hh = bh * 0.5f
        val brightThreshold = min(190f, centerGray + 42f)
        val rings = floatArrayOf(1.32f, 1.74f)
        var bright = 0
        var total = 0

        for (scale in rings) {
            val rx = hw * scale + 1.5f
            val ry = hh * scale + 1.5f
            val sampleOffsets = arrayOf(
                -rx to -ry, 0f to -ry, rx to -ry,
                rx to 0f, rx to ry, 0f to ry,
                -rx to ry, -rx to 0f
            )
            for ((dx, dy) in sampleOffsets) {
                val px = (cx + dx).roundToInt()
                val py = (cy + dy).roundToInt()
                if (px in 0 until w && py in 0 until h) {
                    total++
                    if (gray[py * w + px] >= brightThreshold) bright++
                }
            }
        }
        return if (total >= 8) bright.toFloat() / total.toFloat() else 0f
    }

    private fun meanGrayInBox(gray: IntArray, w: Int, h: Int, cx: Float, cy: Float, halfR: Float): Float {
        val x0 = (cx - halfR).roundToInt().coerceIn(0, w - 1)
        val x1 = (cx + halfR).roundToInt().coerceIn(0, w - 1)
        val y0 = (cy - halfR).roundToInt().coerceIn(0, h - 1)
        val y1 = (cy + halfR).roundToInt().coerceIn(0, h - 1)
        var sum = 0L
        var cnt = 0
        for (y in y0..y1) {
            val off = y * w
            for (x in x0..x1) {
                sum += gray[off + x]
                cnt++
            }
        }
        return if (cnt > 0) sum.toFloat() / cnt else 255f
    }

    /**
     * Memilih 4 sudut fiducial terbaik (TL, TR, BR, BL) dari daftar kandidat dengan memeriksa:
     *  - Konsistensi ukuran antar 4 kotak fiducial (maxSide/minSide <= 1.55)
     *  - Konveksitas segi empat
     *  - Simetri sisi berhadapan & diagonal (toleran perspektif kamera nyata)
     *  - Rasio aspek halaman LJS portrait (0.46 .. 1.08)
     *  - Luas area terluar terbesar sehingga tidak salah pilih penanda tengah/kecil
     */
    internal fun selectBestFiducialQuad(
        candidates: List<FiducialCandidate>,
        w: Int,
        h: Int
    ): DetectedQuad {
        if (candidates.size >= 4) {
            val ranked = candidates.sortedByDescending { it.side * it.solidity * it.quietZoneRatio }.take(28)

            // Ambil maks 7 kandidat terdekat ke masing-masing sudut layar
            val tlPool = ranked.sortedBy { (it.cx / w) + (it.cy / h) }.take(7)
            val trPool = ranked.sortedBy { ((w - it.cx) / w) + (it.cy / h) }.take(7)
            val brPool = ranked.sortedBy { ((w - it.cx) / w) + ((h - it.cy) / h) }.take(7)
            val blPool = ranked.sortedBy { (it.cx / w) + ((h - it.cy) / h) }.take(7)

            val minSpanW = w * 0.24f
            val minSpanH = h * 0.26f
            val imgArea = (w * h).toFloat()

            var bestScore = Float.NEGATIVE_INFINITY
            var bestQuad: DetectedQuad? = null

            for (tl in tlPool) {
                for (tr in trPool) {
                    if (tr === tl || tr.cx <= tl.cx + minSpanW * 0.6f) continue
                    val topW = hypot(tr.cx - tl.cx, tr.cy - tl.cy)
                    if (topW < minSpanW) continue

                    for (br in brPool) {
                        if (br === tl || br === tr || br.cy <= tr.cy + minSpanH * 0.6f) continue
                        val rightH = hypot(br.cx - tr.cx, br.cy - tr.cy)
                        if (rightH < minSpanH) continue

                        for (bl in blPool) {
                            if (bl === tl || bl === tr || bl === br) continue
                            if (bl.cy <= tl.cy + minSpanH * 0.6f || br.cx <= bl.cx + minSpanW * 0.6f) continue

                            // 1. Konsistensi ukuran 4 kotak fiducial
                            val minSide = min(min(tl.side, tr.side), min(br.side, bl.side))
                            val maxSide = max(max(tl.side, tr.side), max(br.side, bl.side))
                            if (maxSide > minSide * 1.58f) continue

                            val botW = hypot(br.cx - bl.cx, br.cy - bl.cy)
                            val leftH = hypot(bl.cx - tl.cx, bl.cy - tl.cy)
                            if (botW < minSpanW || leftH < minSpanH) continue

                            // 2. Cek konveksitas ketat (urutan searah jarum jam TL->TR->BR->BL)
                            if (!isConvexClockwise(tl, tr, br, bl)) continue

                            // 3. Simetri perspektif (trapesium wajar, bukan segitiga acak)
                            val wSym = min(topW, botW) / max(topW, botW)
                            val hSym = min(leftH, rightH) / max(leftH, rightH)
                            if (wSym < 0.72f || hSym < 0.72f) continue

                            val diag1 = hypot(br.cx - tl.cx, br.cy - tl.cy)
                            val diag2 = hypot(bl.cx - tr.cx, bl.cy - tr.cy)
                            val dSym = min(diag1, diag2) / max(diag1, diag2)
                            if (dSym < 0.76f) continue

                            // 4. Rasio aspek LJS (LJS 20/50/100 berada di kisaran 0.68 .. 0.78)
                            val avgW = (topW + botW) * 0.5f
                            val avgH = (leftH + rightH) * 0.5f
                            val aspect = avgW / avgH
                            if (aspect !in 0.48f..1.05f) continue

                            // 5. Skor gabungan: area terbesar + simetri + keseragaman ukuran + kualitas kotak
                            val quadArea = quadArea(tl, tr, br, bl) / imgArea
                            val sizeUniformity = minSide / maxSide
                            val avgQuality = ((tl.solidity + tr.solidity + br.solidity + bl.solidity) * 0.25f) *
                                ((tl.quietZoneRatio + tr.quietZoneRatio + br.quietZoneRatio + bl.quietZoneRatio) * 0.25f)
                            val aspectBonus = 1f - abs(aspect - 0.74f).coerceAtMost(0.4f)

                            val score = quadArea * 3.8f +
                                (wSym + hSym + dSym) * 0.75f +
                                sizeUniformity * 1.2f +
                                avgQuality * 1.6f +
                                aspectBonus * 0.8f

                            if (score > bestScore) {
                                bestScore = score
                                bestQuad = DetectedQuad(
                                    tl = Vec2(tl.cx, tl.cy),
                                    tr = Vec2(tr.cx, tr.cy),
                                    br = Vec2(br.cx, br.cy),
                                    bl = Vec2(bl.cx, bl.cy),
                                    foundFiducials = true
                                )
                            }
                        }
                    }
                }
            }

            if (bestQuad != null) return bestQuad
        }

        // Fallback proporsi standar A4 jika 4 kotak fiducial tidak terlihat
        val fxL = w * (88f / 595f)
        val fxR = w * (507f / 595f)
        val fyT = h * (175f / 842f)
        val fyB = h * (721f / 842f)
        return DetectedQuad(
            tl = Vec2(fxL, fyT),
            tr = Vec2(fxR, fyT),
            br = Vec2(fxR, fyB),
            bl = Vec2(fxL, fyB),
            foundFiducials = false
        )
    }

    private fun isConvexClockwise(a: FiducialCandidate, b: FiducialCandidate, c: FiducialCandidate, d: FiducialCandidate): Boolean {
        fun cross(p1: FiducialCandidate, p2: FiducialCandidate, p3: FiducialCandidate): Float =
            (p2.cx - p1.cx) * (p3.cy - p2.cy) - (p2.cy - p1.cy) * (p3.cx - p2.cx)
        val c1 = cross(a, b, c)
        val c2 = cross(b, c, d)
        val c3 = cross(c, d, a)
        val c4 = cross(d, a, b)
        return c1 > 0f && c2 > 0f && c3 > 0f && c4 > 0f
    }

    private fun quadArea(a: FiducialCandidate, b: FiducialCandidate, c: FiducialCandidate, d: FiducialCandidate): Float {
        val s1 = a.cx * b.cy + b.cx * c.cy + c.cx * d.cy + d.cx * a.cy
        val s2 = a.cy * b.cx + b.cy * c.cx + c.cy * d.cx + d.cy * a.cx
        return abs(s1 - s2) * 0.5f
    }

    internal fun warpPerspective(
        srcPixels: IntArray,
        srcW: Int,
        srcH: Int,
        quad: DetectedQuad,
        dstW: Int,
        dstH: Int
    ): Bitmap {
        val outPixels = warpPixelsToArray(srcPixels, srcW, srcH, quad, dstW, dstH)
        return Bitmap.createBitmap(dstW, dstH, Bitmap.Config.ARGB_8888).apply {
            setPixels(outPixels, 0, dstW, 0, 0, dstW, dstH)
        }
    }

    internal fun warpPixelsToArray(
        srcPixels: IntArray,
        srcW: Int,
        srcH: Int,
        quad: DetectedQuad,
        dstW: Int,
        dstH: Int
    ): IntArray {
        val dstPts = arrayOf(
            0.0 to 0.0,
            (dstW - 1).toDouble() to 0.0,
            (dstW - 1).toDouble() to (dstH - 1).toDouble(),
            0.0 to (dstH - 1).toDouble()
        )
        val srcPts = arrayOf(
            quad.tl.x.toDouble() to quad.tl.y.toDouble(),
            quad.tr.x.toDouble() to quad.tr.y.toDouble(),
            quad.br.x.toDouble() to quad.br.y.toDouble(),
            quad.bl.x.toDouble() to quad.bl.y.toDouble()
        )

        val hMat = computeHomography(dstPts, srcPts)
        val outPixels = IntArray(dstW * dstH)

        val h00 = hMat[0]; val h01 = hMat[1]; val h02 = hMat[2]
        val h10 = hMat[3]; val h11 = hMat[4]; val h12 = hMat[5]
        val h20 = hMat[6]; val h21 = hMat[7]; val h22 = hMat[8]

        val maxX = srcW - 2
        val maxY = srcH - 2

        for (y in 0 until dstH) {
            val rowOff = y * dstW
            val hy0 = h01 * y + h02
            val hy1 = h11 * y + h12
            val hy2 = h21 * y + h22
            for (x in 0 until dstW) {
                val denom = h20 * x + hy2
                if (abs(denom) < 1e-9) {
                    outPixels[rowOff + x] = 0xFFFFFFFF.toInt()
                    continue
                }
                val sx = (h00 * x + hy0) / denom
                val sy = (h10 * x + hy1) / denom

                if (sx < 0.0 || sy < 0.0 || sx >= maxX || sy >= maxY) {
                    val cx = sx.roundToInt().coerceIn(0, srcW - 1)
                    val cy = sy.roundToInt().coerceIn(0, srcH - 1)
                    outPixels[rowOff + x] = srcPixels[cy * srcW + cx]
                } else {
                    val ix = sx.toInt()
                    val iy = sy.toInt()
                    val fx = (sx - ix).toFloat()
                    val fy = (sy - iy).toFloat()
                    val ifx = 1f - fx
                    val ify = 1f - fy

                    val p00 = srcPixels[iy * srcW + ix]
                    val p10 = srcPixels[iy * srcW + ix + 1]
                    val p01 = srcPixels[(iy + 1) * srcW + ix]
                    val p11 = srcPixels[(iy + 1) * srcW + ix + 1]

                    val w00 = ifx * ify
                    val w10 = fx * ify
                    val w01 = ifx * fy
                    val w11 = fx * fy

                    val r = (((p00 shr 16) and 0xFF) * w00 + ((p10 shr 16) and 0xFF) * w10 +
                        ((p01 shr 16) and 0xFF) * w01 + ((p11 shr 16) and 0xFF) * w11).roundToInt()
                    val g = (((p00 shr 8) and 0xFF) * w00 + ((p10 shr 8) and 0xFF) * w10 +
                        ((p01 shr 8) and 0xFF) * w01 + ((p11 shr 8) and 0xFF) * w11).roundToInt()
                    val b = ((p00 and 0xFF) * w00 + (p10 and 0xFF) * w10 +
                        (p01 and 0xFF) * w01 + (p11 and 0xFF) * w11).roundToInt()

                    outPixels[rowOff + x] = (0xFF shl 24) or
                        (r.coerceIn(0, 255) shl 16) or
                        (g.coerceIn(0, 255) shl 8) or
                        b.coerceIn(0, 255)
                }
            }
        }
        return outPixels
    }

    internal fun computeHomography(
        from: Array<Pair<Double, Double>>,
        to: Array<Pair<Double, Double>>
    ): DoubleArray {
        val a = Array(8) { DoubleArray(9) }
        for (i in 0 until 4) {
            val (x, y) = from[i]
            val (u, v) = to[i]
            val r1 = i * 2
            a[r1][0] = x; a[r1][1] = y; a[r1][2] = 1.0
            a[r1][3] = 0.0; a[r1][4] = 0.0; a[r1][5] = 0.0
            a[r1][6] = -u * x; a[r1][7] = -u * y; a[r1][8] = u

            val r2 = r1 + 1
            a[r2][0] = 0.0; a[r2][1] = 0.0; a[r2][2] = 0.0
            a[r2][3] = x; a[r2][4] = y; a[r2][5] = 1.0
            a[r2][6] = -v * x; a[r2][7] = -v * y; a[r2][8] = v
        }

        for (col in 0 until 8) {
            var pivot = col
            var maxVal = abs(a[col][col])
            for (r in col + 1 until 8) {
                val v = abs(a[r][col])
                if (v > maxVal) {
                    maxVal = v
                    pivot = r
                }
            }
            if (pivot != col) {
                val tmp = a[col]
                a[col] = a[pivot]
                a[pivot] = tmp
            }
            val diag = a[col][col]
            if (abs(diag) < 1e-12) continue
            for (c in col..8) a[col][c] /= diag
            for (r in 0 until 8) {
                if (r == col) continue
                val factor = a[r][col]
                for (c in col..8) a[r][c] -= factor * a[col][c]
            }
        }

        return doubleArrayOf(
            a[0][8], a[1][8], a[2][8],
            a[3][8], a[4][8], a[5][8],
            a[6][8], a[7][8], 1.0
        )
    }

    /**
     * Pipeline presisi: kalibrasi sub-piksel koordinat bulatan + sampling + klasifikasi.
     * Dipakai bersama oleh MaleoOmrEngine (OpenCV) dan PureKotlinOmrEngine.
     */
    fun refineAndSampleAllBubbles(
        warpedBitmap: Bitmap,
        spec: TemplateCoordinateSpec,
        answerKeys: Map<Int, String>,
        thresholds: OmrThresholds,
        activeQuestionCount: Int = spec.questionCount
    ): BubbleSamplingResult {
        val w = warpedBitmap.width
        val h = warpedBitmap.height
        val pixels = IntArray(w * h)
        warpedBitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        return refineAndSampleFromPixels(pixels, w, h, spec, answerKeys, thresholds, activeQuestionCount)
    }

    fun sampleAllBubbles(
        warpedBitmap: Bitmap,
        spec: TemplateCoordinateSpec,
        answerKeys: Map<Int, String>,
        thresholds: OmrThresholds,
        activeQuestionCount: Int = spec.questionCount
    ): List<QuestionDetection> =
        refineAndSampleAllBubbles(warpedBitmap, spec, answerKeys, thresholds, activeQuestionCount).detections

    internal fun sampleAllBubblesFromPixels(
        pixels: IntArray,
        w: Int,
        h: Int,
        spec: TemplateCoordinateSpec,
        answerKeys: Map<Int, String>,
        thresholds: OmrThresholds,
        activeQuestionCount: Int = spec.questionCount
    ): List<QuestionDetection> =
        refineAndSampleFromPixels(pixels, w, h, spec, answerKeys, thresholds, activeQuestionCount).detections

    internal fun refineAndSampleFromPixels(
        pixels: IntArray,
        w: Int,
        h: Int,
        spec: TemplateCoordinateSpec,
        answerKeys: Map<Int, String>,
        thresholds: OmrThresholds,
        activeQuestionCount: Int = spec.questionCount
    ): BubbleSamplingResult {
        val rawGray = pixelsToGray(pixels)
        // Normalisasi pencahayaan skala halaman (radius ~95 px) agar bayangan miring rata namun kontras pensil 2B/HB tetap 100% utuh
        val gray = flattenIllumination(rawGray, w, h)
        val (refinedBubbles, alignScore) = refineBubbleCoordinates(gray, w, h, spec)
        val maxQ = activeQuestionCount.coerceIn(1, spec.questionCount)
        val coordsByQ = refinedBubbles
            .filter { it.questionNumber in 1..maxQ }
            .groupBy { it.questionNumber }
        val labels = spec.optionLabels
        val results = ArrayList<QuestionDetection>(maxQ)

        for (q in 1..maxQ) {
            val bubbles = coordsByQ[q].orEmpty()
            val rawRatios = bubbles.map { b ->
                sampleSingleBubble(
                    gray = gray,
                    w = w,
                    h = h,
                    cx = b.u * w,
                    cy = b.v * h,
                    radiusPx = b.radiusU * w
                )
            }
            // Kompensasi baseline baris: hilangkan noise kertas / bayangan lokal / huruf cetak kecil di dalam bulatan
            val normalizedRatios = if (rawRatios.size >= 3) {
                val sortedAsc = rawRatios.sorted()
                val rowFloor = min(sortedAsc[1] * 0.85f, 0.16f)
                rawRatios.map { ((it - rowFloor).coerceAtLeast(0f) / (1f - rowFloor).coerceAtLeast(0.5f)).coerceIn(0f, 1f) }
            } else {
                rawRatios
            }
            results.add(
                BubbleClassifier.classifyQuestion(
                    questionNumber = q,
                    optionLabels = labels,
                    fillRatios = normalizedRatios,
                    thresholds = thresholds,
                    answerKey = answerKeys[q]
                )
            )
        }
        return BubbleSamplingResult(
            detections = results,
            refinedBubbles = refinedBubbles,
            alignmentScore = alignScore
        )
    }

    /**
     * Normalisasi bayangan skala halaman berbasis integral image O(1)/piksel dengan radius besar (~95 px).
     * Menghapus gradien pencahayaan/bayangan kamera tanpa memudarkan kontras arsiran pensil 2B/HB.
     */
    internal fun flattenIllumination(gray: IntArray, w: Int, h: Int): IntArray {
        val integral = LongArray((w + 1) * (h + 1))
        for (y in 0 until h) {
            var rowSum = 0L
            val rowOff = y * w
            val intRow = (y + 1) * (w + 1)
            val prevRow = y * (w + 1)
            for (x in 0 until w) {
                rowSum += gray[rowOff + x]
                integral[intRow + x + 1] = integral[prevRow + x + 1] + rowSum
            }
        }
        val rad = (min(w, h) * 0.095f).roundToInt().coerceIn(48, 120)
        val out = IntArray(w * h)
        for (y in 0 until h) {
            val y1 = max(0, y - rad)
            val y2 = min(h - 1, y + rad)
            val rowOff = y * w
            val intY2 = (y2 + 1) * (w + 1)
            val intY1 = y1 * (w + 1)
            for (x in 0 until w) {
                val x1 = max(0, x - rad)
                val x2 = min(w - 1, x + rad)
                val cnt = (x2 - x1 + 1) * (y2 - y1 + 1)
                val bg = (integral[intY2 + x2 + 1] -
                    integral[intY1 + x2 + 1] -
                    integral[intY2 + x1] +
                    integral[intY1 + x1]) / cnt
                val safeBg = bg.coerceAtLeast(40L)
                out[rowOff + x] = ((gray[rowOff + x] * 232L) / safeBg).toInt().coerceIn(0, 255)
            }
        }
        return out
    }

    /**
     * Sub-pixel Ring-Contrast Grid Refinement:
     * Mengunci setiap blok dan baris soal tepat ke lingkaran cetak asli di foto kertas
     * (tahan terhadap kertas melengkung/kusut, skala cetak printer 96-100%, maupun distorsi lensa).
     */
    internal fun refineBubbleCoordinates(
        gray: IntArray,
        w: Int,
        h: Int,
        spec: TemplateCoordinateSpec
    ): Pair<List<BubbleCoord>, Float> {
        val labels = spec.optionLabels
        val rPx = spec.bubbleRadiusU * w
        val refined = ArrayList<BubbleCoord>(spec.questionCount * spec.optionCount)
        var totalBlockScore = 0f
        var blockCount = 0

        for (block in spec.blocks) {
            // Batas aman pergeseran blok (< 65% jarak antar opsi agar tidak pernah melompat ke opsi sebelah)
            val maxShiftU = min(0.032f, block.optionStepU * 0.62f)
            val maxShiftV = min(0.032f, block.rowStepV * 0.65f)
            val rowSampleStep = max(1, block.count / 5)

            // Tahap 1: Pencarian kasar posisi blok (step 0.004)
            var coarseDu = 0f
            var coarseDv = 0f
            var bestCoarse = evaluateBlockScore(gray, w, h, block, spec.optionCount, rPx, 0f, 0f, rowSampleStep)
            val baseCoarse = bestCoarse

            var du = -maxShiftU
            while (du <= maxShiftU + 1e-4f) {
                var dv = -maxShiftV
                while (dv <= maxShiftV + 1e-4f) {
                    val regPenalty = (abs(du) + abs(dv)) * 45f
                    val score = evaluateBlockScore(gray, w, h, block, spec.optionCount, rPx, du, dv, rowSampleStep) - regPenalty
                    if (score > bestCoarse) {
                        bestCoarse = score
                        coarseDu = du
                        coarseDv = dv
                    }
                    dv += 0.004f
                }
                du += 0.004f
            }

            if (bestCoarse < 12f || bestCoarse < baseCoarse + 0.5f) {
                coarseDu = 0f
                coarseDv = 0f
            }

            // Tahap 2: Penguncian halus blok pada seluruh baris (step 0.001 = 1 px pada kanvas 1000 px)
            var fineDu = coarseDu
            var fineDv = coarseDv
            var bestFine = evaluateBlockScore(gray, w, h, block, spec.optionCount, rPx, fineDu, fineDv, 1)

            var fdu = (coarseDu - 0.005f).coerceAtLeast(-maxShiftU)
            val fduMax = (coarseDu + 0.005f).coerceAtMost(maxShiftU)
            while (fdu <= fduMax + 1e-4f) {
                var fdv = (coarseDv - 0.005f).coerceAtLeast(-maxShiftV)
                val fdvMax = (coarseDv + 0.005f).coerceAtMost(maxShiftV)
                while (fdv <= fdvMax + 1e-4f) {
                    val regPenalty = (abs(fdu - coarseDu) + abs(fdv - coarseDv)) * 20f
                    val score = evaluateBlockScore(gray, w, h, block, spec.optionCount, rPx, fdu, fdv, 1) - regPenalty
                    if (score > bestFine) {
                        bestFine = score
                        fineDu = fdu
                        fineDv = fdv
                    }
                    fdv += 0.001f
                }
                fdu += 0.001f
            }

            totalBlockScore += bestFine
            blockCount++

            // Tahap 3: Kompensasi mikro per-baris (+/- 0.004 = +/- 4 px) untuk kertas melengkung/kusut
            val microRange = 0.004f
            for (row in 0 until block.count) {
                val qNum = block.startQuestion + row
                if (qNum > spec.questionCount) break

                val baseV = block.firstBubbleV + row * block.rowStepV + fineDv
                val baseU = block.firstBubbleU + fineDu
                val baseRowScore = evaluateRowScore(gray, w, h, baseU, baseV, block.optionStepU, spec.optionCount, rPx)

                var rowDu = 0f
                var rowDv = 0f
                var bestRowScore = baseRowScore

                var rdu = -microRange
                while (rdu <= microRange + 1e-4f) {
                    var rdv = -microRange
                    while (rdv <= microRange + 1e-4f) {
                        if (abs(rdu) > 1e-5f || abs(rdv) > 1e-5f) {
                            val s = evaluateRowScore(
                                gray, w, h,
                                baseU + rdu, baseV + rdv,
                                block.optionStepU, spec.optionCount, rPx
                            )
                            if (s > bestRowScore) {
                                bestRowScore = s
                                rowDu = rdu
                                rowDv = rdv
                            }
                        }
                        rdv += 0.001f
                    }
                    rdu += 0.001f
                }

                // Terapkan pergeseran mikro hanya jika meningkatkan kontras cincin secara nyata
                val applyMicro = bestRowScore > baseRowScore * 1.04f + 2.5f
                val finalU0 = baseU + if (applyMicro) rowDu else 0f
                val finalV = baseV + if (applyMicro) rowDv else 0f

                for (opt in 0 until spec.optionCount) {
                    refined.add(
                        BubbleCoord(
                            questionNumber = qNum,
                            optionIndex = opt,
                            optionLabel = labels[opt],
                            u = (finalU0 + opt * block.optionStepU).coerceIn(0.01f, 0.99f),
                            v = finalV.coerceIn(0.01f, 0.99f),
                            radiusU = spec.bubbleRadiusU
                        )
                    )
                }
            }
        }

        val sorted = refined.sortedWith(compareBy<BubbleCoord> { it.questionNumber }.thenBy { it.optionIndex })
        val meanScore = if (blockCount > 0) totalBlockScore / blockCount else 0f
        return sorted to meanScore
    }

    private fun evaluateBlockScore(
        gray: IntArray,
        w: Int,
        h: Int,
        block: QuestionBlockSpec,
        optionCount: Int,
        rPx: Float,
        du: Float,
        dv: Float,
        rowStep: Int
    ): Float {
        var sum = 0f
        var count = 0
        var r = 0
        while (r < block.count) {
            val cy = (block.firstBubbleV + r * block.rowStepV + dv) * h
            for (opt in 0 until optionCount) {
                val cx = (block.firstBubbleU + opt * block.optionStepU + du) * w
                sum += evaluateBubbleRingContrast(gray, w, h, cx, cy, rPx)
                count++
            }
            r += rowStep
        }
        return if (count > 0) sum / count else 0f
    }

    private fun evaluateRowScore(
        gray: IntArray,
        w: Int,
        h: Int,
        firstU: Float,
        v: Float,
        optionStepU: Float,
        optionCount: Int,
        rPx: Float
    ): Float {
        val cy = v * h
        var sum = 0f
        for (opt in 0 until optionCount) {
            val cx = (firstU + opt * optionStepU) * w
            sum += evaluateBubbleRingContrast(gray, w, h, cx, cy, rPx)
        }
        return sum / optionCount.coerceAtLeast(1)
    }

    /**
     * Mengukur kontras antara halo kertas putih luar (1.34R di atas/bawah) dan garis cincin lingkaran
     * cetak (0.98R). Mencapai puncak tajam tepat saat (cx, cy) berada persis di pusat bulatan,
     * baik untuk bulatan kosong maupun bulatan yang sudah dihitamkan.
     */
    private fun evaluateBubbleRingContrast(
        gray: IntArray,
        w: Int,
        h: Int,
        cx: Float,
        cy: Float,
        rPx: Float
    ): Float {
        val rRing = rPx * 0.98f
        val rOuter = rPx * 1.34f
        if (cx - rOuter < 1f || cx + rOuter >= w - 1f || cy - rOuter < 1f || cy + rOuter >= h - 1f) {
            return -50f
        }

        var ringSum = 0
        for (i in 0 until 16) {
            val px = (cx + RING_COS[i] * rRing).roundToInt()
            val py = (cy + RING_SIN[i] * rRing).roundToInt()
            ringSum += gray[py * w + px]
        }

        var outerSum = 0
        for (i in OUTER_COS.indices) {
            val px = (cx + OUTER_COS[i] * rOuter).roundToInt()
            val py = (cy + OUTER_SIN[i] * rOuter).roundToInt()
            outerSum += gray[py * w + px]
        }

        return (outerSum.toFloat() / OUTER_COS.size) - (ringSum.toFloat() / 16f)
    }

    /**
     * Menghitung rasio pengisian bulatan [0..1] dengan sensitivitas ganda untuk Pulpen & Pensil 2B/HB:
     *  - Menggunakan cincin kertas lokal persentil ke-82 sebagai acuan putih (tahan bayangan miring)
     *  - Menggabungkan:
     *    1. Kegelapan rata-rata terkalibrasi untuk grafit pensil (normRange = 0.45 * paperLuma)
     *    2. Fraksi piksel arsiran grafit (cutoff = paperLuma - max(22, 0.145 * paperLuma))
     *    3. Kegelapan inti 60% piksel tergelap (menangkap goresan pensil yang tidak 100% padat merata)
     */
    private fun sampleSingleBubble(
        gray: IntArray,
        w: Int,
        h: Int,
        cx: Float,
        cy: Float,
        radiusPx: Float
    ): Float {
        val bgInner = radiusPx * 1.24f
        val bgOuter = radiusPx * 1.95f
        val bgInnerSq = bgInner * bgInner
        val bgOuterSq = bgOuter * bgOuter
        val minBgX = max(0, (cx - bgOuter).toInt())
        val maxBgX = min(w - 1, (cx + bgOuter).toInt())
        val minBgY = max(0, (cy - bgOuter).toInt())
        val maxBgY = min(h - 1, (cy + bgOuter).toInt())

        val bgSamples = ArrayList<Int>(128)
        var sy = minBgY
        while (sy <= maxBgY) {
            val dy = sy - cy
            val dySq = dy * dy
            var sx = minBgX
            while (sx <= maxBgX) {
                val dx = sx - cx
                val dSq = dx * dx + dySq
                if (dSq in bgInnerSq..bgOuterSq) {
                    bgSamples.add(gray[sy * w + sx])
                }
                sx += 2
            }
            sy += 2
        }

        val localPaperLuma = if (bgSamples.isNotEmpty()) {
            bgSamples.sort()
            bgSamples[(bgSamples.size * 0.82f).toInt().coerceIn(0, bgSamples.lastIndex)].toFloat()
        } else {
            235f
        }.coerceAtLeast(85f)

        // Sampling cakram interior bulatan (0.68R steril dari garis tepi cetak, optimal untuk arsiran pensil)
        val innerR = (radiusPx * 0.68f).coerceAtLeast(3f)
        val innerRSq = innerR * innerR
        val minX = max(0, (cx - innerR).toInt())
        val maxX = min(w - 1, (cx + innerR).toInt())
        val minY = max(0, (cy - innerR).toInt())
        val maxY = min(h - 1, (cy + innerR).toInt())

        val innerLumas = ArrayList<Int>(256)
        var pencilPixels = 0
        var darknessSum = 0f
        // Cutoff ramah pensil 2B/HB (menangkap grafit abu-abu & kilap lampu, namun menempatkan bekas hapus 12-17% di zona Meragukan)
        val pencilCutoff = localPaperLuma - max(24f, localPaperLuma * 0.175f)
        val normRange = max(55f, localPaperLuma * 0.45f)

        for (y in minY..maxY) {
            val dy = y - cy
            val dySq = dy * dy
            val rowOff = y * w
            for (x in minX..maxX) {
                val dx = x - cx
                if (dx * dx + dySq <= innerRSq) {
                    val lumaInt = gray[rowOff + x]
                    val luma = lumaInt.toFloat()
                    innerLumas.add(lumaInt)
                    if (luma < pencilCutoff) pencilPixels++
                    val darkness = ((localPaperLuma - luma) / normRange).coerceIn(0f, 1f)
                    darknessSum += darkness
                }
            }
        }

        val totalPixels = innerLumas.size
        if (totalPixels == 0) return 0f

        val meanDarkness = darknessSum / totalPixels
        val pencilFraction = pencilPixels.toFloat() / totalPixels

        // Hitung rata-rata kegelapan 60% piksel tergelap di interior (sangat efektif untuk arsiran pensil bergaris)
        innerLumas.sort()
        val coreCount = (totalPixels * 0.60f).toInt().coerceIn(1, totalPixels)
        var coreDarkSum = 0f
        for (i in 0 until coreCount) {
            coreDarkSum += ((localPaperLuma - innerLumas[i].toFloat()) / normRange).coerceIn(0f, 1f)
        }
        val coreDarkness = coreDarkSum / coreCount

        return (0.40f * meanDarkness + 0.35f * pencilFraction + 0.25f * coreDarkness).coerceIn(0f, 1f)
    }
}
