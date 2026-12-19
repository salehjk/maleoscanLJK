package com.example.omr

import android.graphics.Bitmap
import android.graphics.PointF

/**
 * Mesin OMR Utama Maleo Scan (Ringan & 100% Offline, tanpa biner native besar).
 * Menjalankan seluruh pipeline deteksi presisi tinggi:
 *  1. Integral-image local adaptive thresholding + verifikasi white quiet-zone 2 lapis
 *  2. Pemilihan 4 sudut fiducial optimal berbasis konsistensi ukuran & simetri perspektif
 *  3. Transformasi homografi perspektif 8-DOF + interpolasi bilinear
 *  4. Normalisasi pencahayaan skala halaman (mempertahankan kontras pensil 2B/HB & pulpen)
 *  5. Identifikasi QR Code template otomatis & koreksi orientasi 180°
 *  6. Sub-pixel Ring-Contrast Grid Refinement per blok & per baris + kompensasi baseline baris
 */
object MaleoOmrEngine {

    fun ensureOpenCvLoaded(): Boolean = true

    fun scanSheet(
        source: Bitmap,
        defaultSpec: TemplateCoordinateSpec,
        availableTemplates: List<TemplateCoordinateSpec>,
        answerKeys: Map<Int, String> = emptyMap(),
        thresholds: OmrThresholds = OmrThresholds(),
        manualCorners: List<PointF>? = null,
        activeQuestionCount: Int? = null
    ): OmrScanOutput = PureKotlinOmrEngine.processBitmap(
        source = source,
        defaultSpec = defaultSpec,
        availableTemplates = availableTemplates,
        answerKeys = answerKeys,
        thresholds = thresholds,
        manualCorners = manualCorners,
        activeQuestionCount = activeQuestionCount
    )
}
