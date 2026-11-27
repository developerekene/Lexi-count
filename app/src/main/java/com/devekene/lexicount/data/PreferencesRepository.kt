package com.devekene.lexicount.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.devekene.lexicount.domain.CountingRules
import com.devekene.lexicount.domain.EditorFontStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "lexicount_prefs")

data class UserPreferences(
  val countingRules: CountingRules = CountingRules(),
  val editorFontStyle: EditorFontStyle = EditorFontStyle.SERIF,
  val editorFontSizeSp: Float = 16.5f,
  val activeDocumentId: Long = -1L,
  val dailyWordTarget: Int = 1000,
)

class PreferencesRepository(private val context: Context) {

  private object Keys {
    val SPLIT_HYPHENATED = booleanPreferencesKey("split_hyphenated")
    val COUNT_NUMBERS = booleanPreferencesKey("count_numbers")
    val EXCLUDE_URLS = booleanPreferencesKey("exclude_urls")
    val EXCLUDE_MARKDOWN = booleanPreferencesKey("exclude_markdown")
    val EXCLUDE_REFERENCES = booleanPreferencesKey("exclude_references")
    val EXCLUDE_CITATIONS = booleanPreferencesKey("exclude_citations")
    val READING_WPM = intPreferencesKey("reading_wpm")
    val SPEAKING_WPM = intPreferencesKey("speaking_wpm")
    val EDITOR_FONT_STYLE = stringPreferencesKey("editor_font_style")
    val EDITOR_FONT_SIZE = floatPreferencesKey("editor_font_size")
    val ACTIVE_DOC_ID = longPreferencesKey("active_doc_id")
    val DAILY_WORD_TARGET = intPreferencesKey("daily_word_target")
  }

  val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
    UserPreferences(
      countingRules = CountingRules(
        splitHyphenatedWords = prefs[Keys.SPLIT_HYPHENATED] ?: false,
        countNumbersAsWords = prefs[Keys.COUNT_NUMBERS] ?: true,
        excludeUrls = prefs[Keys.EXCLUDE_URLS] ?: true,
        excludeMarkdownSyntax = prefs[Keys.EXCLUDE_MARKDOWN] ?: true,
        excludeReferencesSection = prefs[Keys.EXCLUDE_REFERENCES] ?: false,
        excludeParentheticalCitations = prefs[Keys.EXCLUDE_CITATIONS] ?: false,
        readingWpm = prefs[Keys.READING_WPM] ?: 225,
        speakingWpm = prefs[Keys.SPEAKING_WPM] ?: 130,
      ),
      editorFontStyle = EditorFontStyle.fromStorage(prefs[Keys.EDITOR_FONT_STYLE] ?: EditorFontStyle.SERIF.name),
      editorFontSizeSp = prefs[Keys.EDITOR_FONT_SIZE] ?: 16.5f,
      activeDocumentId = prefs[Keys.ACTIVE_DOC_ID] ?: -1L,
      dailyWordTarget = prefs[Keys.DAILY_WORD_TARGET] ?: 1000,
    )
  }

  suspend fun updateCountingRules(transform: (CountingRules) -> CountingRules) {
    context.dataStore.edit { prefs ->
      val current = CountingRules(
        splitHyphenatedWords = prefs[Keys.SPLIT_HYPHENATED] ?: false,
        countNumbersAsWords = prefs[Keys.COUNT_NUMBERS] ?: true,
        excludeUrls = prefs[Keys.EXCLUDE_URLS] ?: true,
        excludeMarkdownSyntax = prefs[Keys.EXCLUDE_MARKDOWN] ?: true,
        excludeReferencesSection = prefs[Keys.EXCLUDE_REFERENCES] ?: false,
        excludeParentheticalCitations = prefs[Keys.EXCLUDE_CITATIONS] ?: false,
        readingWpm = prefs[Keys.READING_WPM] ?: 225,
        speakingWpm = prefs[Keys.SPEAKING_WPM] ?: 130,
      )
      val next = transform(current)
      prefs[Keys.SPLIT_HYPHENATED] = next.splitHyphenatedWords
      prefs[Keys.COUNT_NUMBERS] = next.countNumbersAsWords
      prefs[Keys.EXCLUDE_URLS] = next.excludeUrls
      prefs[Keys.EXCLUDE_MARKDOWN] = next.excludeMarkdownSyntax
      prefs[Keys.EXCLUDE_REFERENCES] = next.excludeReferencesSection
      prefs[Keys.EXCLUDE_CITATIONS] = next.excludeParentheticalCitations
      prefs[Keys.READING_WPM] = next.readingWpm
      prefs[Keys.SPEAKING_WPM] = next.speakingWpm
    }
  }

  suspend fun setEditorFontStyle(style: EditorFontStyle) {
    context.dataStore.edit { it[Keys.EDITOR_FONT_STYLE] = style.name }
  }

  suspend fun setEditorFontSize(sizeSp: Float) {
    context.dataStore.edit { it[Keys.EDITOR_FONT_SIZE] = sizeSp.coerceIn(13f, 24f) }
  }

  suspend fun setActiveDocumentId(id: Long) {
    context.dataStore.edit { it[Keys.ACTIVE_DOC_ID] = id }
  }

  suspend fun setDailyWordTarget(target: Int) {
    context.dataStore.edit { it[Keys.DAILY_WORD_TARGET] = target.coerceIn(100, 20000) }
  }
}
