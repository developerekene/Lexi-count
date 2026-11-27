package com.devekene.lexicount.domain

enum class ProjectCategory(val label: String, val shortLabel: String) {
  ACADEMIC("Academic Essay", "Academic"),
  CREATIVE("Creative Writing", "Creative"),
  NOTES("General Draft", "Draft");

  companion object {
    fun fromStorage(raw: String): ProjectCategory =
      entries.firstOrNull { it.name == raw } ?: ACADEMIC
  }
}

enum class EditorFontStyle(val label: String) {
  SERIF("Lora Serif"),
  SANS("Jakarta Sans"),
  MONO("JetBrains Mono");

  companion object {
    fun fromStorage(raw: String): EditorFontStyle =
      entries.firstOrNull { it.name == raw } ?: SERIF
  }
}

enum class ProjectSortOrder(val label: String) {
  RECENT("Recently Edited"),
  WORD_COUNT("Highest Word Count"),
  TITLE("Title A–Z"),
}

data class CountingRules(
  val splitHyphenatedWords: Boolean = false,
  val countNumbersAsWords: Boolean = true,
  val excludeUrls: Boolean = true,
  val excludeMarkdownSyntax: Boolean = true,
  val excludeReferencesSection: Boolean = false,
  val excludeParentheticalCitations: Boolean = false,
  val readingWpm: Int = 225,
  val speakingWpm: Int = 130,
)

data class WordFrequency(
  val word: String,
  val count: Int,
  val percentage: Float,
)

data class SentenceBucket(
  val label: String,
  val rangeLabel: String,
  val count: Int,
)

data class SelectionStatistics(
  val wordCount: Int = 0,
  val charCountWithSpaces: Int = 0,
  val charCountWithoutSpaces: Int = 0,
)

data class TextStatistics(
  val wordCount: Int = 0,
  val rawWordCount: Int = 0,
  val referenceWordCount: Int = 0,
  val citationCount: Int = 0,
  val charCountWithSpaces: Int = 0,
  val charCountWithoutSpaces: Int = 0,
  val letterCount: Int = 0,
  val digitCount: Int = 0,
  val punctuationCount: Int = 0,
  val whitespaceCount: Int = 0,
  val sentenceCount: Int = 0,
  val paragraphCount: Int = 0,
  val lineCount: Int = 0,
  val uniqueWordCount: Int = 0,
  val longWordCount: Int = 0,
  val syllableCount: Int = 0,
  val lexicalDiversityPercent: Float = 0f,
  val averageWordLength: Float = 0f,
  val averageSentenceLength: Float = 0f,
  val readingTimeSeconds: Int = 0,
  val speakingTimeSeconds: Int = 0,
  val estimatedPages: Float = 0f,
  val fleschReadingEase: Float = 0f,
  val fleschKincaidGrade: Float = 0f,
  val colemanLiauIndex: Float = 0f,
  val readabilityLabel: String = "Ready to analyze",
  val dialogueWordCount: Int = 0,
  val dialoguePercent: Float = 0f,
  val passiveIndicatorCount: Int = 0,
  val sentenceBuckets: List<SentenceBucket> = emptyList(),
  val topWordsAll: List<WordFrequency> = emptyList(),
  val topWordsFiltered: List<WordFrequency> = emptyList(),
  val longestWord: String = "",
)
