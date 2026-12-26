package com.duebook.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withSave
import androidx.core.graphics.withTranslation
import com.duebook.app.R
import com.duebook.app.model.BalanceStatus
import com.duebook.app.model.EntryType
import com.duebook.app.model.Ledger
import com.duebook.app.model.LedgerEntry
import com.duebook.app.ui.theme.BrandEmerald
import com.duebook.app.ui.theme.BrandEmeraldContainer
import com.duebook.app.ui.theme.BrandEmeraldDeep
import com.duebook.app.ui.theme.BrandEmeraldLight
import com.duebook.app.ui.theme.CardWhite
import com.duebook.app.ui.theme.DueCrimson
import com.duebook.app.ui.theme.DueLightContainer
import com.duebook.app.ui.theme.GoldHighlight
import com.duebook.app.ui.theme.GoldWarm
import com.duebook.app.ui.theme.IvoryBg
import com.duebook.app.ui.theme.OnBrandEmeraldContainer
import com.duebook.app.ui.theme.OnDueLightContainer
import com.duebook.app.ui.theme.OnPaidLightContainer
import com.duebook.app.ui.theme.PaidGreen
import com.duebook.app.ui.theme.PaidLightContainer
import com.duebook.app.ui.theme.PineInk
import com.duebook.app.ui.theme.PineInkSecondary
import com.duebook.app.ui.theme.PureWhite
import com.duebook.app.ui.theme.WarmOutline
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs

/**
 * Generates a one-time, branded PNG statement card for sharing via Android's Sharesheet.
 * Files live exclusively in internal cacheDir/shared/ and are purged before each generation
 * and when expired files are cleaned up on app foreground.
 */
object ShareImageGenerator {

    private const val SHARED_DIR_NAME = "shared"
    private const val FILE_PREFIX = "duebook_statement_"
    private const val DEFAULT_MAX_AGE_MILLIS = 5 * 60_000L

    private const val IMAGE_WIDTH = 1080
    private const val OUTER_MARGIN = 52f
    private const val CARD_PADDING = 52f
    private const val CARD_RADIUS = 40f

    suspend fun generateAndGetUri(
        context: Context,
        ledger: Ledger,
        entries: List<LedgerEntry>,
        sharedByName: String = ""
    ): Result<Uri> = withContext(Dispatchers.IO) {
        try {
            val outputFile = generateStatementFile(
                context = context,
                ledger = ledger,
                entries = entries,
                sharedByName = sharedByName
            )
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outputFile
            )
            Result.success(uri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    internal fun generateStatementFile(
        context: Context,
        ledger: Ledger,
        entries: List<LedgerEntry>,
        sharedByName: String = ""
    ): File {
        val sharedDir = ensureSharedDir(context)
        // Always replace previous temp image so at most one file exists in cache.
        deleteAllInDir(sharedDir)

        val bitmap = renderStatementBitmap(
            context = context,
            ledger = ledger,
            entries = entries,
            sharedByName = sharedByName.trim(),
            generatedAtMillis = System.currentTimeMillis()
        )

        val outputFile = File(sharedDir, "$FILE_PREFIX${System.currentTimeMillis()}.png")
        try {
            FileOutputStream(outputFile).use { stream ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                    throw IllegalStateException("Could not encode statement image.")
                }
                stream.flush()
            }
        } finally {
            bitmap.recycle()
        }
        return outputFile
    }

    /**
     * Deletes any cached share PNGs older than [maxAgeMillis].
     * Called on app foreground so temporary share images never linger on disk.
     */
    fun cleanupExpired(context: Context, maxAgeMillis: Long = DEFAULT_MAX_AGE_MILLIS) {
        val dir = File(context.cacheDir, SHARED_DIR_NAME)
        if (!dir.isDirectory) return
        val cutoff = System.currentTimeMillis() - maxAgeMillis
        dir.listFiles()?.forEach { file ->
            if (file.isFile && file.name.startsWith(FILE_PREFIX) && file.lastModified() <= cutoff) {
                deleteFileQuietly(file)
            }
        }
    }

    private fun ensureSharedDir(context: Context): File {
        val dir = File(context.cacheDir, SHARED_DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    private fun deleteAllInDir(dir: File) {
        dir.listFiles()?.forEach { file ->
            if (file.isFile && file.name.startsWith(FILE_PREFIX)) {
                deleteFileQuietly(file)
            }
        }
    }

    private fun deleteFileQuietly(file: File) {
        try {
            file.delete()
        } catch (_: Exception) {
            // Best-effort cleanup of temporary cached statement images.
        }
    }

    private fun renderStatementBitmap(
        context: Context,
        ledger: Ledger,
        entries: List<LedgerEntry>,
        sharedByName: String,
        generatedAtMillis: Long
    ): Bitmap {
        val sansRegular = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_regular) ?: Typeface.SANS_SERIF
        val sansMedium = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_medium) ?: sansRegular
        val sansSemiBold = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_semibold) ?: sansMedium
        val sansBold = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_bold) ?: Typeface.DEFAULT_BOLD
        val monoBold = ResourcesCompat.getFont(context, R.font.jetbrains_mono_bold) ?: Typeface.MONOSPACE

