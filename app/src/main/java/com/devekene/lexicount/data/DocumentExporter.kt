package com.devekene.lexicount.data

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.devekene.lexicount.domain.ProjectCategory
import com.devekene.lexicount.domain.TextAnalyzer
import com.devekene.lexicount.domain.TextStatistics
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ExportFormat(
  val extension: String,
  val mimeType: String,
  val label: String,
  val description: String,
) {
  PDF("pdf", "application/pdf", "PDF Manuscript", "Formatted pages with stats header"),
  MARKDOWN("md", "text/markdown", "Markdown (.md)", "Plain Markdown with frontmatter"),
  PLAIN_TEXT("txt", "text/plain", "Plain Text (.txt)", "Clean text with optional summary"),
  HTML("html", "text/html", "Print-Ready HTML", "Styled essay or story report"),
  CSV("csv", "text/csv", "CSV Analytics", "Spreadsheet metrics & word frequencies"),
}

object DocumentExporter {

  fun sanitizedFileName(title: String, format: ExportFormat): String {
    val clean = title
      .trim()
      .replace(Regex("""[^a-zA-Z0-9_\- ]"""), "")
      .replace(Regex("""\s+"""), "_")
      .ifBlank { "LexiCount_Draft" }
      .take(48)
    return "$clean.${format.extension}"
  }

  fun buildPlainText(
    document: DocumentEntity,
    stats: TextStatistics,
    includeStats: Boolean,
  ): String {
    if (!includeStats) return document.content
    val category = ProjectCategory.fromStorage(document.category).label
    val dateStr = formatDate(document.updatedAt)
    return buildString {
      appendLine(document.title)
      appendLine("=".repeat(document.title.length.coerceIn(12, 48)))
      appendLine("Category: $category  |  Updated: $dateStr")
      appendLine(
        "Words: ${TextAnalyzer.formatNumber(stats.wordCount)} / Goal: ${TextAnalyzer.formatNumber(document.wordGoal)}  |  " +
          "Characters: ${TextAnalyzer.formatNumber(stats.charCountWithSpaces)} (${TextAnalyzer.formatNumber(stats.charCountWithoutSpaces)} no spaces)"
      )
      appendLine(
        "Sentences: ${TextAnalyzer.formatNumber(stats.sentenceCount)}  |  Paragraphs: ${TextAnalyzer.formatNumber(stats.paragraphCount)}  |  " +
          "Readability: ${stats.readabilityLabel} (Grade ${TextAnalyzer.formatDecimal(stats.fleschKincaidGrade)})"
      )
      appendLine("-".repeat(48))
      appendLine()
      append(document.content)
    }
  }

