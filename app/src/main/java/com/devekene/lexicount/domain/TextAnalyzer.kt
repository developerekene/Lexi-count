package com.devekene.lexicount.domain

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

object TextAnalyzer {

  private val URL_REGEX = Regex("""https?://\S+|www\.\S+""", RegexOption.IGNORE_CASE)
  private val MD_LINK_REGEX = Regex("""\[([^\]]+)\]\(([^)]+)\)""")
  private val MD_SYNTAX_REGEX = Regex("""(^|\s)[#>*`~_]{1,6}(?=\s)|[*_`~]{1,3}""", RegexOption.MULTILINE)
  private val REFERENCE_HEADING_REGEX =
    Regex("""(?im)^[ \t]*(?:#{1,4}[ \t]*)?(references|bibliography|works cited|reference list)[ \t]*:?[ \t]*$""")
  private val PARENTHETICAL_CITATION_REGEX =
    Regex("""\(\s*[A-Z][^()\n]{1,65}?(?:19|20)\d{2}[a-z]?(?:\s*,\s*p{1,2}\.?\s*\d+(?:\s*[-–]\s*\d+)?)?\s*\)|\[\s*\d+(?:\s*[-–,]\s*\d+)*\s*]""")

  private val WORD_KEEP_HYPHEN_REGEX = Regex("""[\p{L}\p{N}]+(?:['’\-][\p{L}\p{N}]+)*""")
  private val WORD_SPLIT_HYPHEN_REGEX = Regex("""[\p{L}\p{N}]+(?:['’][\p{L}\p{N}]+)*""")

  private val SENTENCE_SPLIT_REGEX = Regex("""(?<=[.!?…])(?:["”’)\]]*)\s+|\n{2,}""")
  private val DIALOGUE_REGEX = Regex("""["“]([^"”\n]{1,1200})["”]""")
  private val PASSIVE_OR_FILLER_REGEX =
    Regex("""\b(?:is|are|was|were|be|been|being)\s+\w+(?:ed|en)\b|\b(?:very|really|just|actually|basically|literally|quite)\b""", RegexOption.IGNORE_CASE)

  private val STOP_WORDS = setOf(
    "the", "be", "to", "of", "and", "a", "in", "that", "have", "i", "it", "for", "not", "on",
    "with", "he", "as", "you", "do", "at", "this", "but", "his", "by", "from", "they", "we",
    "say", "her", "she", "or", "an", "will", "my", "one", "all", "would", "there", "their",
    "what", "so", "up", "out", "if", "about", "who", "get", "which", "go", "me", "when",
    "make", "can", "like", "time", "no", "just", "him", "know", "take", "into", "your",
    "some", "could", "them", "see", "other", "than", "then", "now", "look", "only", "come",
    "its", "over", "think", "also", "back", "after", "use", "two", "how", "our", "work",
    "first", "well", "way", "even", "new", "want", "because", "any", "these", "give", "most",
    "us", "is", "are", "was", "were", "been", "has", "had", "did", "does", "am", "being",
    "such", "more", "may", "might", "must", "shall", "should", "very", "much", "through",
    "where", "while", "between", "under", "still", "each", "own", "those", "here", "both"
  )

  fun analyzeSelection(selectedText: String, rules: CountingRules): SelectionStatistics {
    if (selectedText.isEmpty()) return SelectionStatistics()
    val charsWithSpaces = selectedText.length
    val charsWithoutSpaces = selectedText.count { !it.isWhitespace() }
    val words = extractTokens(preprocessText(selectedText, rules), rules).size
    return SelectionStatistics(
      wordCount = words,
      charCountWithSpaces = charsWithSpaces,
      charCountWithoutSpaces = charsWithoutSpaces,
    )
  }

