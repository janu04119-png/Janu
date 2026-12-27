package com.example.qr

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import com.example.data.model.BrandProfile
import com.example.data.model.QrDotStyle
import com.example.data.model.QrErrorLevel
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.ByteMatrix
import com.google.zxing.qrcode.encoder.Encoder
import java.io.File
import kotlin.math.min

object QrCodeRenderer {

    private fun toZxingLevel(level: QrErrorLevel): ErrorCorrectionLevel = when (level) {
        QrErrorLevel.L -> ErrorCorrectionLevel.L
        QrErrorLevel.M -> ErrorCorrectionLevel.M
        QrErrorLevel.Q -> ErrorCorrectionLevel.Q
        QrErrorLevel.H -> ErrorCorrectionLevel.H
    }

    fun generateQrBitmap(
        content: String,
        sizePx: Int = 720,
        foregroundColor: Int = 0xFF0F172A.toInt(),
        backgroundColor: Int = 0xFFFFFFFF.toInt(),
        dotStyle: QrDotStyle = QrDotStyle.ROUNDED,
        errorLevel: QrErrorLevel = QrErrorLevel.M,
        logoPath: String? = null,
        quietZoneModules: Int = 3,
    ): Bitmap? {
        if (content.isBlank()) return null

        val effectiveLevel = if (!logoPath.isNullOrBlank() && File(logoPath).exists()) {
            ErrorCorrectionLevel.H
        } else {
            toZxingLevel(errorLevel)
        }

        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
        )
        val matrix: ByteMatrix = runCatching {
            Encoder.encode(content, effectiveLevel, hints).matrix
        }.getOrNull() ?: return null

        val matrixW = matrix.width
        val matrixH = matrix.height
        val totalModules = matrixW + quietZoneModules * 2
        val moduleSize = sizePx.toFloat() / totalModules.toFloat()
        val offset = quietZoneModules * moduleSize

        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(backgroundColor)

