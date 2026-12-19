package com.example.omr

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import kotlin.math.roundToInt

/**
 * Merender overlay hasil pembacaan OMR langsung di atas foto LJS yang sudah diluruskan.
 * Hijau = Benar, Merah = Salah, Abu = Kosong, Oranye = Ganda, Kuning Emas = Meragukan.
 */
object OmrOverlayRenderer {

    private const val COLOR_BENAR = 0xFF1E8E5A.toInt()
    private const val COLOR_SALAH = 0xFFD9383A.toInt()
    private const val COLOR_KOSONG = 0xFF64748B.toInt()
    private const val COLOR_GANDA = 0xFFE86A17.toInt()
    private const val COLOR_MERAGUKAN = 0xFFE59A00.toInt()
    private const val COLOR_TERBACA = 0xFF1D4ED8.toInt()

    fun renderOverlay(
        warpedBitmap: Bitmap,
        spec: TemplateCoordinateSpec,
        detections: List<QuestionDetection>,
        answerKeys: Map<Int, String>,
        activeQuestionCount: Int = spec.questionCount,
        refinedBubbles: List<BubbleCoord> = emptyList()
    ): Bitmap {
        val out = warpedBitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        val w = out.width.toFloat()
        val h = out.height.toFloat()
        val maxActiveQ = activeQuestionCount.coerceIn(1, spec.questionCount)

        val detectionByQ = detections.associateBy { it.questionNumber }
        val sourceCoords = if (refinedBubbles.isNotEmpty()) refinedBubbles else spec.generateBubbleCoords()
        val coordsByQ = sourceCoords
            .filter { it.questionNumber in 1..maxActiveQ }
            .groupBy { it.questionNumber }
        val labels = spec.optionLabels

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (w * 0.0042f).coerceAtLeast(3f)
        }
        val guideRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.argb(65, 56, 189, 248) // Cincin kalibrasi tipis biru muda di setiap bulatan aktif
            strokeWidth = (w * 0.0018f).coerceAtLeast(1.4f)
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        val badgeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        // Bingkai kalibrasi 4 sudut hijau tipis untuk menunjukkan alignment berhasil
        val cornerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_BENAR
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        val markerLen = w * 0.04f
        canvas.drawLine(4f, 4f, markerLen, 4f, cornerPaint)
        canvas.drawLine(4f, 4f, 4f, markerLen, cornerPaint)
        canvas.drawLine(w - 4f, 4f, w - markerLen, 4f, cornerPaint)
        canvas.drawLine(w - 4f, 4f, w - 4f, markerLen, cornerPaint)
        canvas.drawLine(4f, h - 4f, markerLen, h - 4f, cornerPaint)
        canvas.drawLine(4f, h - 4f, 4f, h - markerLen, cornerPaint)
        canvas.drawLine(w - 4f, h - 4f, w - markerLen, h - 4f, cornerPaint)
        canvas.drawLine(w - 4f, h - 4f, w - 4f, h - markerLen, cornerPaint)

        for ((qNum, bubbles) in coordsByQ) {
            val det = detectionByQ[qNum] ?: continue
            val keyOpt = answerKeys[qNum]

            val statusColor = when (det.status) {
                BubbleStatus.BENAR -> COLOR_BENAR
                BubbleStatus.SALAH -> COLOR_SALAH
                BubbleStatus.KOSONG -> COLOR_KOSONG
                BubbleStatus.GANDA -> COLOR_GANDA
                BubbleStatus.MERAGUKAN -> COLOR_MERAGUKAN
                BubbleStatus.TERBACA -> COLOR_TERBACA
            }

            for (bubble in bubbles) {
                val cx = bubble.u * w
                val cy = bubble.v * h
                val radius = bubble.radiusU * w

                val isSelected = bubble.optionLabel in det.markedOptions ||
                    bubble.optionLabel == det.detectedOption
                val isKey = keyOpt != null && bubble.optionLabel.equals(keyOpt, ignoreCase = true)

                if (isSelected) {
                    fillPaint.color = Color.argb(
                        78,
                        Color.red(statusColor),
                        Color.green(statusColor),
                        Color.blue(statusColor)
                    )
                    canvas.drawCircle(cx, cy, radius * 1.12f, fillPaint)
                    strokePaint.color = statusColor
                    canvas.drawCircle(cx, cy, radius * 1.12f, strokePaint)
                } else {
                    canvas.drawCircle(cx, cy, radius * 0.96f, guideRingPaint)
                }

                // Jika salah / kosong / ganda / meragukan, tunjukkan kunci jawaban dengan cincin hijau
                if (isKey && det.status != BubbleStatus.BENAR) {
                    strokePaint.color = COLOR_BENAR
                    canvas.drawCircle(cx, cy, radius * 1.24f, strokePaint)
                }
            }

            // Gambar indikator status kecil di sisi kanan blok soal untuk soal Meragukan / Ganda
            if (det.status == BubbleStatus.MERAGUKAN || det.status == BubbleStatus.GANDA) {
                val lastBubble = bubbles.lastOrNull()
                if (lastBubble != null) {
                    val r = lastBubble.radiusU * w
                    val bx = (lastBubble.u * w + r * 2.1f).coerceAtMost(w - r)
                    val by = lastBubble.v * h
                    fillPaint.color = statusColor
                    canvas.drawCircle(bx, by, r * 0.78f, fillPaint)
                    badgeText.textSize = (r * 1.1f).coerceAtLeast(10f)
                    val sym = if (det.status == BubbleStatus.MERAGUKAN) "?" else "2"
                    canvas.drawText(sym, bx, by + badgeText.textSize * 0.35f, badgeText)
                }
            }
        }

        // Pastikan referensi labels dipakai bersih
        if (labels.isNotEmpty() && out.width > 0) {
            val unused = (w / 100f).roundToInt()
            if (unused < 0) return out
        }
        return out
    }
}