        val cardLeft = OUTER_MARGIN
        val cardRight = IMAGE_WIDTH - OUTER_MARGIN
        val cardWidth = cardRight - cardLeft
        val contentLeft = cardLeft + CARD_PADDING
        val contentWidth = (cardWidth - CARD_PADDING * 2f).toInt()

        val lastDueEntry = entries
            .filter { it.type == EntryType.DUE }
            .maxWithOrNull(compareBy({ it.entryDateMillis }, { it.createdAtMillis }))
        val lastPaidEntry = entries
            .filter { it.type == EntryType.PAYMENT }
            .maxWithOrNull(compareBy({ it.entryDateMillis }, { it.createdAtMillis }))

        val lastDueMeta = when {
            lastDueEntry != null -> "Last due:\n${Formatters.formatDateTime(lastDueEntry.entryDateMillis.takeIf { it > 0L } ?: lastDueEntry.createdAtMillis)}"
            ledger.openingDuePaisa > 0L -> "Opening due:\n${Formatters.formatFullDate(ledger.createdAtMillis)}"
            else -> "No due entries yet"
        }
        val lastPaidMeta = when {
            lastPaidEntry != null -> "Last paid:\n${Formatters.formatDateTime(lastPaidEntry.entryDateMillis.takeIf { it > 0L } ?: lastPaidEntry.createdAtMillis)}"
            else -> "No payments yet"
        }

