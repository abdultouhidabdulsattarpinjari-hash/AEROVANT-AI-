package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.model.SubscriptionTier
import com.example.model.UserWallet
import java.io.File
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class StudyExportFormat(
    val extension: String,
    val mimeType: String,
    val displayName: String
) {
    PDF(extension = "pdf", mimeType = "application/pdf", displayName = "PDF (.pdf)"),
    MARKDOWN(extension = "md", mimeType = "text/markdown", displayName = "Markdown (.md)")
}

data class StudyExportPayload(
    val toolId: String,
    val title: String,
    val category: String,
    val language: String,
    val content: String,
    val userWallet: UserWallet?
)

internal sealed class StyledPdfBlock {
    data class Heading(val level: Int, val text: String) : StyledPdfBlock()
    data class FlashcardHeader(val text: String) : StyledPdfBlock()
    data class FlashcardSide(val label: String, val text: String, val isAnswer: Boolean) : StyledPdfBlock()
    data class Bullet(val text: String) : StyledPdfBlock()
    data class Paragraph(val text: String) : StyledPdfBlock()
    data object Divider : StyledPdfBlock()
}

object StudyDocumentExporter {

    private const val PAGE_WIDTH = 595   // A4 width in PostScript points (72 dpi)
    private const val PAGE_HEIGHT = 842  // A4 height in PostScript points
    private const val MARGIN_X = 44f
    private const val TOP_MARGIN = 44f
    private const val BOTTOM_MARGIN = 52f
    private const val CONTENT_WIDTH = (PAGE_WIDTH - MARGIN_X * 2).toInt()

    fun shouldApplyWatermark(userWallet: UserWallet?): Boolean {
        val tier = SubscriptionTier.fromId(userWallet?.planId ?: SubscriptionTier.FREE.id)
        return tier.hasWatermark && userWallet?.isOwner != true
    }

    fun sanitizeFileBaseName(rawTitle: String, fallback: String = "aerovant_study_notes"): String {
        val cleaned = rawTitle
            .trim()
            .replace(Regex("[^a-zA-Z0-9]+"), "_")
            .trim('_')
            .take(42)
        return if (cleaned.isBlank()) fallback else cleaned
    }

    fun suggestedFileName(payload: StudyExportPayload, format: StudyExportFormat): String {
        val base = sanitizeFileBaseName(payload.title.ifBlank { payload.toolId })
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        return "${base}_$stamp.${format.extension}"
    }

