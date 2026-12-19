package com.example.omr

import org.json.JSONArray
import org.json.JSONObject

/**
 * Single Source of Truth untuk pemetaan koordinat antara Generator PDF A4 LJS
 * dan Mesin Pemindai OMR.
 *
 * Semua koordinat (u, v) berada pada sistem koordinat ternormalisasi [0.0 .. 1.0]
 * relatif terhadap persegi panjang 4 titik pusat fiducial sudut:
 *  - (0, 0) = pusat fiducial Kiri-Atas (TL)
 *  - (1, 0) = pusat fiducial Kanan-Atas (TR)
 *  - (1, 1) = pusat fiducial Kanan-Bawah (BR)
 *  - (0, 1) = pusat fiducial Kiri-Bawah (BL)
 */
data class NormalizedRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
}

data class QuestionBlockSpec(
    val startQuestion: Int,
    val count: Int,
    val firstBubbleU: Float,
    val firstBubbleV: Float,
    val optionStepU: Float,
    val rowStepV: Float,
    val showTopMarker: Boolean = true
)

data class BubbleCoord(
    val questionNumber: Int,
    val optionIndex: Int,
    val optionLabel: String,
    val u: Float,
    val v: Float,
    val radiusU: Float
)

data class TemplateCoordinateSpec(
    val code: String,
    val name: String,
    val questionCount: Int,
    val optionCount: Int,
    val isBuiltIn: Boolean = true,
    // Dimensi halaman A4 (dalam poin PostScript 72 dpi: 595 x 842)
    val pageWidthPt: Float = 595f,
    val pageHeightPt: Float = 842f,
    // Posisi pusat 4 fiducial sudut dalam poin A4
    val fidLeftPt: Float = 104f,
    val fidRightPt: Float = 491f,
    val fidTopPt: Float = 148f,
    val fidBottomPt: Float = 716f,
    val fidSquareSizePt: Float = 16f,
    // Area kotak identitas & QR code (ternormalisasi terhadap bingkai fiducial)
    val identityRect: NormalizedRect,
    val qrRect: NormalizedRect,
    val bubbleRadiusU: Float,
    val blocks: List<QuestionBlockSpec>,
    val hasMiddleSideMarkers: Boolean = true
) {
    val fidWidthPt: Float get() = fidRightPt - fidLeftPt
    val fidHeightPt: Float get() = fidBottomPt - fidTopPt
    val fidAspectRatio: Float get() = fidWidthPt / fidHeightPt

    val optionLabels: List<String>
        get() = listOf("A", "B", "C", "D", "E").take(optionCount.coerceIn(2, 5))

    fun qrPayload(): String = "MALEO:v1:$code"

    /**
     * Menghasilkan daftar lengkap koordinat bulatan untuk seluruh soal dan opsi.
     * Dipakai persis sama oleh Generator PDF maupun Mesin OMR.
     */
    fun generateBubbleCoords(): List<BubbleCoord> {
        val labels = optionLabels
        val result = ArrayList<BubbleCoord>(questionCount * optionCount)
        for (block in blocks) {
            for (row in 0 until block.count) {
                val qNum = block.startQuestion + row
                if (qNum > questionCount) break
                val v = block.firstBubbleV + row * block.rowStepV
                for (opt in 0 until optionCount) {
                    val u = block.firstBubbleU + opt * block.optionStepU
                    result.add(
                        BubbleCoord(
                            questionNumber = qNum,
                            optionIndex = opt,
                            optionLabel = labels[opt],
                            u = u,
                            v = v,
                            radiusU = bubbleRadiusU
                        )
                    )
                }
            }
        }
        return result.sortedWith(compareBy<BubbleCoord> { it.questionNumber }.thenBy { it.optionIndex })
    }

    fun toJson(): String {
        val obj = JSONObject()
        obj.put("code", code)
        obj.put("name", name)
        obj.put("questionCount", questionCount)
        obj.put("optionCount", optionCount)
        obj.put("isBuiltIn", isBuiltIn)
        obj.put("pageWidthPt", pageWidthPt.toDouble())
        obj.put("pageHeightPt", pageHeightPt.toDouble())
        obj.put("fidLeftPt", fidLeftPt.toDouble())
        obj.put("fidRightPt", fidRightPt.toDouble())
        obj.put("fidTopPt", fidTopPt.toDouble())
        obj.put("fidBottomPt", fidBottomPt.toDouble())
        obj.put("fidSquareSizePt", fidSquareSizePt.toDouble())
        obj.put("bubbleRadiusU", bubbleRadiusU.toDouble())
        obj.put("hasMiddleSideMarkers", hasMiddleSideMarkers)
        obj.put("identityRect", rectToJson(identityRect))
        obj.put("qrRect", rectToJson(qrRect))

        val blocksArr = JSONArray()
        for (b in blocks) {
            val bo = JSONObject()
            bo.put("startQuestion", b.startQuestion)
            bo.put("count", b.count)
            bo.put("firstBubbleU", b.firstBubbleU.toDouble())
            bo.put("firstBubbleV", b.firstBubbleV.toDouble())
            bo.put("optionStepU", b.optionStepU.toDouble())
            bo.put("rowStepV", b.rowStepV.toDouble())
            bo.put("showTopMarker", b.showTopMarker)
            blocksArr.put(bo)
        }
        obj.put("blocks", blocksArr)
        return obj.toString()
    }

    private fun rectToJson(rect: NormalizedRect): JSONObject = JSONObject().apply {
        put("left", rect.left.toDouble())
        put("top", rect.top.toDouble())
        put("right", rect.right.toDouble())
        put("bottom", rect.bottom.toDouble())
    }

    companion object {
        fun fromJson(json: String): TemplateCoordinateSpec {
            val obj = JSONObject(json)
            val blocksArr = obj.getJSONArray("blocks")
            val blocks = mutableListOf<QuestionBlockSpec>()
            for (i in 0 until blocksArr.length()) {
                val bo = blocksArr.getJSONObject(i)
                blocks.add(
                    QuestionBlockSpec(
                        startQuestion = bo.getInt("startQuestion"),
                        count = bo.getInt("count"),
                        firstBubbleU = bo.getDouble("firstBubbleU").toFloat(),
                        firstBubbleV = bo.getDouble("firstBubbleV").toFloat(),
                        optionStepU = bo.getDouble("optionStepU").toFloat(),
                        rowStepV = bo.getDouble("rowStepV").toFloat(),
                        showTopMarker = bo.optBoolean("showTopMarker", true)
                    )
                )
            }
            return TemplateCoordinateSpec(
                code = obj.getString("code"),
                name = obj.getString("name"),
                questionCount = obj.getInt("questionCount"),
                optionCount = obj.getInt("optionCount"),
                isBuiltIn = obj.optBoolean("isBuiltIn", false),
                pageWidthPt = obj.optDouble("pageWidthPt", 595.0).toFloat(),
                pageHeightPt = obj.optDouble("pageHeightPt", 842.0).toFloat(),
                fidLeftPt = obj.optDouble("fidLeftPt", 104.0).toFloat(),
                fidRightPt = obj.optDouble("fidRightPt", 491.0).toFloat(),
                fidTopPt = obj.optDouble("fidTopPt", 148.0).toFloat(),
                fidBottomPt = obj.optDouble("fidBottomPt", 716.0).toFloat(),
                fidSquareSizePt = obj.optDouble("fidSquareSizePt", 16.0).toFloat(),
                identityRect = jsonToRect(obj.getJSONObject("identityRect")),
                qrRect = jsonToRect(obj.getJSONObject("qrRect")),
                bubbleRadiusU = obj.getDouble("bubbleRadiusU").toFloat(),
                blocks = blocks,
                hasMiddleSideMarkers = obj.optBoolean("hasMiddleSideMarkers", true)
            )
        }

        private fun jsonToRect(obj: JSONObject): NormalizedRect = NormalizedRect(
            left = obj.getDouble("left").toFloat(),
            top = obj.getDouble("top").toFloat(),
            right = obj.getDouble("right").toFloat(),
            bottom = obj.getDouble("bottom").toFloat()
        )

        /**
         * Template 50 soal terkalibrasi persis mengikuti lembar LJS cetak acuan pengguna:
         * - Rasio bingkai 4 fiducial sudut = 419 / 546 (0.7674)
         * - Kotak identitas (Nama, Kelas, Hari, Tgl) di bagian atas
         * - QR Code di sisi kiri atas (sebelah blok 11-20)
         * - Blok atas: 11-20 (tengah), 31-40 (kanan)
         * - Blok bawah: 1-10 (kiri), 21-30 (tengah), 41-50 (kanan)
         */
        fun standard50(optionCount: Int = 5): TemplateCoordinateSpec {
            val optChar = if (optionCount == 4) "D" else "E"
            val stepU = if (optionCount == 4) 0.0525f else 0.0439f
            return TemplateCoordinateSpec(
                code = "LJS50$optChar",
                name = "LJS Standar 50 Soal (A-$optChar)",
                questionCount = 50,
                optionCount = optionCount,
                isBuiltIn = true,
                fidLeftPt = 88f,
                fidRightPt = 507f,
                fidTopPt = 175f,
                fidBottomPt = 721f,
                fidSquareSizePt = 16f,
                identityRect = NormalizedRect(0.145f, 0.005f, 0.905f, 0.112f),
                qrRect = NormalizedRect(0.115f, 0.215f, 0.365f, 0.455f),
                bubbleRadiusU = 0.0182f,
                blocks = listOf(
                    QuestionBlockSpec(1, 10, firstBubbleU = 0.1614f, firstBubbleV = 0.6110f, optionStepU = stepU, rowStepV = 0.0396f, showTopMarker = false),
                    QuestionBlockSpec(11, 10, firstBubbleU = 0.4419f, firstBubbleV = 0.1782f, optionStepU = stepU, rowStepV = 0.0392f, showTopMarker = true),
                    QuestionBlockSpec(21, 10, firstBubbleU = 0.4421f, firstBubbleV = 0.6105f, optionStepU = stepU, rowStepV = 0.0397f, showTopMarker = true),
                    QuestionBlockSpec(31, 10, firstBubbleU = 0.7198f, firstBubbleV = 0.1785f, optionStepU = stepU, rowStepV = 0.0392f, showTopMarker = true),
                    QuestionBlockSpec(41, 10, firstBubbleU = 0.7202f, firstBubbleV = 0.6110f, optionStepU = stepU, rowStepV = 0.0397f, showTopMarker = true)
                ),
                hasMiddleSideMarkers = true
            )
        }

        /**
         * Template 20 soal: QR Code kiri atas, blok 1-10 (tengah) & 11-20 (kanan) dengan bulatan besar.
         */
        fun standard20(optionCount: Int = 5): TemplateCoordinateSpec {
            val optChar = if (optionCount == 4) "D" else "E"
            val stepU = if (optionCount == 4) 0.056f else 0.046f
            return TemplateCoordinateSpec(
                code = "LJS20$optChar",
                name = "LJS Standar 20 Soal (A-$optChar)",
                questionCount = 20,
                optionCount = optionCount,
                isBuiltIn = true,
                identityRect = NormalizedRect(0.085f, 0.015f, 0.915f, 0.145f),
                qrRect = NormalizedRect(0.085f, 0.240f, 0.325f, 0.465f),
                bubbleRadiusU = 0.0175f,
                blocks = listOf(
                    QuestionBlockSpec(1, 10, firstBubbleU = 0.420f, firstBubbleV = 0.250f, optionStepU = stepU, rowStepV = 0.064f, showTopMarker = true),
                    QuestionBlockSpec(11, 10, firstBubbleU = 0.720f, firstBubbleV = 0.250f, optionStepU = stepU, rowStepV = 0.064f, showTopMarker = true)
                ),
                hasMiddleSideMarkers = true
            )
        }

        /**
         * Template 100 soal: Kotak identitas + QR Code kanan atas, 4 kolom x 25 baris (1-25, 26-50, 51-75, 76-100).
         */
        fun standard100(optionCount: Int = 5): TemplateCoordinateSpec {
            val optChar = if (optionCount == 4) "D" else "E"
            val stepU = if (optionCount == 4) 0.042f else 0.0355f
            return TemplateCoordinateSpec(
                code = "LJS100$optChar",
                name = "LJS Standar 100 Soal (A-$optChar)",
                questionCount = 100,
                optionCount = optionCount,
                isBuiltIn = true,
                identityRect = NormalizedRect(0.060f, 0.012f, 0.725f, 0.132f),
                qrRect = NormalizedRect(0.765f, 0.010f, 0.940f, 0.135f),
                bubbleRadiusU = 0.0124f,
                blocks = listOf(
                    QuestionBlockSpec(1, 25, firstBubbleU = 0.088f, firstBubbleV = 0.195f, optionStepU = stepU, rowStepV = 0.0312f, showTopMarker = true),
                    QuestionBlockSpec(26, 25, firstBubbleU = 0.318f, firstBubbleV = 0.195f, optionStepU = stepU, rowStepV = 0.0312f, showTopMarker = true),
                    QuestionBlockSpec(51, 25, firstBubbleU = 0.548f, firstBubbleV = 0.195f, optionStepU = stepU, rowStepV = 0.0312f, showTopMarker = true),
                    QuestionBlockSpec(76, 25, firstBubbleU = 0.778f, firstBubbleV = 0.195f, optionStepU = stepU, rowStepV = 0.0312f, showTopMarker = true)
                ),
                hasMiddleSideMarkers = true
            )
        }

        fun allBuiltInTemplates(): List<TemplateCoordinateSpec> = listOf(
            standard50(5),
            standard50(4),
            standard20(5),
            standard20(4),
            standard100(5),
            standard100(4)
        )

        /**
         * Membangun spesifikasi koordinat untuk template kustom hasil kalibrasi guru.
         */
        fun buildCustomGrid(
            code: String,
            name: String,
            questionCount: Int,
            optionCount: Int,
            columns: Int,
            gridLeftU: Float,
            gridTopU: Float,
            gridRightU: Float,
            gridBottomU: Float,
            bubbleRadiusU: Float
        ): TemplateCoordinateSpec {
            val safeCols = columns.coerceIn(1, 5)
            val rowsPerCol = (questionCount + safeCols - 1) / safeCols
            val colWidth = (gridRightU - gridLeftU) / safeCols
            val optionAreaWidth = colWidth * 0.72f
            val optStep = if (optionCount > 1) optionAreaWidth / (optionCount - 1) else 0.04f
            val rowStep = if (rowsPerCol > 1) (gridBottomU - gridTopU) / (rowsPerCol - 1) else 0.05f

            val blocks = mutableListOf<QuestionBlockSpec>()
            var qStart = 1
            for (c in 0 until safeCols) {
                val remaining = questionCount - qStart + 1
                if (remaining <= 0) break
                val count = minOf(rowsPerCol, remaining)
                val firstU = gridLeftU + c * colWidth + colWidth * 0.14f
                blocks.add(
                    QuestionBlockSpec(
                        startQuestion = qStart,
                        count = count,
                        firstBubbleU = firstU,
                        firstBubbleV = gridTopU,
                        optionStepU = optStep,
                        rowStepV = rowStep,
                        showTopMarker = true
                    )
                )
                qStart += count
            }
            return TemplateCoordinateSpec(
                code = code,
                name = name,
                questionCount = questionCount,
                optionCount = optionCount,
                isBuiltIn = false,
                identityRect = NormalizedRect(0.08f, 0.02f, 0.72f, 0.13f),
                qrRect = NormalizedRect(0.76f, 0.02f, 0.94f, 0.14f),
                bubbleRadiusU = bubbleRadiusU.coerceIn(0.008f, 0.025f),
                blocks = blocks,
                hasMiddleSideMarkers = true
            )
        }
    }
}
