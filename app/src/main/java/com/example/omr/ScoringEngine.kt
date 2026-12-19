package com.example.omr

import kotlin.math.roundToInt

data class ScoreSummary(
    val correctCount: Int,
    val wrongCount: Int,
    val emptyCount: Int,
    val doubleCount: Int,
    val doubtfulCount: Int,
    val score: Double,
    val passed: Boolean,
    val evaluatedQuestions: List<QuestionDetection>
)

data class ItemAnalysisEntry(
    val questionNumber: Int,
    val answerKey: String,
    val totalStudents: Int,
    val correctCount: Int,
    val wrongCount: Int,
    val emptyCount: Int,
    val doubleCount: Int,
    val doubtfulCount: Int,
    val difficultyIndex: Double, // P = Benar / Total (0..1)
    val difficultyCategory: String, // Mudah / Sedang / Sukar
    val discriminationIndex: Double, // D = P_atas - P_bawah (-1..1)
    val discriminationCategory: String, // Baik Sekali / Baik / Cukup / Revisi
    val optionDistribution: Map<String, Int>
)

data class ExamStatistics(
    val totalParticipants: Int,
    val averageScore: Double,
    val highestScore: Double,
    val lowestScore: Double,
    val passedCount: Int,
    val failedCount: Int,
    val passRatePercent: Double,
    val scoreBuckets: List<Pair<String, Int>> // Histogram: 0-40, 41-60, 61-75, 76-85, 86-100
)

/**
 * Mesin penilaian dan analisis butir soal Maleo Scan.
 * Mendukung rumus standar (Jumlah Benar / Jumlah Soal) * 100 maupun bobot per soal,
 * batas ketuntasan (KKM), serta koreksi ulang otomatis saat kunci jawaban berubah.
 */
object ScoringEngine {

    fun gradeDetections(
        detections: List<QuestionDetection>,
        answerKeys: Map<Int, String>,
        questionWeights: Map<Int, Double>,
        totalQuestions: Int, // Jumlah Soal Aktif (bukan kapasitas LJK)
        kkm: Double
    ): ScoreSummary {
        var correct = 0
        var wrong = 0
        var empty = 0
        var doubleMark = 0
        var doubtful = 0

        var earnedWeight = 0.0
        var totalWeight = 0.0

        val activeCount = totalQuestions.coerceAtLeast(0)
        val activeWeights = (1..activeCount).associateWith { q ->
            (questionWeights[q] ?: 1.0).coerceAtLeast(0.0)
        }
        val hasCustomWeights = activeWeights.values.any { it != 1.0 && it > 0.0 }

        // Hanya nomor soal aktif 1..activeCount yang dinilai; nomor di atasnya diabaikan sepenuhnya
        val activeDetections = detections
            .filter { it.questionNumber in 1..activeCount }
            .sortedBy { it.questionNumber }

        val evaluated = activeDetections.map { det ->
            val key = answerKeys[det.questionNumber]
            val weight = activeWeights[det.questionNumber] ?: 1.0

            val newStatus = if (det.isManualOverride) {
                when {
                    det.detectedOption.isNullOrBlank() -> BubbleStatus.KOSONG
                    key.isNullOrBlank() -> BubbleStatus.TERBACA
                    det.detectedOption.equals(key, ignoreCase = true) -> BubbleStatus.BENAR
                    else -> BubbleStatus.SALAH
                }
            } else {
                BubbleClassifier.evaluateAgainstKey(det.status, det.detectedOption, key)
            }

            when (newStatus) {
                BubbleStatus.BENAR -> {
                    correct++
                    earnedWeight += weight
                }
                BubbleStatus.SALAH -> wrong++
                BubbleStatus.KOSONG -> empty++
                BubbleStatus.GANDA -> doubleMark++
                BubbleStatus.MERAGUKAN -> doubtful++
                BubbleStatus.TERBACA -> Unit
            }
            det.copy(status = newStatus)
        }

        totalWeight = activeWeights.values.sum()

        val score = when {
            activeCount <= 0 -> 0.0
            hasCustomWeights && totalWeight > 0.0 -> (earnedWeight / totalWeight) * 100.0
            else -> (correct.toDouble() / activeCount.toDouble()) * 100.0
        }.let { (it * 100.0).roundToInt() / 100.0 }

        return ScoreSummary(
            correctCount = correct,
            wrongCount = wrong,
            emptyCount = empty,
            doubleCount = doubleMark,
            doubtfulCount = doubtful,
            score = score,
            passed = score >= kkm,
            evaluatedQuestions = evaluated
        )
    }

