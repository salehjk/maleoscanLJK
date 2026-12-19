package com.example.omr

import android.graphics.Bitmap
import android.graphics.PointF

enum class BubbleStatus(val labelId: String) {
    BENAR("Benar"),
    SALAH("Salah"),
    KOSONG("Kosong"),
    GANDA("Ganda"),
    MERAGUKAN("Meragukan"),
    TERBACA("Terbaca") // Dipakai saat memindai lembar kunci jawaban
}

data class OmrThresholds(
    val fillThreshold: Float = 0.34f,
    val doubtfulThreshold: Float = 0.18f,
    val doubleMarkThreshold: Float = 0.28f,
    val minSeparationGap: Float = 0.11f
)

data class QuestionDetection(
    val questionNumber: Int,
    val detectedOption: String?, // null jika kosong atau ganda
    val markedOptions: List<String>,
    val fillRatios: List<Float>,
    val status: BubbleStatus,
    val confidence: Float,
    val isManualOverride: Boolean = false
)

data class OmrScanOutput(
    val warpedBitmap: Bitmap,
    val overlayBitmap: Bitmap,
    val detectedTemplateCode: String?,
    val usedSpec: TemplateCoordinateSpec,
    val fiducialsDetected: Boolean,
    val detectedCorners: List<PointF>,
    val questions: List<QuestionDetection>,
    val processingTimeMs: Long,
    val engineName: String,
    val refinedBubbles: List<BubbleCoord> = emptyList()
)

/**
 * Klasifikator bulatan bersama yang mengubah skor kegelapan tiap opsi (A..E)
 * menjadi status jawaban yang deterministik: TERBACA / KOSONG / GANDA / MERAGUKAN.
 * Mendukung arsiran pulpen maupun pensil 2B/HB (termasuk arsiran pensil ringan yang kontras jelas).
 */
object BubbleClassifier {

    fun classifyQuestion(
        questionNumber: Int,
        optionLabels: List<String>,
        fillRatios: List<Float>,
        thresholds: OmrThresholds,
        answerKey: String? = null
    ): QuestionDetection {
        if (fillRatios.isEmpty()) {
            return QuestionDetection(
                questionNumber = questionNumber,
                detectedOption = null,
                markedOptions = emptyList(),
                fillRatios = emptyList(),
                status = BubbleStatus.KOSONG,
                confidence = 1f
            )
        }

        val indexed = fillRatios.mapIndexed { idx, score -> idx to score }
            .sortedByDescending { it.second }

        val top1 = indexed[0]
        val top2 = if (indexed.size > 1) indexed[1] else (-1 to 0f)

        val strongMarks = indexed.filter { it.second >= thresholds.fillThreshold }
        val secondaryMarks = indexed.filter { it.second >= thresholds.doubleMarkThreshold }
        val gap = top1.second - top2.second

        // Deteksi pensil sangat ringan yang berdiri tunggal & kontras jelas (di atas zona bekas hapus/meragukan)
        val isClearLightPencil = top1.second >= (thresholds.fillThreshold * 0.88f).coerceAtLeast(thresholds.doubtfulThreshold + 0.10f) &&
            top2.second < 0.08f &&
            gap >= 0.22f &&
            top1.second >= top2.second * 3.0f

        val detectedOpt: String?
        val markedLabels: List<String>
        val rawStatus: BubbleStatus
        val confidence: Float

        when {
            // Kasus 1: Dua atau lebih bulatan terisi kuat -> GANDA
            strongMarks.size >= 2 || (top1.second >= thresholds.fillThreshold && top2.second >= thresholds.doubleMarkThreshold && gap < thresholds.minSeparationGap) -> {
                detectedOpt = null
                markedLabels = secondaryMarks.map { optionLabels[it.first] }
                rawStatus = BubbleStatus.GANDA
                confidence = 0.90f
            }
            // Kasus 2: Satu bulatan terisi kuat (pulpen atau pensil) dan jelas unggul dari kandidat kedua
            top1.second >= thresholds.fillThreshold || isClearLightPencil -> {
                if (gap < thresholds.minSeparationGap && top2.second >= thresholds.doubtfulThreshold) {
                    detectedOpt = optionLabels[top1.first]
                    markedLabels = listOf(optionLabels[top1.first], optionLabels[top2.first])
                    rawStatus = BubbleStatus.MERAGUKAN
                    confidence = (0.5f + gap).coerceIn(0.3f, 0.75f)
                } else {
                    detectedOpt = optionLabels[top1.first]
                    markedLabels = listOf(optionLabels[top1.first])
                    rawStatus = BubbleStatus.TERBACA
                    confidence = (0.76f + (top1.second - thresholds.doubtfulThreshold) * 0.45f).coerceIn(0.75f, 0.99f)
                }
            }
            // Kasus 3: Berada di zona abu-abu (bekas hapus / arsiran sangat tipis) -> MERAGUKAN
            top1.second >= thresholds.doubtfulThreshold -> {
                detectedOpt = optionLabels[top1.first]
                markedLabels = listOf(optionLabels[top1.first])
                rawStatus = BubbleStatus.MERAGUKAN
                confidence = ((top1.second - thresholds.doubtfulThreshold) /
                    (thresholds.fillThreshold - thresholds.doubtfulThreshold).coerceAtLeast(0.05f))
                    .coerceIn(0.25f, 0.70f)
            }
            // Kasus 4: Semua bulatan bersih -> KOSONG
            else -> {
                detectedOpt = null
                markedLabels = emptyList()
                rawStatus = BubbleStatus.KOSONG
                confidence = (1f - top1.second).coerceIn(0.75f, 0.99f)
            }
        }

        val finalStatus = evaluateAgainstKey(rawStatus, detectedOpt, answerKey)
        return QuestionDetection(
            questionNumber = questionNumber,
            detectedOption = detectedOpt,
            markedOptions = markedLabels,
            fillRatios = fillRatios,
            status = finalStatus,
            confidence = confidence
        )
    }

    fun evaluateAgainstKey(
        rawStatus: BubbleStatus,
        detectedOption: String?,
        answerKey: String?
    ): BubbleStatus {
        if (answerKey.isNullOrBlank()) return rawStatus
        return when (rawStatus) {
            BubbleStatus.KOSONG, BubbleStatus.GANDA, BubbleStatus.MERAGUKAN -> rawStatus
            BubbleStatus.TERBACA, BubbleStatus.BENAR, BubbleStatus.SALAH -> {
                if (detectedOption.equals(answerKey, ignoreCase = true)) {
                    BubbleStatus.BENAR
                } else {
                    BubbleStatus.SALAH
                }
            }
        }
    }
}
