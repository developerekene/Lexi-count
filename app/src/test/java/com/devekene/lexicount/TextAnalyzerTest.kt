package com.devekene.lexicount

import com.devekene.lexicount.domain.CountingRules
import com.devekene.lexicount.domain.TextAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextAnalyzerTest {

  @Test
  fun analyze_countsWordsAndCharactersAccurately() {
    val text = "Hello world!\nThis is a well-known test."
    val statsKeepHyphen = TextAnalyzer.analyze(text, CountingRules(splitHyphenatedWords = false))
    assertEquals(7, statsKeepHyphen.wordCount)
    assertEquals(text.length, statsKeepHyphen.charCountWithSpaces)
    assertEquals(text.count { !it.isWhitespace() }, statsKeepHyphen.charCountWithoutSpaces)
    assertEquals(2, statsKeepHyphen.sentenceCount)
    assertEquals(2, statsKeepHyphen.lineCount)

    val statsSplitHyphen = TextAnalyzer.analyze(text, CountingRules(splitHyphenatedWords = true))
    assertEquals(8, statsSplitHyphen.wordCount)
  }

  @Test
  fun analyze_excludesAcademicReferencesAndCitationsWhenEnabled() {
    val essay = """
      Urban ecosystems improve resilience (Smith, 2024). Prior studies confirm this [1, 2].

      References
      Smith, J. (2024). Resilient Cities. Academic Press.
    """.trimIndent()

    val rawStats = TextAnalyzer.analyze(
      essay,
      CountingRules(excludeReferencesSection = false, excludeParentheticalCitations = false),
    )
    val bodyOnlyStats = TextAnalyzer.analyze(
      essay,
      CountingRules(excludeReferencesSection = true, excludeParentheticalCitations = true),
    )

    assertEquals(2, rawStats.citationCount)
    assertTrue(rawStats.referenceWordCount > 0)
    assertEquals(8, bodyOnlyStats.wordCount)
    assertTrue(rawStats.wordCount > bodyOnlyStats.wordCount)
  }

  @Test
  fun analyze_countsCreativeDialogueWords() {
    val story = """
      Rain tapped the glass. "Where did everyone go?" Maya whispered. She checked the hallway.
    """.trimIndent()

    val stats = TextAnalyzer.analyze(story, CountingRules())
    assertEquals(4, stats.dialogueWordCount)
    assertTrue(stats.dialoguePercent > 20f)
  }

  @Test
  fun analyzeSelection_returnsExactSelectedCounts() {
    val sel = TextAnalyzer.analyzeSelection("Three short words", CountingRules())
    assertEquals(3, sel.wordCount)
    assertEquals(17, sel.charCountWithSpaces)
    assertEquals(15, sel.charCountWithoutSpaces)
  }
}