        val fgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = foregroundColor
            style = Paint.Style.FILL
        }
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = backgroundColor
            style = Paint.Style.FILL
        }

        // Draw crisp finder patterns separately for optimal scan reliability
        drawFinderPattern(canvas, offset, offset, moduleSize, dotStyle, fgPaint, bgPaint)
        drawFinderPattern(
            canvas,
            offset + (matrixW - 7) * moduleSize,
            offset,
            moduleSize,
            dotStyle,
            fgPaint,
            bgPaint,
        )
        drawFinderPattern(
            canvas,
            offset,
            offset + (matrixH - 7) * moduleSize,
            moduleSize,
            dotStyle,
            fgPaint,
            bgPaint,
        )

        val rect = RectF()
        for (y in 0 until matrixH) {
            for (x in 0 until matrixW) {
                if (isInFinderPattern(x, y, matrixW, matrixH)) continue
                if (matrix.get(x, y).toInt() != 1) continue

                val left = offset + x * moduleSize
                val top = offset + y * moduleSize
                when (dotStyle) {
                    QrDotStyle.SQUARE -> {
                        // Slight overlap eliminates sub-pixel hairline gaps
                        canvas.drawRect(left - 0.3f, top - 0.3f, left + moduleSize + 0.3f, top + moduleSize + 0.3f, fgPaint)
                    }

                    QrDotStyle.ROUNDED -> {
                        val inset = moduleSize * 0.06f
                        rect.set(left + inset, top + inset, left + moduleSize - inset, top + moduleSize - inset)
                        val r = moduleSize * 0.34f
                        canvas.drawRoundRect(rect, r, r, fgPaint)
                    }

                    QrDotStyle.DOTS -> {
                        val cx = left + moduleSize / 2f
                        val cy = top + moduleSize / 2f
                        canvas.drawCircle(cx, cy, moduleSize * 0.43f, fgPaint)
                    }
                }
            }
        }

        // Optional centered brand logo inside protective quiet plate
        if (!logoPath.isNullOrBlank()) {
            val logoFile = File(logoPath)
            if (logoFile.exists()) {
                val logoBitmap = decodeScaledBitmap(logoFile, (sizePx * 0.24f).toInt().coerceAtLeast(32))
                if (logoBitmap != null) {
                    val badgeSize = sizePx * 0.21f
                    val platePad = sizePx * 0.022f
                    val plateSize = badgeSize + platePad * 2f
                    val cx = sizePx / 2f
                    val cy = sizePx / 2f

                    val plateRect = RectF(
                        cx - plateSize / 2f,
                        cy - plateSize / 2f,
                        cx + plateSize / 2f,
                        cy + plateSize / 2f,
                    )
                    val plateRadius = plateSize * 0.22f
                    canvas.drawRoundRect(plateRect, plateRadius, plateRadius, bgPaint)

                    val logoRect = RectF(
                        cx - badgeSize / 2f,
                        cy - badgeSize / 2f,
                        cx + badgeSize / 2f,
                        cy + badgeSize / 2f,
                    )
                    val clipPath = Path().apply {
                        addRoundRect(logoRect, badgeSize * 0.18f, badgeSize * 0.18f, Path.Direction.CW)
                    }
                    canvas.save()
                    canvas.clipPath(clipPath)
                    canvas.drawBitmap(
                        logoBitmap,
                        null,
                        centerCropRect(logoBitmap.width, logoBitmap.height, logoRect),
                        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
                    )
                    canvas.restore()
                    logoBitmap.recycle()
                }
            }
        }

        return bitmap
    }

    /**
     * Renders a crisp, print-ready branded QR credential pass PNG for saving or sharing.
     */
    fun generateExportCardBitmap(
        content: String,
        title: String,
        typeLabel: String,
        foregroundColor: Int,
        backgroundColor: Int,
        dotStyle: QrDotStyle,
        errorLevel: QrErrorLevel,
        brandProfile: BrandProfile,
        stampBrand: Boolean,
        includeLogo: Boolean,
    ): Bitmap? {
        val qrLogoPath = if (includeLogo) brandProfile.logoPath else null
        val qrBitmap = generateQrBitmap(
            content = content,
            sizePx = 920,
            foregroundColor = foregroundColor,
            backgroundColor = backgroundColor,
            dotStyle = dotStyle,
            errorLevel = errorLevel,
            logoPath = qrLogoPath,
            quietZoneModules = 3,
        ) ?: return null

        if (!stampBrand && title.isBlank()) return qrBitmap

        val width = 1080
        val hasFooter = stampBrand && brandProfile.hasAnyCredential
        val footerHeight = if (hasFooter) 190 else 96
        val headerHeight = 160
        val cardPad = 60f
        val qrDisplay = 880f
        val height = (headerHeight + qrDisplay + footerHeight + 90).toInt()

        val card = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(card)
        canvas.drawColor(0xFFF1F5F9.toInt())

        val cardRect = RectF(cardPad, 44f, width - cardPad, height - 44f)
        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE2E8F0.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(cardRect, 40f, 40f, cardBgPaint)
        canvas.drawRoundRect(cardRect, 40f, 40f, borderPaint)

        // Subtle top accent bar matching QR foreground
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = foregroundColor }
        val barPath = Path().apply {
            addRoundRect(
                RectF(cardRect.left, cardRect.top, cardRect.right, cardRect.top + 18f),
                floatArrayOf(40f, 40f, 40f, 40f, 0f, 0f, 0f, 0f),
                Path.Direction.CW,
            )
        }
        canvas.drawPath(barPath, accentPaint)

        val chipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFEFF6FF.toInt() }
        val chipTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF1D4ED8.toInt()
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val chipText = typeLabel.uppercase()
        val chipW = chipTextPaint.measureText(chipText) + 44f
        val chipRect = RectF(cardRect.centerX() - chipW / 2f, 88f, cardRect.centerX() + chipW / 2f, 134f)
        canvas.drawRoundRect(chipRect, 23f, 23f, chipPaint)
        canvas.drawText(chipText, chipRect.centerX() - chipTextPaint.measureText(chipText) / 2f, chipRect.centerY() + 9f, chipTextPaint)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF0F172A.toInt()
            textSize = 44f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val ellipsizedTitle = TextUtils.ellipsize(
            title.ifBlank { typeLabel },
            titlePaint,
            cardRect.width() - 88f,
            TextUtils.TruncateAt.END,
        ).toString()
        canvas.drawText(
            ellipsizedTitle,
            cardRect.centerX() - titlePaint.measureText(ellipsizedTitle) / 2f,
            190f,
            titlePaint,
        )

        // QR Frame
        val qrLeft = (width - qrDisplay) / 2f
        val qrTop = 216f
        val qrRect = RectF(qrLeft, qrTop, qrLeft + qrDisplay, qrTop + qrDisplay)
        val qrFramePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = backgroundColor
        }
        val qrStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE2E8F0.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(qrRect, 28f, 28f, qrFramePaint)
        canvas.drawRoundRect(qrRect, 28f, 28f, qrStrokePaint)

        val innerClip = Path().apply { addRoundRect(qrRect, 28f, 28f, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(innerClip)
        canvas.drawBitmap(qrBitmap, null, qrRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        canvas.restore()
        qrBitmap.recycle()

        // Footer credentials stamp
        val footerTop = qrRect.bottom + 28f
        if (hasFooter) {
            val dividerPaint = Paint().apply {
                color = 0xFFE2E8F0.toInt()
                strokeWidth = 2f
            }
            canvas.drawLine(cardRect.left + 44f, footerTop, cardRect.right - 44f, footerTop, dividerPaint)

            val orgPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF0F172A.toInt()
                textSize = 34f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF475569.toInt()
                textSize = 25f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val orgText = TextUtils.ellipsize(
                brandProfile.displayName,
                orgPaint,
                cardRect.width() - 96f,
                TextUtils.TruncateAt.END,
            ).toString()
            canvas.drawText(orgText, cardRect.centerX() - orgPaint.measureText(orgText) / 2f, footerTop + 56f, orgPaint)

            val line1 = listOf(brandProfile.tagline, brandProfile.website)
                .filter { it.isNotBlank() }
                .joinToString("  •  ")
            if (line1.isNotBlank()) {
                val ellipsized = TextUtils.ellipsize(line1, metaPaint, cardRect.width() - 96f, TextUtils.TruncateAt.END).toString()
                canvas.drawText(ellipsized, cardRect.centerX() - metaPaint.measureText(ellipsized) / 2f, footerTop + 98f, metaPaint)
            }

            val line2 = listOf(brandProfile.email, brandProfile.phone)
                .filter { it.isNotBlank() }
                .joinToString("  •  ")
            if (line2.isNotBlank()) {
                val ellipsized = TextUtils.ellipsize(line2, metaPaint, cardRect.width() - 96f, TextUtils.TruncateAt.END).toString()
                canvas.drawText(ellipsized, cardRect.centerX() - metaPaint.measureText(ellipsized) / 2f, footerTop + 134f, metaPaint)
            }
        } else {
            val hintPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF64748B.toInt()
                textSize = 26f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val hint = "Scan with any phone camera"
            canvas.drawText(hint, cardRect.centerX() - hintPaint.measureText(hint) / 2f, footerTop + 34f, hintPaint)
        }

        return card
    }

    private fun isInFinderPattern(x: Int, y: Int, w: Int, h: Int): Boolean {
        val topLeft = x < 7 && y < 7
        val topRight = x >= w - 7 && y < 7
        val bottomLeft = x < 7 && y >= h - 7
        return topLeft || topRight || bottomLeft
    }

    private fun drawFinderPattern(
        canvas: Canvas,
        startX: Float,
        startY: Float,
        moduleSize: Float,
        style: QrDotStyle,
        fgPaint: Paint,
        bgPaint: Paint,
    ) {
        val outerSize = 7f * moduleSize
        val midSize = 5f * moduleSize
        val innerSize = 3f * moduleSize
        val outerRect = RectF(startX, startY, startX + outerSize, startY + outerSize)
        val midRect = RectF(
            startX + moduleSize,
            startY + moduleSize,
            startX + moduleSize + midSize,
            startY + moduleSize + midSize,
        )
        val innerRect = RectF(
            startX + 2f * moduleSize,
            startY + 2f * moduleSize,
            startX + 2f * moduleSize + innerSize,
            startY + 2f * moduleSize + innerSize,
        )

        val outerR = when (style) {
            QrDotStyle.SQUARE -> 0f
            QrDotStyle.ROUNDED -> moduleSize * 1.4f
            QrDotStyle.DOTS -> moduleSize * 2.1f
        }
        val midR = outerR * 0.72f
        val innerR = when (style) {
            QrDotStyle.SQUARE -> 0f
            QrDotStyle.ROUNDED -> moduleSize * 0.75f
            QrDotStyle.DOTS -> innerSize / 2f
        }

        canvas.drawRoundRect(outerRect, outerR, outerR, fgPaint)
        canvas.drawRoundRect(midRect, midR, midR, bgPaint)
        canvas.drawRoundRect(innerRect, innerR, innerR, fgPaint)
    }

    private fun decodeScaledBitmap(file: File, targetSize: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sample = 1
        while (bounds.outWidth / sample > targetSize * 2 && bounds.outHeight / sample > targetSize * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return runCatching { BitmapFactory.decodeFile(file.absolutePath, opts) }.getOrNull()
    }

    private fun centerCropRect(srcW: Int, srcH: Int, dst: RectF): RectF {
        val scale = min(dst.width() / srcW.toFloat(), dst.height() / srcH.toFloat())
        val drawW = srcW * scale
        val drawH = srcH * scale
        val extra = if (drawW < dst.width() || drawH < dst.height()) {
            val coverScale = maxOf(dst.width() / srcW.toFloat(), dst.height() / srcH.toFloat())
            val cw = srcW * coverScale
            val ch = srcH * coverScale
            return RectF(
                dst.centerX() - cw / 2f,
                dst.centerY() - ch / 2f,
                dst.centerX() + cw / 2f,
                dst.centerY() + ch / 2f,
            )
        } else {
            RectF(
                dst.centerX() - drawW / 2f,
                dst.centerY() - drawH / 2f,
                dst.centerX() + drawW / 2f,
                dst.centerY() + drawH / 2f,
            )
        }
        return extra
    }
}