        // Pre-measure wrapping text blocks to compute exact dynamic bitmap height.
        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansBold
            textSize = 46f
            color = PineInk.toArgb()
        }
        val nameLayout = buildStaticLayout(ledger.name.ifBlank { "Account" }, namePaint, contentWidth)

        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansMedium
            textSize = 24f
            color = PineInkSecondary.toArgb()
        }
        val phoneLayout = ledger.phone?.takeIf { it.isNotBlank() }?.let {
            buildStaticLayout("Phone: ${it.trim()}", metaPaint, contentWidth)
        }
        val addressLayout = ledger.address?.takeIf { it.isNotBlank() }?.let {
            buildStaticLayout("Address: ${it.trim()}", metaPaint, contentWidth)
        }

        val metricGap = 24f
        val metricWidth = (contentWidth - metricGap) / 2f
        val metricTextWidth = (metricWidth - 52f).toInt()
        val metricMetaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansMedium
            textSize = 20f
            color = PineInkSecondary.toArgb()
        }
        val dueMetaLayout = buildStaticLayout(lastDueMeta, metricMetaPaint, metricTextWidth)
        val paidMetaLayout = buildStaticLayout(lastPaidMeta, metricMetaPaint, metricTextWidth)
        val metricCardHeight = 28f + 26f + 16f + 48f + 16f +
            maxOf(dueMetaLayout.height, paidMetaLayout.height).toFloat() + 28f

        val headerHeight = 166f
        val headerAccentStripe = 6f
        val statusBlockHeight = if (ledger.balanceStatus == BalanceStatus.DUE) 156f else 212f
        val footerHeight = if (sharedByName.isNotBlank()) 118f else 92f

        var totalCardHeight = headerHeight + headerAccentStripe
        totalCardHeight += 42f + nameLayout.height + 16f + 44f // Account name + category pill
        if (phoneLayout != null) totalCardHeight += 18f + phoneLayout.height
        if (addressLayout != null) totalCardHeight += 10f + addressLayout.height
        totalCardHeight += 34f + 2f + 34f // Divider spacing
        totalCardHeight += metricCardHeight + 28f
        totalCardHeight += statusBlockHeight + 36f
        totalCardHeight += footerHeight

        val imageHeight = (OUTER_MARGIN * 2f + totalCardHeight).toInt()
        val bitmap = createBitmap(IMAGE_WIDTH, imageHeight)
        val canvas = Canvas(bitmap)

        // Outer Ivory background
        canvas.drawColor(IvoryBg.toArgb())

        val cardRect = RectF(cardLeft, OUTER_MARGIN, cardRight, OUTER_MARGIN + totalCardHeight)

        // Soft ambient shadow + main card surface
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = CardWhite.toArgb()
            setShadowLayer(26f, 0f, 10f, android.graphics.Color.argb(26, 7, 66, 58))
        }
        canvas.drawRoundRect(cardRect, CARD_RADIUS, CARD_RADIUS, shadowPaint)

        // Clip inside rounded card for header gradient
        canvas.withSave {
            val clipPath = Path().apply {
                addRoundRect(cardRect, CARD_RADIUS, CARD_RADIUS, Path.Direction.CW)
            }
            clipPath(clipPath)

            // Header gradient band
            val headerRect = RectF(cardLeft, cardRect.top, cardRight, cardRect.top + headerHeight)
            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    headerRect.left,
                    headerRect.top,
                    headerRect.right,
                    headerRect.bottom,
                    BrandEmeraldLight.toArgb(),
                    BrandEmeraldDeep.toArgb(),
                    Shader.TileMode.CLAMP
                )
            }
            drawRect(headerRect, headerPaint)

            // Gold accent stripe below header
            val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    cardLeft,
                    0f,
                    cardRight,
                    0f,
                    GoldWarm.toArgb(),
                    GoldHighlight.toArgb(),
                    Shader.TileMode.CLAMP
                )
            }
            drawRect(
                cardLeft,
                headerRect.bottom,
                cardRight,
                headerRect.bottom + headerAccentStripe,
                stripePaint
            )

            // App logo inside header
            val logoSize = 86f
            val logoLeft = contentLeft
            val logoTop = cardRect.top + (headerHeight - logoSize) / 2f
            val logoRect = RectF(logoLeft, logoTop, logoLeft + logoSize, logoTop + logoSize)
            drawRoundedLogo(context, this, logoRect, 20f)

            // Brand title & subtitle
            val brandTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = sansBold
                textSize = 40f
                color = PureWhite.toArgb()
            }
            val brandSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = sansMedium
                textSize = 22f
                color = android.graphics.Color.argb(204, 255, 255, 255)
            }
            val brandTextX = logoRect.right + 22f
            drawText("DueBook", brandTextX, logoRect.top + 42f, brandTitlePaint)
            drawText("Personal Due Ledger", brandTextX, logoRect.top + 74f, brandSubPaint)

            // Statement badge pill on right of header
            val badgeText = "STATEMENT"
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = sansBold
                textSize = 19f
                letterSpacing = 0.08f
                color = GoldHighlight.toArgb()
            }
            val badgeTextWidth = badgePaint.measureText(badgeText)
            val badgePadX = 20f
            val badgeHeight = 42f
            val badgeRight = cardRight - CARD_PADDING
            val badgeLeft = badgeRight - badgeTextWidth - badgePadX * 2f
            val badgeTop = cardRect.top + (headerHeight - badgeHeight) / 2f
            val badgeRect = RectF(badgeLeft, badgeTop, badgeRight, badgeTop + badgeHeight)
            val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.argb(44, 243, 210, 122)
            }
            val badgeStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.6f
                color = android.graphics.Color.argb(120, 243, 210, 122)
            }
            drawRoundRect(badgeRect, badgeHeight / 2f, badgeHeight / 2f, badgeBgPaint)
            drawRoundRect(badgeRect, badgeHeight / 2f, badgeHeight / 2f, badgeStrokePaint)
            val badgeBaseline = badgeRect.centerY() - (badgePaint.descent() + badgePaint.ascent()) / 2f
            drawText(badgeText, badgeRect.left + badgePadX, badgeBaseline, badgePaint)
        }

        // Outer subtle border on card
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = WarmOutline.toArgb()
        }
        canvas.drawRoundRect(cardRect, CARD_RADIUS, CARD_RADIUS, cardBorderPaint)

        var y = cardRect.top + headerHeight + headerAccentStripe + 42f

        // Account Name
        canvas.withTranslation(contentLeft, y) {
            nameLayout.draw(this)
        }
        y += nameLayout.height + 16f

        // Category Pill
        val catLabel = ledger.category.label.uppercase()
        val catTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansBold
            textSize = 18f
            letterSpacing = 0.08f
            color = OnBrandEmeraldContainer.toArgb()
        }
        val catWidth = catTextPaint.measureText(catLabel) + 34f
        val catHeight = 44f
        val catRect = RectF(contentLeft, y, contentLeft + catWidth, y + catHeight)
        val catBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BrandEmeraldContainer.toArgb() }
        canvas.drawRoundRect(catRect, 14f, 14f, catBgPaint)
        val catBaseline = catRect.centerY() - (catTextPaint.descent() + catTextPaint.ascent()) / 2f
        canvas.drawText(catLabel, catRect.left + 17f, catBaseline, catTextPaint)
        y += catHeight

        // Optional Phone / Address
        if (phoneLayout != null) {
            y += 18f
            canvas.withTranslation(contentLeft, y) {
                phoneLayout.draw(this)
            }
            y += phoneLayout.height
        }
        if (addressLayout != null) {
            y += 10f
            canvas.withTranslation(contentLeft, y) {
                addressLayout.draw(this)
            }
            y += addressLayout.height
        }

        // Solid hairline divider
        y += 34f
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WarmOutline.toArgb()
            strokeWidth = 2f
        }
        canvas.drawLine(contentLeft, y, cardRight - CARD_PADDING, y, dividerPaint)
        y += 34f

        // 2-Column Summary Metrics: Total Due & Total Paid
        val dueCardRect = RectF(contentLeft, y, contentLeft + metricWidth, y + metricCardHeight)
        val paidCardRect = RectF(dueCardRect.right + metricGap, y, cardRight - CARD_PADDING, y + metricCardHeight)

        drawMetricCard(
            canvas = canvas,
            rect = dueCardRect,
            bgColor = DueLightContainer.toArgb(),
            borderColor = android.graphics.Color.argb(56, 190, 18, 60),
            label = "TOTAL DUE",
            labelColor = OnDueLightContainer.toArgb(),
            value = Money.formatAmount(ledger.totalBilledPaisa),
            valueColor = DueCrimson.toArgb(),
            metaLayout = dueMetaLayout,
            sansBold = sansBold,
            monoBold = monoBold
        )
        drawMetricCard(
            canvas = canvas,
            rect = paidCardRect,
            bgColor = PaidLightContainer.toArgb(),
            borderColor = android.graphics.Color.argb(56, 21, 128, 61),
            label = "TOTAL PAID",
            labelColor = OnPaidLightContainer.toArgb(),
            value = Money.formatAmount(ledger.totalPaidPaisa),
            valueColor = PaidGreen.toArgb(),
            metaLayout = paidMetaLayout,
            sansBold = sansBold,
            monoBold = monoBold
        )
        y += metricCardHeight + 28f

        // Hero Status Block: Remaining Due OR Paid Stamp Signature
        val statusRect = RectF(contentLeft, y, cardRight - CARD_PADDING, y + statusBlockHeight)
        if (ledger.balanceStatus == BalanceStatus.DUE) {
            drawRemainingDueBlock(
                canvas = canvas,
                rect = statusRect,
                amountText = Money.formatAmount(ledger.currentBalancePaisa),
                sansBold = sansBold,
                sansMedium = sansMedium,
                monoBold = monoBold
            )
        } else {
            drawPaidSignatureBlock(
                canvas = canvas,
                rect = statusRect,
                isAdvance = ledger.balanceStatus == BalanceStatus.ADVANCE,
                advanceAmountText = if (ledger.balanceStatus == BalanceStatus.ADVANCE) {
                    Money.formatAmount(abs(ledger.currentBalancePaisa))
                } else {
                    null
                },
                stampDateText = Formatters.formatFullDate(
                    lastPaidEntry?.entryDateMillis?.takeIf { it > 0L } ?: generatedAtMillis
                ),
                sansBold = sansBold,
                sansSemiBold = sansSemiBold,
                sansMedium = sansMedium
            )
        }
        y += statusBlockHeight + 36f

        // Dashed receipt tear-line above footer
        val dashedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = WarmOutline.toArgb()
            strokeWidth = 2.4f
            pathEffect = DashPathEffect(floatArrayOf(12f, 10f), 0f)
        }
        val dashPath = Path().apply {
            moveTo(contentLeft, y)
            lineTo(cardRight - CARD_PADDING, y)
        }
        canvas.drawPath(dashPath, dashedPaint)

        // Footer metadata
        val footerCenterY = y + footerHeight / 2f
        val footerMetaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansMedium
            textSize = 20f
            color = PineInkSecondary.toArgb()
        }
        val footerBrandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansBold
            textSize = 22f
            color = BrandEmerald.toArgb()
        }
        val brandMark = "DueBook"
        val brandMarkWidth = footerBrandPaint.measureText(brandMark)
        val brandBaseline = footerCenterY - (footerBrandPaint.descent() + footerBrandPaint.ascent()) / 2f
        val maxFooterLeftWidth = (cardRight - CARD_PADDING - brandMarkWidth - 40f - contentLeft).coerceAtLeast(100f)

        val generatedLine = TextUtils.ellipsize(
            "Generated • ${Formatters.formatDateTime(generatedAtMillis)}",
            TextPaint(footerMetaPaint),
            maxFooterLeftWidth,
            TextUtils.TruncateAt.END
        ).toString()
        if (sharedByName.isNotBlank()) {
            val sharedLine = TextUtils.ellipsize(
                "Shared by $sharedByName",
                TextPaint(footerMetaPaint),
                maxFooterLeftWidth,
                TextUtils.TruncateAt.END
            ).toString()
            canvas.drawText(generatedLine, contentLeft, footerCenterY - 6f, footerMetaPaint)
            canvas.drawText(sharedLine, contentLeft, footerCenterY + 26f, footerMetaPaint)
        } else {
            val baseline = footerCenterY - (footerMetaPaint.descent() + footerMetaPaint.ascent()) / 2f
            canvas.drawText(generatedLine, contentLeft, baseline, footerMetaPaint)
        }

        // Right footer brand mark
        canvas.drawText(brandMark, cardRight - CARD_PADDING - brandMarkWidth, brandBaseline, footerBrandPaint)

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GoldWarm.toArgb() }
        canvas.drawCircle(
            cardRight - CARD_PADDING - brandMarkWidth - 14f,
            footerCenterY,
            5.5f,
            dotPaint
        )

        return bitmap
    }

    private fun drawRoundedLogo(context: Context, canvas: Canvas, rect: RectF, radius: Float) {
        val rawLogo = BitmapFactory.decodeResource(context.resources, R.drawable.img_duebook_logo)
        canvas.withSave {
            val path = Path().apply {
                addRoundRect(rect, radius, radius, Path.Direction.CW)
            }
            clipPath(path)
            if (rawLogo != null) {
                try {
                    drawBitmap(rawLogo, null, rect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                } finally {
                    rawLogo.recycle()
                }
            } else {
                drawColor(BrandEmerald.toArgb())
            }
        }

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = android.graphics.Color.argb(120, 243, 210, 122)
        }
        canvas.drawRoundRect(rect, radius, radius, borderPaint)
    }

    private fun drawMetricCard(
        canvas: Canvas,
        rect: RectF,
        bgColor: Int,
        borderColor: Int,
        label: String,
        labelColor: Int,
        value: String,
        valueColor: Int,
        metaLayout: StaticLayout,
        sansBold: Typeface,
        monoBold: Typeface
    ) {
        val radius = 24f
        canvas.drawRoundRect(rect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor })
        canvas.drawRoundRect(
            rect,
            radius,
            radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.8f
                color = borderColor
            }
        )

        val x = rect.left + 26f
        val maxValWidth = rect.width() - 52f

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansBold
            textSize = 18f
            letterSpacing = 0.09f
            color = labelColor
        }
        canvas.drawText(label, x, rect.top + 46f, labelPaint)

        val valuePaint = fitTextPaint(
            text = value,
            baseSize = 36f,
            minSize = 22f,
            maxWidth = maxValWidth,
            typeface = monoBold,
            color = valueColor
        )
        canvas.drawText(value, x, rect.top + 104f, valuePaint)

        canvas.withTranslation(x, rect.top + 124f) {
            metaLayout.draw(this)
        }
    }

    private fun drawRemainingDueBlock(
        canvas: Canvas,
        rect: RectF,
        amountText: String,
        sansBold: Typeface,
        sansMedium: Typeface,
        monoBold: Typeface
    ) {
        val radius = 28f
        canvas.drawRoundRect(
            rect,
            radius,
            radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = DueLightContainer.toArgb() }
        )
        canvas.drawRoundRect(
            rect,
            radius,
            radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.6f
                color = DueCrimson.toArgb()
            }
        )

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansBold
            textSize = 21f
            letterSpacing = 0.09f
            color = OnDueLightContainer.toArgb()
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansMedium
            textSize = 21f
            color = PineInkSecondary.toArgb()
        }
        val leftX = rect.left + 34f
        canvas.drawText("REMAINING DUE", leftX, rect.centerY() - 10f, labelPaint)
        canvas.drawText("Balance pending", leftX, rect.centerY() + 26f, subPaint)

        val maxAmountWidth = rect.width() * 0.56f
        val amountPaint = fitTextPaint(
            text = amountText,
            baseSize = 50f,
            minSize = 28f,
            maxWidth = maxAmountWidth,
            typeface = monoBold,
            color = DueCrimson.toArgb()
        )
        val amountWidth = amountPaint.measureText(amountText)
        val amountBaseline = rect.centerY() - (amountPaint.descent() + amountPaint.ascent()) / 2f
        canvas.drawText(amountText, rect.right - 34f - amountWidth, amountBaseline, amountPaint)
    }

    private fun drawPaidSignatureBlock(
        canvas: Canvas,
        rect: RectF,
        isAdvance: Boolean,
        advanceAmountText: String?,
        stampDateText: String,
        sansBold: Typeface,
        sansSemiBold: Typeface,
        sansMedium: Typeface
    ) {
        val radius = 28f
        canvas.drawRoundRect(
            rect,
            radius,
            radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PaidLightContainer.toArgb() }
        )
        canvas.drawRoundRect(
            rect,
            radius,
            radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.6f
                color = PaidGreen.toArgb()
            }
        )

        val leftX = rect.left + 34f
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansBold
            textSize = 19f
            letterSpacing = 0.09f
            color = OnPaidLightContainer.toArgb()
        }
        val titleText = if (isAdvance && advanceAmountText != null) "Advance $advanceAmountText" else "All Dues Cleared"
        val maxStatusTextWidth = rect.width() - 295f
        val titlePaint = fitTextPaint(
            text = titleText,
            baseSize = if (isAdvance) 28f else 32f,
            minSize = 18f,
            maxWidth = maxStatusTextWidth,
            typeface = sansBold,
            color = OnPaidLightContainer.toArgb()
        )
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansMedium
            textSize = 21f
            color = PineInkSecondary.toArgb()
        }

        canvas.drawText("ACCOUNT STATUS", leftX, rect.top + 58f, labelPaint)
        canvas.drawText(
            titleText,
            leftX,
            rect.top + 108f,
            titlePaint
        )
        canvas.drawText(
            if (isAdvance) "Paid in full with extra credit" else "No remaining due balance",
            leftX,
            rect.top + 146f,
            subPaint
        )

        // Rotated PAID signature seal stamp on the right
        val stampCx = rect.right - 150f
        val stampCy = rect.centerY()
        val stampW = 214f
        val stampH = 122f
        val stampRect = RectF(-stampW / 2f, -stampH / 2f, stampW / 2f, stampH / 2f)

        canvas.withTranslation(stampCx, stampCy) {
            rotate(-10f)

            // Translucent stamp backdrop
            drawRoundRect(
                stampRect,
                18f,
                18f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.argb(175, 255, 255, 255)
                }
            )
            // Outer & inner seal rings
            drawRoundRect(
                stampRect,
                18f,
                18f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 4.5f
                    color = PaidGreen.toArgb()
                }
            )
            val innerRect = RectF(
                stampRect.left + 8f,
                stampRect.top + 8f,
                stampRect.right - 8f,
                stampRect.bottom - 8f
            )
            drawRoundRect(
                innerRect,
                12f,
                12f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1.8f
                    color = android.graphics.Color.argb(170, 21, 128, 61)
                }
            )

            // Crisp drawn checkmark beside PAID
            val checkPath = Path().apply {
                moveTo(-68f, -10f)
                lineTo(-55f, 4f)
                lineTo(-34f, -21f)
            }
            drawPath(
                checkPath,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 5.5f
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    color = PaidGreen.toArgb()
                }
            )

            val paidWordPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = sansBold
                textSize = 38f
                letterSpacing = 0.14f
                color = PaidGreen.toArgb()
            }
            drawText("PAID", -20f, 5f, paidWordPaint)

            // Signature line flourish + date inside stamp
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                strokeWidth = 1.6f
                color = android.graphics.Color.argb(145, 21, 128, 61)
            }
            drawLine(-72f, 20f, 72f, 20f, linePaint)

            val stampDatePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = sansSemiBold
                textSize = 15f
                letterSpacing = 0.04f
                color = OnPaidLightContainer.toArgb()
            }
            val dateW = stampDatePaint.measureText(stampDateText)
            drawText(stampDateText, -dateW / 2f, 40f, stampDatePaint)
        }
    }

    private fun fitTextPaint(
        text: String,
        baseSize: Float,
        minSize: Float,
        maxWidth: Float,
        typeface: Typeface,
        color: Int
    ): Paint {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = baseSize
            this.color = color
        }
        while (paint.measureText(text) > maxWidth && paint.textSize > minSize) {
            paint.textSize -= 2f
        }
        return paint
    }

    private fun buildStaticLayout(text: String, paint: TextPaint, width: Int): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(1))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(false)
            .setLineSpacing(4f, 1f)
            .build()
}