    /**
     * Formats study notes, flashcards, summaries, or exam guides into clean Markdown (.md),
     * preserving headings, lists, and Q/A or Front/Back flashcard structure and enforcing
     * the user's subscription watermark policy.
     */
    fun formatMarkdown(payload: StudyExportPayload): String {
        val dateStr = SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date())
        val footer = if (shouldApplyWatermark(payload.userWallet)) {
            "\n\n---\n_Exported with AEROVANT AI — Student Zone (Free Plan). Upgrade to Pro for clean watermark-free study exports._"
        } else {
            ""
        }
        val cleanBody = payload.content.trim()
        return buildString {
            append("# ${payload.title.trim()}\n\n")
            append("> **Category:** ${payload.category} | **Language:** ${payload.language} | **Date:** $dateStr\n\n")
            append(cleanBody)
            append(footer)
        }
    }

    /**
     * Parses Markdown / study notes / flashcards into styled PDF layout blocks so both
     * regular notes and Front/Back or Q/A flashcards render with clean hierarchy.
     */
    internal fun parseDocumentBlocks(rawContent: String): List<StyledPdfBlock> {
        val blocks = mutableListOf<StyledPdfBlock>()
        val normalized = rawContent.replace("\r\n", "\n").lines()

        for (rawLine in normalized) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue

            when {
                line == "---" || line == "***" -> {
                    blocks.add(StyledPdfBlock.Divider)
                }
                line.startsWith("### ") -> {
                    blocks.add(StyledPdfBlock.Heading(3, stripInlineMarkdown(line.removePrefix("### ").trim())))
                }
                line.startsWith("## ") -> {
                    blocks.add(StyledPdfBlock.Heading(2, stripInlineMarkdown(line.removePrefix("## ").trim())))
                }
                line.startsWith("# ") -> {
                    blocks.add(StyledPdfBlock.Heading(1, stripInlineMarkdown(line.removePrefix("# ").trim())))
                }
                line.matches(Regex("^(?:\\*\\*)?(?:Flashcard|Card)\\s*#?\\d+[:.\\-*\\s]*.*$", RegexOption.IGNORE_CASE)) -> {
                    blocks.add(StyledPdfBlock.FlashcardHeader(stripInlineMarkdown(line)))
                }
                line.matches(Regex("^(?:\\*\\*)?(?:Front|Question|Q)\\s*:\\s*(.*)$", RegexOption.IGNORE_CASE)) -> {
                    val body = line.replaceFirst(Regex("^(?:\\*\\*)?(?:Front|Question|Q)\\s*:\\s*(?:\\*\\*)?", RegexOption.IGNORE_CASE), "")
                    blocks.add(StyledPdfBlock.FlashcardSide("FRONT / Q", stripInlineMarkdown(body), isAnswer = false))
                }
                line.matches(Regex("^(?:\\*\\*)?(?:Back|Answer|A|Hint)\\s*:\\s*(.*)$", RegexOption.IGNORE_CASE)) -> {
                    val labelMatch = Regex("^(?:\\*\\*)?(Back|Answer|A|Hint)\\s*:", RegexOption.IGNORE_CASE).find(line)
                    val label = labelMatch?.groupValues?.getOrNull(1)?.uppercase(Locale.US) ?: "ANSWER"
                    val body = line.replaceFirst(Regex("^(?:\\*\\*)?(?:Back|Answer|A|Hint)\\s*:\\s*(?:\\*\\*)?", RegexOption.IGNORE_CASE), "")
                    blocks.add(StyledPdfBlock.FlashcardSide(label, stripInlineMarkdown(body), isAnswer = true))
                }
                line.startsWith("- ") || line.startsWith("* ") || line.startsWith("• ") -> {
                    blocks.add(StyledPdfBlock.Bullet(stripInlineMarkdown(line.drop(2).trim())))
                }
                else -> {
                    blocks.add(StyledPdfBlock.Paragraph(stripInlineMarkdown(line)))
                }
            }
        }
        return blocks
    }

    internal fun stripInlineMarkdown(text: String): String {
        return text
            .replace(Regex("\\*\\*(.*?)\\*\\*"), "$1")
            .replace(Regex("__(.*?)__"), "$1")
            .replace(Regex("`([^`]+)`"), "$1")
            .trim()
    }

    /**
     * Generates a multi-page A4 PDF directly into the supplied [OutputStream].
     */
    fun writePdfToStream(payload: StudyExportPayload, outputStream: OutputStream) {
        val pdf = PdfDocument()
        val applyWatermark = shouldApplyWatermark(payload.userWallet)
        val dateStr = SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date())

        val headerTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val h1Paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E3A8A")
            textSize = 14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val h2Paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2563EB")
            textSize = 12.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val cardHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6D28D9")
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val boldBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val accentBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2563EB")
            strokeWidth = 2.5f
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }
        val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F1F5F9")
            style = Paint.Style.FILL
        }
        val answerFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#ECFDF5")
            style = Paint.Style.FILL
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 8.5f
        }

        val blocks = parseDocumentBlocks(payload.content)
        val maxY = PAGE_HEIGHT - BOTTOM_MARGIN

        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        var y = TOP_MARGIN

        fun drawFooter(c: Canvas, pNum: Int) {
            c.drawLine(MARGIN_X, PAGE_HEIGHT - 36f, PAGE_WIDTH - MARGIN_X, PAGE_HEIGHT - 36f, dividerPaint)
            val leftLabel = if (applyWatermark) {
                "Generated with AEROVANT AI — Student Zone (Free Plan)"
            } else {
                "AEROVANT AI • Student Zone Study Export"
            }
            c.drawText(leftLabel, MARGIN_X, PAGE_HEIGHT - 22f, footerPaint)
            val pageText = "Page $pNum"
            val pageWidth = footerPaint.measureText(pageText)
            c.drawText(pageText, PAGE_WIDTH - MARGIN_X - pageWidth, PAGE_HEIGHT - 22f, footerPaint)
        }

        fun startNewPage() {
            drawFooter(canvas, pageNumber)
            pdf.finishPage(page)
            pageNumber++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            canvas = page.canvas
            y = TOP_MARGIN
        }

        fun buildStaticLayout(text: String, paint: TextPaint, width: Int): StaticLayout {
            return StaticLayout.Builder
                .obtain(text, 0, text.length, paint, width.coerceAtLeast(100))
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(3f, 1.15f)
                .setIncludePad(false)
                .build()
        }

        // Draw first page header
        val titleLayout = buildStaticLayout(payload.title.trim(), headerTitlePaint, CONTENT_WIDTH)
        canvas.save()
        canvas.translate(MARGIN_X, y)
        titleLayout.draw(canvas)
        canvas.restore()
        y += titleLayout.height + 6f

        val metaText = "${payload.category}  •  ${payload.language}  •  $dateStr"
        val metaLayout = buildStaticLayout(metaText, subtitlePaint, CONTENT_WIDTH)
        canvas.save()
        canvas.translate(MARGIN_X, y)
        metaLayout.draw(canvas)
        canvas.restore()
        y += metaLayout.height + 10f

        canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, accentBarPaint)
        y += 16f

        for (block in blocks) {
            when (block) {
                is StyledPdfBlock.Divider -> {
                    if (y + 16f > maxY) startNewPage()
                    y += 6f
                    canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, dividerPaint)
                    y += 10f
                }

                is StyledPdfBlock.Heading -> {
                    val paint = if (block.level <= 1) h1Paint else h2Paint
                    val layout = buildStaticLayout(block.text, paint, CONTENT_WIDTH)
                    if (y + layout.height + 10f > maxY) startNewPage()
                    y += 6f
                    canvas.save()
                    canvas.translate(MARGIN_X, y)
                    layout.draw(canvas)
                    canvas.restore()
                    y += layout.height + 6f
                }

                is StyledPdfBlock.FlashcardHeader -> {
                    val layout = buildStaticLayout(block.text, cardHeaderPaint, CONTENT_WIDTH)
                    if (y + layout.height + 12f > maxY) startNewPage()
                    y += 8f
                    canvas.save()
                    canvas.translate(MARGIN_X, y)
                    layout.draw(canvas)
                    canvas.restore()
                    y += layout.height + 4f
                }

                is StyledPdfBlock.FlashcardSide -> {
                    val textWidth = CONTENT_WIDTH - 20
                    val fullText = "${block.label}: ${block.text}"
                    val layout = buildStaticLayout(
                        fullText,
                        if (block.isAnswer) bodyPaint else boldBodyPaint,
                        textWidth
                    )
                    val boxHeight = layout.height + 14f
                    if (y + boxHeight + 6f > maxY) startNewPage()

                    canvas.drawRoundRect(
                        MARGIN_X,
                        y,
                        PAGE_WIDTH - MARGIN_X,
                        y + boxHeight,
                        6f,
                        6f,
                        if (block.isAnswer) answerFillPaint else cardFillPaint
                    )
                    canvas.save()
                    canvas.translate(MARGIN_X + 10f, y + 7f)
                    layout.draw(canvas)
                    canvas.restore()
                    y += boxHeight + (if (block.isAnswer) 8f else 4f)
                }

                is StyledPdfBlock.Bullet -> {
                    val layout = buildStaticLayout("•  ${block.text}", bodyPaint, CONTENT_WIDTH - 12)
                    if (y + layout.height + 4f > maxY) startNewPage()
                    canvas.save()
                    canvas.translate(MARGIN_X + 10f, y)
                    layout.draw(canvas)
                    canvas.restore()
                    y += layout.height + 4f
                }

                is StyledPdfBlock.Paragraph -> {
                    val layout = buildStaticLayout(block.text, bodyPaint, CONTENT_WIDTH)
                    if (y + layout.height + 6f > maxY) startNewPage()
                    canvas.save()
                    canvas.translate(MARGIN_X, y)
                    layout.draw(canvas)
                    canvas.restore()
                    y += layout.height + 6f
                }
            }
        }

        drawFooter(canvas, pageNumber)
        pdf.finishPage(page)

        outputStream.use { out ->
            pdf.writeTo(out)
        }
        pdf.close()
    }

    fun writePdfToUri(context: Context, uri: Uri, payload: StudyExportPayload): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            writePdfToStream(payload, stream)
        } ?: error("Unable to open destination file.")
    }

    fun writeMarkdownToUri(context: Context, uri: Uri, payload: StudyExportPayload): Result<Unit> = runCatching {
        val md = formatMarkdown(payload)
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(md.toByteArray(Charsets.UTF_8))
        } ?: error("Unable to open destination file.")
    }

    fun shareExportFile(
        context: Context,
        payload: StudyExportPayload,
        format: StudyExportFormat
    ): Result<Unit> = runCatching {
        val exportDir = File(context.cacheDir, "student_exports").apply { mkdirs() }
        val fileName = suggestedFileName(payload, format)
        val outFile = File(exportDir, fileName)

        when (format) {
            StudyExportFormat.PDF -> {
                outFile.outputStream().use { stream ->
                    writePdfToStream(payload, stream)
                }
            }
            StudyExportFormat.MARKDOWN -> {
                outFile.writeText(formatMarkdown(payload), Charsets.UTF_8)
            }
        }

        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = format.mimeType
            putExtra(Intent.EXTRA_SUBJECT, "${payload.title} — Aerovant Student Zone")
            putExtra(Intent.EXTRA_STREAM, contentUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, "Export ${format.displayName}")
        )
    }
}
