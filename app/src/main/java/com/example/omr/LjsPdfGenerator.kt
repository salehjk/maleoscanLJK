package com.example.omr

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.OutputStream

/**
 * Generator Lembar Jawaban Scan (LJS) A4 siap cetak dalam format PDF vektor dan Bitmap pratinjau.
 * Mengacu pada tata letak PDF LJS standar pengguna dan memakai TemplateCoordinateSpec
 * yang 100% identik dengan mesin OMR.
 */
object LjsPdfGenerator {

    data class SheetHeaderInfo(
        val title: String = "LEMBAR JAWABAN SCAN (LJS)",
        val subtitle: String = "UJIAN SEKOLAH — MALEO SCAN",
        val schoolName: String = "",
        val footerSubject: String = ""
    )

    fun generatePdf(
        spec: TemplateCoordinateSpec,
        header: SheetHeaderInfo,
        outputStream: OutputStream
    ) {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(
            spec.pageWidthPt.toInt(),
            spec.pageHeightPt.toInt(),
            1
        ).create()
        val page = document.startPage(pageInfo)
        drawSheetOnCanvas(
            canvas = page.canvas,
            spec = spec,
            header = header,
            scale = 1f,
            filledAnswers = emptyMap()
        )
        document.finishPage(page)
        document.writeTo(outputStream)
        document.close()
    }

    /**
     * Merender lembar LJS ke Bitmap beresolusi tinggi (untuk pratinjau UI dan pengujian akurasi OMR nyata).
     * @param filledAnswers Peta nomor soal -> daftar indeks opsi (0=A..4=E) yang dihitamkan (opsional).
     * @param faintQuestions Peta nomor soal -> indeks opsi yang diarsir tipis (untuk pengujian zona meragukan).
     */
    fun renderSheetBitmap(
        spec: TemplateCoordinateSpec,
        header: SheetHeaderInfo = SheetHeaderInfo(),
        widthPx: Int = 1190,
        filledAnswers: Map<Int, List<Int>> = emptyMap(),
        faintAnswers: Map<Int, Int> = emptyMap()
    ): Bitmap {
        val scale = widthPx / spec.pageWidthPt
        val heightPx = (spec.pageHeightPt * scale).toInt()
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawSheetOnCanvas(
            canvas = canvas,
            spec = spec,
            header = header,
            scale = scale,
            filledAnswers = filledAnswers,
            faintAnswers = faintAnswers
        )
        return bitmap
    }