  fun analyze(text: String, rules: CountingRules): TextStatistics {
    if (text.isBlank()) {
      val whitespaceCount = text.count { it.isWhitespace() }
      return TextStatistics(
        charCountWithSpaces = text.length,
        charCountWithoutSpaces = text.length - whitespaceCount,
        whitespaceCount = whitespaceCount,
        lineCount = if (text.isEmpty()) 0 else text.count { it == '\n' } + 1,
        sentenceBuckets = defaultBuckets(),
        readabilityLabel = "Ready to analyze",
      )
    }

    // Character breakdown on the exact document text
    var letters = 0
    var digits = 0
    var whitespace = 0
    var punctuation = 0
    for (ch in text) {
      when {
        ch.isLetter() -> letters++
        ch.isDigit() -> digits++
        ch.isWhitespace() -> whitespace++
        else -> punctuation++
      }
    }
    val charCountWithSpaces = text.length
    val charCountWithoutSpaces = charCountWithSpaces - whitespace
    val lineCount = text.count { it == '\n' } + 1
    val paragraphs = text.split(Regex("""\n\s*\n""")).count { it.isNotBlank() }.coerceAtLeast(1)

    // Academic references split
    val refMatch = REFERENCE_HEADING_REGEX.find(text)
    val bodyText = if (refMatch != null) text.substring(0, refMatch.range.first) else text
    val refText = if (refMatch != null) text.substring(refMatch.range.first) else ""
    val referenceWordCount = if (refText.isNotBlank()) {
      extractTokens(preprocessText(refText, rules.copy(excludeParentheticalCitations = false)), rules).size
    } else 0

    val citationMatches = PARENTHETICAL_CITATION_REGEX.findAll(bodyText).count()

    // Raw word count (before reference/citation exclusions, respecting hyphen/number/url/md)
    val rawTokens = extractTokens(
      preprocessText(text, rules.copy(excludeParentheticalCitations = false)),
      rules
    )
    val rawWordCount = rawTokens.size

    // Effective text for primary word count
    val scopedText = if (rules.excludeReferencesSection && refMatch != null) bodyText else text
    val cleanedText = preprocessText(scopedText, rules)
    val words = extractTokens(cleanedText, rules)
    val wordCount = words.size

    // Dialogue words (always measured on body/scoped text)
    val dialogueWordCount = DIALOGUE_REGEX.findAll(scopedText).sumOf { match ->
      extractTokens(match.groupValues[1], rules).size
    }
    val dialoguePercent = if (wordCount > 0) {
      (dialogueWordCount.toFloat() / wordCount.toFloat() * 100f).coerceIn(0f, 100f)
    } else 0f

    // Sentence splitting & bucketing
    val sentences = cleanedText
      .split(SENTENCE_SPLIT_REGEX)
      .map { it.trim() }
      .filter { it.any { ch -> ch.isLetterOrDigit() } }

    val sentenceCount = if (wordCount > 0) max(1, sentences.size) else 0

    var shortCount = 0
    var mediumCount = 0
    var longCount = 0
    var complexCount = 0
    for (sentence in sentences) {
      val sWords = extractTokens(sentence, rules).size
      when {
        sWords == 0 -> Unit
        sWords < 10 -> shortCount++
        sWords <= 20 -> mediumCount++
        sWords <= 35 -> longCount++
        else -> complexCount++
      }
    }
    val sentenceBuckets = listOf(
      SentenceBucket("Short", "< 10 words", shortCount),
      SentenceBucket("Medium", "10–20 words", mediumCount),
      SentenceBucket("Long", "21–35 words", longCount),
      SentenceBucket("Complex", "36+ words", complexCount),
    )

    // Token frequency, syllables, long words
    val frequencyMap = HashMap<String, Int>(words.size / 2 + 16)
    var totalSyllables = 0
    var totalWordChars = 0
    var longWordCount = 0
    var longestWord = ""

    for (token in words) {
      val lower = token.lowercase()
      frequencyMap[lower] = (frequencyMap[lower] ?: 0) + 1
      val letterOnly = token.filter { it.isLetter() }
      totalWordChars += letterOnly.length
      if (letterOnly.length >= 7) longWordCount++
      if (letterOnly.length > longestWord.length) longestWord = token
      totalSyllables += countSyllables(letterOnly)
    }

    val uniqueWordCount = frequencyMap.size
    val lexicalDiversityPercent = if (wordCount > 0) {
      (uniqueWordCount.toFloat() / wordCount.toFloat() * 100f).coerceIn(0f, 100f)
    } else 0f

    val avgWordLength = if (wordCount > 0) totalWordChars.toFloat() / wordCount.toFloat() else 0f
    val avgSentenceLength = if (sentenceCount > 0) wordCount.toFloat() / sentenceCount.toFloat() else 0f

    val safeReadingWpm = rules.readingWpm.coerceIn(80, 500)
    val safeSpeakingWpm = rules.speakingWpm.coerceIn(60, 300)
    val readingTimeSeconds = if (wordCount > 0) ceil(wordCount * 60.0 / safeReadingWpm).toInt() else 0
    val speakingTimeSeconds = if (wordCount > 0) ceil(wordCount * 60.0 / safeSpeakingWpm).toInt() else 0
    val estimatedPages = wordCount / 250f

    // Readability metrics
    val fleschEase = if (wordCount > 0 && sentenceCount > 0) {
      val asl = wordCount.toDouble() / sentenceCount.toDouble()
      val asw = totalSyllables.toDouble() / wordCount.toDouble()
      (206.835 - 1.015 * asl - 84.6 * asw).toFloat().coerceIn(0f, 100f)
    } else 0f

    val fleschGrade = if (wordCount > 0 && sentenceCount > 0) {
      val asl = wordCount.toDouble() / sentenceCount.toDouble()
      val asw = totalSyllables.toDouble() / wordCount.toDouble()
      (0.39 * asl + 11.8 * asw - 15.59).toFloat().coerceIn(0f, 20f)
    } else 0f

    val colemanLiau = if (wordCount > 0 && sentenceCount > 0) {
      val l = (totalWordChars.toDouble() / wordCount.toDouble()) * 100.0
      val s = (sentenceCount.toDouble() / wordCount.toDouble()) * 100.0
      (0.0588 * l - 0.296 * s - 15.8).toFloat().coerceIn(0f, 20f)
    } else 0f

    val readabilityLabel = when {
      wordCount < 10 -> "Add more text"
      fleschEase >= 80f -> "Very Easy"
      fleschEase >= 70f -> "Accessible"
      fleschEase >= 60f -> "Standard"
      fleschEase >= 50f -> "Fairly Complex"
      fleschEase >= 30f -> "Academic"
      else -> "Dense / Graduate"
    }

    val passiveIndicatorCount = PASSIVE_OR_FILLER_REGEX.findAll(scopedText).count()

    val sortedEntries = frequencyMap.entries
      .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })

    val topWordsAll = sortedEntries
      .take(15)
      .map { (w, c) ->
        WordFrequency(
          word = w,
          count = c,
          percentage = if (wordCount > 0) c.toFloat() / wordCount.toFloat() * 100f else 0f,
        )
      }

    val topWordsFiltered = sortedEntries
      .asSequence()
      .filter { (w, _) -> w.length > 2 && w !in STOP_WORDS && !w.all { it.isDigit() } }
      .take(15)
      .map { (w, c) ->
        WordFrequency(
          word = w,
          count = c,
          percentage = if (wordCount > 0) c.toFloat() / wordCount.toFloat() * 100f else 0f,
        )
      }
      .toList()

    return TextStatistics(
      wordCount = wordCount,
      rawWordCount = rawWordCount,
      referenceWordCount = referenceWordCount,
      citationCount = citationMatches,
      charCountWithSpaces = charCountWithSpaces,
      charCountWithoutSpaces = charCountWithoutSpaces,
      letterCount = letters,
      digitCount = digits,
      punctuationCount = punctuation,
      whitespaceCount = whitespace,
      sentenceCount = sentenceCount,
      paragraphCount = paragraphs,
      lineCount = lineCount,
      uniqueWordCount = uniqueWordCount,
      longWordCount = longWordCount,
      syllableCount = totalSyllables,
      lexicalDiversityPercent = lexicalDiversityPercent,
      averageWordLength = avgWordLength,
      averageSentenceLength = avgSentenceLength,
      readingTimeSeconds = readingTimeSeconds,
      speakingTimeSeconds = speakingTimeSeconds,
      estimatedPages = estimatedPages,
      fleschReadingEase = fleschEase,
      fleschKincaidGrade = fleschGrade,
      colemanLiauIndex = colemanLiau,
      readabilityLabel = readabilityLabel,
      dialogueWordCount = dialogueWordCount,
      dialoguePercent = dialoguePercent,
      passiveIndicatorCount = passiveIndicatorCount,
      sentenceBuckets = sentenceBuckets,
      topWordsAll = topWordsAll,
      topWordsFiltered = topWordsFiltered,
      longestWord = longestWord,
    )
  }

  private fun preprocessText(input: String, rules: CountingRules): String {
    var result = input
    if (rules.excludeUrls) {
      result = URL_REGEX.replace(result, " ")
    }
    if (rules.excludeMarkdownSyntax) {
      result = MD_LINK_REGEX.replace(result, "$1")
      result = MD_SYNTAX_REGEX.replace(result, "$1")
    }
    if (rules.excludeParentheticalCitations) {
      result = PARENTHETICAL_CITATION_REGEX.replace(result, " ")
    }
    return result
  }

  private fun extractTokens(input: String, rules: CountingRules): List<String> {
    val regex = if (rules.splitHyphenatedWords) WORD_SPLIT_HYPHEN_REGEX else WORD_KEEP_HYPHEN_REGEX
    return regex.findAll(input)
      .map { it.value }
      .filter { token ->
        if (rules.countNumbersAsWords) true else token.any { !it.isDigit() }
      }
      .toList()
  }

  internal fun countSyllables(rawWord: String): Int {
    val word = rawWord.lowercase().filter { it in 'a'..'z' }
    if (word.isEmpty()) return 0
    if (word.length <= 3) return 1

    var trimmed = word
      .replace(Regex("""(?:[^laeiouy]es|ed|[^laeiouy]e)$"""), "")
      .replace(Regex("""^y"""), "")
    if (trimmed.isEmpty()) trimmed = word

    val vowelGroups = Regex("""[aeiouy]{1,2}""").findAll(trimmed).count()
    return max(1, vowelGroups)
  }

  private fun defaultBuckets(): List<SentenceBucket> = listOf(
    SentenceBucket("Short", "< 10 words", 0),
    SentenceBucket("Medium", "10–20 words", 0),
    SentenceBucket("Long", "21–35 words", 0),
    SentenceBucket("Complex", "36+ words", 0),
  )

  fun formatDuration(seconds: Int): String {
    if (seconds <= 0) return "0s"
    val mins = seconds / 60
    val secs = seconds % 60
    return when {
      mins == 0 -> "${secs}s"
      mins < 60 && secs == 0 -> "${mins}m"
      mins < 60 -> "${mins}m ${secs}s"
      else -> {
        val hrs = mins / 60
        val remMins = mins % 60
        "${hrs}h ${remMins}m"
      }
    }
  }

  fun formatNumber(value: Int): String {
    return String.format("%,d", value)
  }

  fun formatDecimal(value: Float, decimals: Int = 1): String {
    val factor = if (decimals == 1) 10f else 100f
    val rounded = (value * factor).roundToInt() / factor
    return if (decimals == 1) String.format("%.1f", rounded) else String.format("%.2f", rounded)
  }
}