  fun buildMarkdown(
    document: DocumentEntity,
    stats: TextStatistics,
    includeStats: Boolean,
    includeKeywords: Boolean,
  ): String {
    val category = ProjectCategory.fromStorage(document.category).label
    val dateStr = formatDate(document.updatedAt)
    return buildString {
      if (includeStats) {
        appendLine("---")
        appendLine("title: \"${document.title.replace("\"", "'")}\"")
        appendLine("category: \"$category\"")
        appendLine("updated: \"$dateStr\"")
        appendLine("words: ${stats.wordCount}")
        appendLine("word_goal: ${document.wordGoal}")
        appendLine("characters_with_spaces: ${stats.charCountWithSpaces}")
        appendLine("characters_no_spaces: ${stats.charCountWithoutSpaces}")
        appendLine("reading_time: \"${TextAnalyzer.formatDuration(stats.readingTimeSeconds)}\"")
        appendLine("flesch_kincaid_grade: ${TextAnalyzer.formatDecimal(stats.fleschKincaidGrade)}")
        appendLine("---")
        appendLine()
      }
      appendLine(document.content)
      if (includeKeywords && stats.topWordsFiltered.isNotEmpty()) {
        appendLine()
        appendLine("---")
        appendLine("### Top Keywords")
        stats.topWordsFiltered.take(10).forEach { wf ->
          appendLine("- **${wf.word}**: ${wf.count} (${TextAnalyzer.formatDecimal(wf.percentage)}%)")
        }
      }
    }
  }

  fun buildHtml(
    document: DocumentEntity,
    stats: TextStatistics,
    includeStats: Boolean,
    includeKeywords: Boolean,
  ): String {
    val category = ProjectCategory.fromStorage(document.category).label
    val dateStr = formatDate(document.updatedAt)
    val escapedTitle = escapeHtml(document.title)
    val paragraphsHtml = document.content
      .split(Regex("""\n\s*\n"""))
      .joinToString("\n") { para ->
        val lines = escapeHtml(para.trim()).replace("\n", "<br/>")
        if (lines.isBlank()) "" else "<p>$lines</p>"
      }

    return buildString {
      appendLine("<!DOCTYPE html>")
      appendLine("<html lang=\"en\"><head><meta charset=\"UTF-8\"/>")
      appendLine("<title>$escapedTitle</title>")
      appendLine(
        """
        <style>
          body { font-family: Georgia, 'Times New Roman', serif; max-width: 760px; margin: 40px auto; padding: 0 24px; color: #101914; background: #FFFFFF; line-height: 1.7; }
          header { border-bottom: 2px solid #144D36; padding-bottom: 16px; margin-bottom: 24px; }
          h1 { margin: 0 0 6px 0; font-size: 28px; }
          .meta { font-family: sans-serif; font-size: 13px; color: #4F5D55; }
          .stats-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(140px, 1fr)); gap: 12px; background: #F6F8F7; padding: 16px; border-radius: 10px; margin-bottom: 28px; font-family: sans-serif; }
          .stat-item strong { display: block; font-size: 18px; color: #144D36; }
          .stat-item span { font-size: 12px; color: #4F5D55; }
          .keywords { margin-top: 32px; padding-top: 16px; border-top: 1px solid #C8D5CE; font-family: sans-serif; font-size: 13px; }
          .chip { display: inline-block; background: #EEF3F0; padding: 4px 10px; border-radius: 999px; margin: 4px 6px 4px 0; }
        </style>
        """.trimIndent()
      )
      appendLine("</head><body>")
      appendLine("<header><h1>$escapedTitle</h1>")
      appendLine("<div class=\"meta\">$category &bull; Updated $dateStr</div></header>")
      if (includeStats) {
        appendLine("<section class=\"stats-grid\">")
        appendLine("<div class=\"stat-item\"><strong>${TextAnalyzer.formatNumber(stats.wordCount)}</strong><span>Words (Goal: ${TextAnalyzer.formatNumber(document.wordGoal)})</span></div>")
        appendLine("<div class=\"stat-item\"><strong>${TextAnalyzer.formatNumber(stats.charCountWithSpaces)}</strong><span>Chars (w/ spaces)</span></div>")
        appendLine("<div class=\"stat-item\"><strong>${TextAnalyzer.formatNumber(stats.charCountWithoutSpaces)}</strong><span>Chars (no spaces)</span></div>")
        appendLine("<div class=\"stat-item\"><strong>${TextAnalyzer.formatNumber(stats.sentenceCount)}</strong><span>Sentences</span></div>")
        appendLine("<div class=\"stat-item\"><strong>${TextAnalyzer.formatDuration(stats.readingTimeSeconds)}</strong><span>Reading Time</span></div>")
        appendLine("<div class=\"stat-item\"><strong>Grade ${TextAnalyzer.formatDecimal(stats.fleschKincaidGrade)}</strong><span>${stats.readabilityLabel}</span></div>")
        appendLine("</section>")
      }
      appendLine("<main>$paragraphsHtml</main>")
      if (includeKeywords && stats.topWordsFiltered.isNotEmpty()) {
        appendLine("<section class=\"keywords\"><h3>Top Keywords</h3>")
        stats.topWordsFiltered.take(12).forEach { wf ->
          appendLine("<span class=\"chip\">${escapeHtml(wf.word)}: ${wf.count}</span>")
        }
        appendLine("</section>")
      }
      appendLine("</body></html>")
    }
  }

  fun buildCsv(document: DocumentEntity, stats: TextStatistics): String {
    val category = ProjectCategory.fromStorage(document.category).label
    return buildString {
      appendLine("Metric,Value")
      appendLine("\"Title\",\"${document.title.replace("\"", "\"\"")}\"")
      appendLine("\"Category\",\"$category\"")
      appendLine("\"Words\",${stats.wordCount}")
      appendLine("\"Total Raw Words\",${stats.rawWordCount}")
      appendLine("\"Reference Section Words\",${stats.referenceWordCount}")
      appendLine("\"Word Goal\",${document.wordGoal}")
      appendLine("\"Characters (With Spaces)\",${stats.charCountWithSpaces}")
      appendLine("\"Characters (No Spaces)\",${stats.charCountWithoutSpaces}")
      appendLine("\"Letters\",${stats.letterCount}")
      appendLine("\"Digits\",${stats.digitCount}")
      appendLine("\"Punctuation\",${stats.punctuationCount}")
      appendLine("\"Sentences\",${stats.sentenceCount}")
      appendLine("\"Paragraphs\",${stats.paragraphCount}")
      appendLine("\"Lines\",${stats.lineCount}")
      appendLine("\"Unique Words\",${stats.uniqueWordCount}")
      appendLine("\"Lexical Diversity (%)\",${TextAnalyzer.formatDecimal(stats.lexicalDiversityPercent)}")
      appendLine("\"Average Word Length\",${TextAnalyzer.formatDecimal(stats.averageWordLength)}")
      appendLine("\"Average Sentence Length\",${TextAnalyzer.formatDecimal(stats.averageSentenceLength)}")
      appendLine("\"Reading Time (sec)\",${stats.readingTimeSeconds}")
      appendLine("\"Speaking Time (sec)\",${stats.speakingTimeSeconds}")
      appendLine("\"Flesch Reading Ease\",${TextAnalyzer.formatDecimal(stats.fleschReadingEase)}")
      appendLine("\"Flesch-Kincaid Grade\",${TextAnalyzer.formatDecimal(stats.fleschKincaidGrade)}")
      appendLine("\"Coleman-Liau Index\",${TextAnalyzer.formatDecimal(stats.colemanLiauIndex)}")
      appendLine("\"Dialogue Words\",${stats.dialogueWordCount}")
      appendLine()
      appendLine("Top Keyword,Count,Share (%)")
      stats.topWordsFiltered.forEach { wf ->
        appendLine("\"${wf.word.replace("\"", "\"\"")}\",${wf.count},${TextAnalyzer.formatDecimal(wf.percentage)}")
      }
    }
  }

  fun buildShareSummary(document: DocumentEntity, stats: TextStatistics): String {
    val category = ProjectCategory.fromStorage(document.category).label
    return buildString {
      appendLine("${document.title} ($category)")
      appendLine("Words: ${TextAnalyzer.formatNumber(stats.wordCount)} / ${TextAnalyzer.formatNumber(document.wordGoal)}")
      appendLine("Characters: ${TextAnalyzer.formatNumber(stats.charCountWithSpaces)} (${TextAnalyzer.formatNumber(stats.charCountWithoutSpaces)} no spaces)")
      appendLine("Sentences: ${stats.sentenceCount} · Paragraphs: ${stats.paragraphCount}")
      appendLine("Reading Time: ${TextAnalyzer.formatDuration(stats.readingTimeSeconds)} · Readability: ${stats.readabilityLabel} (Grade ${TextAnalyzer.formatDecimal(stats.fleschKincaidGrade)})")
    }
  }

  fun buildPdfBytes(
    document: DocumentEntity,
    stats: TextStatistics,
    includeStats: Boolean,
  ): ByteArray {
    val pdf = PdfDocument()
    val pageWidth = 595 // A4 points
    val pageHeight = 842
    val margin = 48f
    val contentWidth = (pageWidth - margin * 2).toInt()

    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#101914")
      textSize = 20f
      typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#4F5D55")
      textSize = 10.5f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    val statsBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#F6F8F7")
      style = Paint.Style.FILL
    }
    val accentLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#144D36")
      strokeWidth = 2f
    }
    val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#101914")
      textSize = 11.5f
      typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
    }

    var pageNumber = 1
    var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
    var page = pdf.startPage(pageInfo)
    var canvas = page.canvas
    var cursorY = margin

    // Title
    val titleLayout = StaticLayout.Builder
      .obtain(document.title, 0, document.title.length, titlePaint, contentWidth)
      .setAlignment(Layout.Alignment.ALIGN_NORMAL)
      .build()
    canvas.save()
    canvas.translate(margin, cursorY)
    titleLayout.draw(canvas)
    canvas.restore()
    cursorY += titleLayout.height + 6f

    // Meta subtitle
    val category = ProjectCategory.fromStorage(document.category).label
    val metaLine = "$category  •  Updated ${formatDate(document.updatedAt)}"
    canvas.drawText(metaLine, margin, cursorY + 10f, metaPaint)
    cursorY += 20f
    canvas.drawLine(margin, cursorY, pageWidth - margin, cursorY, accentLinePaint)
    cursorY += 14f

    if (includeStats) {
      val boxHeight = 52f
      canvas.drawRoundRect(margin, cursorY, pageWidth - margin, cursorY + boxHeight, 8f, 8f, statsBoxPaint)
      val row1 =
        "Words: ${TextAnalyzer.formatNumber(stats.wordCount)} / ${TextAnalyzer.formatNumber(document.wordGoal)}    " +
          "Chars: ${TextAnalyzer.formatNumber(stats.charCountWithSpaces)} (${TextAnalyzer.formatNumber(stats.charCountWithoutSpaces)} no spaces)    " +
          "Sentences: ${stats.sentenceCount}"
      val row2 =
        "Paragraphs: ${stats.paragraphCount}    Read Time: ${TextAnalyzer.formatDuration(stats.readingTimeSeconds)}    " +
          "Readability: ${stats.readabilityLabel} (Grade ${TextAnalyzer.formatDecimal(stats.fleschKincaidGrade)})"
      canvas.drawText(row1, margin + 12f, cursorY + 20f, metaPaint)
      canvas.drawText(row2, margin + 12f, cursorY + 38f, metaPaint)
      cursorY += boxHeight + 18f
    }

    // Body text paginated via StaticLayout lines
    val bodyText = document.content.ifBlank { "(Empty draft)" }
    val fullLayout = StaticLayout.Builder
      .obtain(bodyText, 0, bodyText.length, bodyPaint, contentWidth)
      .setAlignment(Layout.Alignment.ALIGN_NORMAL)
      .setLineSpacing(4f, 1.15f)
      .build()

    val bottomLimit = pageHeight - margin - 18f
    for (lineIdx in 0 until fullLayout.lineCount) {
      val lineTop = fullLayout.getLineTop(lineIdx)
      val lineBottom = fullLayout.getLineBottom(lineIdx)
      val lineHeight = (lineBottom - lineTop).toFloat()

      if (cursorY + lineHeight > bottomLimit) {
        canvas.drawText("Page $pageNumber", pageWidth - margin - 40f, pageHeight - 24f, metaPaint)
        pdf.finishPage(page)
        pageNumber++
        pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        page = pdf.startPage(pageInfo)
        canvas = page.canvas
        cursorY = margin
      }

      val start = fullLayout.getLineStart(lineIdx)
      val end = fullLayout.getLineEnd(lineIdx)
      val lineText = bodyText.substring(start, end).trimEnd('\n')
      val baseline = cursorY + (fullLayout.getLineBaseline(lineIdx) - lineTop)
      canvas.drawText(lineText, margin, baseline, bodyPaint)
      cursorY += lineHeight
    }

    canvas.drawText("Page $pageNumber", pageWidth - margin - 40f, pageHeight - 24f, metaPaint)
    pdf.finishPage(page)

    val out = ByteArrayOutputStream()
    pdf.writeTo(out)
    pdf.close()
    return out.toByteArray()
  }

  fun writeBytesToUri(context: Context, uri: Uri, bytes: ByteArray): Result<Unit> = runCatching {
    context.contentResolver.openOutputStream(uri)?.use { stream ->
      stream.write(bytes)
      stream.flush()
    } ?: error("Could not open output stream")
  }

  fun readTextFromUri(context: Context, uri: Uri): Result<Pair<String, String>> = runCatching {
    val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
      it.readText()
    } ?: error("Could not open input stream")

    var fileName = "Imported Draft"
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
      val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
      if (nameIndex >= 0 && cursor.moveToFirst()) {
        val rawName = cursor.getString(nameIndex)
        if (!rawName.isNullOrBlank()) {
          fileName = rawName.substringBeforeLast('.')
        }
      }
    }
    fileName to content
  }

  private fun formatDate(timestamp: Long): String {
    return SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()).format(Date(timestamp))
  }

  private fun escapeHtml(raw: String): String {
    return raw
      .replace("&", "&amp;")
      .replace("<", "&lt;")
      .replace(">", "&gt;")
      .replace("\"", "&quot;")
  }
}