    fun drawSheetOnCanvas(
        canvas: Canvas,
        spec: TemplateCoordinateSpec,
        header: SheetHeaderInfo,
        scale: Float,
        filledAnswers: Map<Int, List<Int>> = emptyMap(),
        faintAnswers: Map<Int, Int> = emptyMap()
    ) {
        canvas.save()
        canvas.scale(scale, scale)
        canvas.drawColor(Color.WHITE)

        val blackFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.FILL
        }
        val blackStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 1.15f
        }
        val thinStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 0.85f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 18.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val smallTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(60, 40, 80)
            textSize = 7.4f
            typeface = Typeface.MONOSPACE
        }

        val cx = spec.pageWidthPt / 2f

        // 1. Header Judul (sesuai acuan PDF pengguna)
        canvas.drawText(header.title, cx, 56f, titlePaint)
        canvas.drawText(header.subtitle, cx, 78f, subtitlePaint)

        val schoolLabel = if (header.schoolName.isNotBlank()) {
            "SEKOLAH : ${header.schoolName}"
        } else {
            "SEKOLAH : _____________________________________"
        }
        canvas.drawText(schoolLabel, spec.fidLeftPt + 42f, 114f, labelPaint)

        // 2. Empat kotak fiducial sudut (kunci deteksi OpenCV & koreksi perspektif)
        val halfFid = spec.fidSquareSizePt / 2f
        val corners = listOf(
            spec.fidLeftPt to spec.fidTopPt,
            spec.fidRightPt to spec.fidTopPt,
            spec.fidRightPt to spec.fidBottomPt,
            spec.fidLeftPt to spec.fidBottomPt
        )
        for ((fx, fy) in corners) {
            canvas.drawRect(fx - halfFid, fy - halfFid, fx + halfFid, fy + halfFid, blackFill)
        }

        // Penanda tengah sisi kiri dan kanan (seperti PDF acuan)
        if (spec.hasMiddleSideMarkers) {
            val midY = spec.fidTopPt + spec.fidHeightPt * 0.50f
            val midHalf = halfFid * 0.85f
            canvas.drawRect(
                spec.fidLeftPt - midHalf, midY - midHalf,
                spec.fidLeftPt + midHalf, midY + midHalf,
                blackFill
            )
            canvas.drawRect(
                spec.fidRightPt - midHalf, midY - midHalf,
                spec.fidRightPt + midHalf, midY + midHalf,
                blackFill
            )
        }

        // 3. Petunjuk di margin kiri (di luar bingkai fiducial)
        if (spec.fidLeftPt >= 90f) {
            val tipX = 22f
            var tipY = 268f
            val tipLines = listOf(
                "PETUNJUK",
                "Hitamkan Jawaban",
                "Yang Benar",
                "",
                "Gunakan Pensil",
                "atau",
                "Pulpen warna",
                "hitam",
                "",
                "Hitamkan dalam",
                "Lingkaran"
            )
            for (line in tipLines) {
                if (line.isNotEmpty()) {
                    canvas.drawText(line, tipX, tipY, smallTextPaint)
                }
                tipY += 10.2f
            }
        }

        // Helper konversi koordinat ternormalisasi (u, v) -> koordinat poin halaman A4
        fun toX(u: Float): Float = spec.fidLeftPt + u * spec.fidWidthPt
        fun toY(v: Float): Float = spec.fidTopPt + v * spec.fidHeightPt

        // 4. Kotak Identitas (Nama, Kelas, Hari, Tgl)
        val idRect = RectF(
            toX(spec.identityRect.left),
            toY(spec.identityRect.top),
            toX(spec.identityRect.right),
            toY(spec.identityRect.bottom)
        )
        val boxBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
        }
        val grayFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(220, 224, 232)
            style = Paint.Style.FILL
        }
        val idTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        val midYId = (idRect.top + idRect.bottom) / 2f
        val leftLabelW = 42f
        val rightSplitX = idRect.left + idRect.width() * 0.62f
        val midSplitX = idRect.left + idRect.width() * 0.46f

        canvas.drawRoundRect(idRect, 12f, 12f, boxBorder)
        canvas.drawLine(idRect.left, midYId, idRect.right, midYId, blackStroke)
        canvas.drawLine(idRect.left + leftLabelW, idRect.top, idRect.left + leftLabelW, idRect.bottom, blackStroke)
        canvas.drawLine(rightSplitX, idRect.top, rightSplitX, midYId, blackStroke)
        canvas.drawLine(rightSplitX + 34f, idRect.top, rightSplitX + 34f, midYId, blackStroke)
        canvas.drawLine(midSplitX, midYId, midSplitX, idRect.bottom, blackStroke)
        canvas.drawLine(midSplitX + 32f, midYId, midSplitX + 32f, idRect.bottom, blackStroke)

        // Shading label cells
        canvas.drawRect(idRect.left + 8f, idRect.top + 1.5f, idRect.left + leftLabelW - 1f, midYId - 1f, grayFill)
        canvas.drawRect(idRect.left + 8f, midYId + 1f, idRect.left + leftLabelW - 1f, idRect.bottom - 1.5f, grayFill)
        canvas.drawRect(rightSplitX + 1f, idRect.top + 1.5f, rightSplitX + 33f, midYId - 1f, grayFill)
        canvas.drawRect(midSplitX + 1f, midYId + 1f, midSplitX + 31f, idRect.bottom - 1.5f, grayFill)

        canvas.drawText("Nama", idRect.left + 10f, idRect.top + (midYId - idRect.top) * 0.65f, idTextPaint)
        canvas.drawText("Kelas", idRect.left + 10f, midYId + (idRect.bottom - midYId) * 0.65f, idTextPaint)
        canvas.drawText("Hari", rightSplitX + 6f, idRect.top + (midYId - idRect.top) * 0.65f, idTextPaint)
        canvas.drawText("Tgl", midSplitX + 7f, midYId + (idRect.bottom - midYId) * 0.65f, idTextPaint)

        // 5. QR Code pengenal template otomatis
        val qrSizePx = 220
        val qrBitmap = QrCodeHelper.generateQrBitmap(spec.qrPayload(), qrSizePx)
        val qrDrawRect = RectF(
            toX(spec.qrRect.left),
            toY(spec.qrRect.top),
            toX(spec.qrRect.right),
            toY(spec.qrRect.bottom)
        )
        // Pertahankan rasio 1:1 di dalam qrDrawRect
        val qrSide = minOf(qrDrawRect.width(), qrDrawRect.height())
        val qrSquare = RectF(
            qrDrawRect.centerX() - qrSide / 2f,
            qrDrawRect.centerY() - qrSide / 2f,
            qrDrawRect.centerX() + qrSide / 2f,
            qrDrawRect.centerY() + qrSide / 2f
        )
        canvas.drawBitmap(qrBitmap, null, qrSquare, null)
        qrBitmap.recycle()

        // 6. Gambar Header A B C D (E) + Nomor Soal + Bulatan Jawaban sesuai koordinat persis TemplateCoordinateSpec
        val bubbleRadiusPt = spec.bubbleRadiusU * spec.fidWidthPt
        val optHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = (bubbleRadiusPt * 1.9f).coerceIn(8.5f, 12.5f)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = (bubbleRadiusPt * 1.75f).coerceIn(7.8f, 11.5f)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val labels = spec.optionLabels

        for (block in spec.blocks) {
            val headerY = toY(block.firstBubbleV) - bubbleRadiusPt * 2.15f
            if (block.showTopMarker) {
                val mSize = bubbleRadiusPt * 1.25f
                val mx = toX(block.firstBubbleU) - bubbleRadiusPt * 2.9f
                canvas.drawRect(mx, headerY - mSize, mx + mSize, headerY, blackFill)
            }
            for (opt in labels.indices) {
                val ox = toX(block.firstBubbleU + opt * block.optionStepU)
                canvas.drawText(labels[opt], ox, headerY, optHeaderPaint)
            }

            for (row in 0 until block.count) {
                val qNum = block.startQuestion + row
                if (qNum > spec.questionCount) break
                val cy = toY(block.firstBubbleV + row * block.rowStepV)
                val numX = toX(block.firstBubbleU) - bubbleRadiusPt * 1.65f
                canvas.drawText(qNum.toString(), numX, cy + numPaint.textSize * 0.35f, numPaint)

                val filledOpts = filledAnswers[qNum].orEmpty()
                val faintOpt = faintAnswers[qNum]

                for (opt in labels.indices) {
                    val bx = toX(block.firstBubbleU + opt * block.optionStepU)
                    // Jika ada jawaban terisi (untuk simulasi pengujian nyata)
                    if (opt in filledOpts) {
                        canvas.drawCircle(bx, cy, bubbleRadiusPt * 0.88f, blackFill)
                    } else if (faintOpt == opt) {
                        val faintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.rgb(142, 142, 142)
                            style = Paint.Style.FILL
                        }
                        canvas.drawCircle(bx, cy, bubbleRadiusPt * 0.72f, faintPaint)
                    }
                    canvas.drawCircle(bx, cy, bubbleRadiusPt, thinStroke)
                }
            }
        }

        // 7. Footer bawah (kode template & mata pelajaran)
        val footerText = if (header.footerSubject.isNotBlank()) {
            "${header.footerSubject.uppercase()}  •  ${spec.code}"
        } else {
            "MALEO SCAN  •  FORMAT ${spec.code} (${spec.questionCount} SOAL)"
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(footerText, cx, spec.fidBottomPt + 58f, footerPaint)

        canvas.restore()
    }
}