    fun computeExamStatistics(scores: List<Double>, kkm: Double): ExamStatistics {
        if (scores.isEmpty()) {
            return ExamStatistics(
                totalParticipants = 0,
                averageScore = 0.0,
                highestScore = 0.0,
                lowestScore = 0.0,
                passedCount = 0,
                failedCount = 0,
                passRatePercent = 0.0,
                scoreBuckets = listOf("0-40" to 0, "41-60" to 0, "61-75" to 0, "76-85" to 0, "86-100" to 0)
            )
        }
        val passed = scores.count { it >= kkm }
        val failed = scores.size - passed
        val buckets = listOf(
            "0-40" to scores.count { it <= 40.0 },
            "41-60" to scores.count { it > 40.0 && it <= 60.0 },
            "61-75" to scores.count { it > 60.0 && it <= 75.0 },
            "76-85" to scores.count { it > 75.0 && it <= 85.0 },
            "86-100" to scores.count { it > 85.0 }
        )
        return ExamStatistics(
            totalParticipants = scores.size,
            averageScore = ((scores.average()) * 100.0).roundToInt() / 100.0,
            highestScore = scores.max(),
            lowestScore = scores.min(),
            passedCount = passed,
            failedCount = failed,
            passRatePercent = ((passed.toDouble() / scores.size) * 10000.0).roundToInt() / 100.0,
            scoreBuckets = buckets
        )
    }

    /**
     * Menghitung analisis butir soal (tingkat kesukaran, daya pembeda 27% atas-bawah, dan distribusi pilihan).
     */
    fun computeItemAnalysis(
        totalQuestions: Int,
        optionLabels: List<String>,
        answerKeys: Map<Int, String>,
        studentResults: List<Pair<Double, List<QuestionDetection>>>
    ): List<ItemAnalysisEntry> {
        val n = studentResults.size
        val sortedByScore = studentResults.sortedByDescending { it.first }
        val groupSize = maxOf(1, (n * 0.27).roundToInt()).coerceAtMost(n / 2)
        val upperGroup = if (n >= 2) sortedByScore.take(groupSize) else emptyList()
        val lowerGroup = if (n >= 2) sortedByScore.takeLast(groupSize) else emptyList()

        return (1..totalQuestions).map { qNum ->
            val key = answerKeys[qNum].orEmpty()
            var correct = 0
            var wrong = 0
            var empty = 0
            var doubleMark = 0
            var doubtful = 0
            val dist = optionLabels.associateWith { 0 }.toMutableMap()

            for ((_, dets) in studentResults) {
                val det = dets.firstOrNull { it.questionNumber == qNum }
                when (det?.status) {
                    BubbleStatus.BENAR -> correct++
                    BubbleStatus.SALAH -> wrong++
                    BubbleStatus.KOSONG, null -> empty++
                    BubbleStatus.GANDA -> doubleMark++
                    BubbleStatus.MERAGUKAN -> doubtful++
                    BubbleStatus.TERBACA -> Unit
                }
                val opt = det?.detectedOption
                if (opt != null && dist.containsKey(opt)) {
                    dist[opt] = (dist[opt] ?: 0) + 1
                }
            }

            val p = if (n > 0) correct.toDouble() / n.toDouble() else 0.0
            val diffCat = when {
                n == 0 -> "-"
                p >= 0.70 -> "Mudah"
                p >= 0.30 -> "Sedang"
                else -> "Sukar"
            }

            val dIndex = if (upperGroup.isNotEmpty() && lowerGroup.isNotEmpty()) {
                val upperCorrect = upperGroup.count { (_, dets) ->
                    dets.firstOrNull { it.questionNumber == qNum }?.status == BubbleStatus.BENAR
                }.toDouble() / upperGroup.size
                val lowerCorrect = lowerGroup.count { (_, dets) ->
                    dets.firstOrNull { it.questionNumber == qNum }?.status == BubbleStatus.BENAR
                }.toDouble() / lowerGroup.size
                upperCorrect - lowerCorrect
            } else {
                0.0
            }

            val discCat = when {
                n < 4 -> "Data Minim"
                dIndex >= 0.40 -> "Sangat Baik"
                dIndex >= 0.30 -> "Baik"
                dIndex >= 0.20 -> "Cukup"
                else -> "Perlu Revisi"
            }

            ItemAnalysisEntry(
                questionNumber = qNum,
                answerKey = key,
                totalStudents = n,
                correctCount = correct,
                wrongCount = wrong,
                emptyCount = empty,
                doubleCount = doubleMark,
                doubtfulCount = doubtful,
                difficultyIndex = (p * 100.0).roundToInt() / 100.0,
                difficultyCategory = diffCat,
                discriminationIndex = (dIndex * 100.0).roundToInt() / 100.0,
                discriminationCategory = discCat,
                optionDistribution = dist
            )
        }
    }
}
