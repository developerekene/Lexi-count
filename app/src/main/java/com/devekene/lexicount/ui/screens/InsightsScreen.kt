package com.devekene.lexicount.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devekene.lexicount.domain.ProjectCategory
import com.devekene.lexicount.domain.TextAnalyzer
import com.devekene.lexicount.ui.LexiUiState
import com.devekene.lexicount.ui.components.GoalProgressBar
import com.devekene.lexicount.ui.components.ReadabilityGauge
import com.devekene.lexicount.ui.components.SentencePacingChart
import com.devekene.lexicount.ui.components.WeeklyActivityChart
import com.devekene.lexicount.ui.theme.TabularCounterStyle

@Composable
fun InsightsScreen(
  state: LexiUiState,
  onOpenExport: () -> Unit,
  onOpenRules: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val stats = state.statistics
  val activeDoc = state.activeDocument
  val category = ProjectCategory.fromStorage(activeDoc?.category ?: ProjectCategory.ACADEMIC.name)
  var hideStopWords by remember { mutableStateOf(true) }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 820.dp),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Header
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Text Insights", style = MaterialTheme.typography.headlineMedium)
            Text(
              text = "${state.editorTitle.ifBlank { "Untitled Draft" }} · ${category.label}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Row {
            IconButton(onClick = onOpenRules, modifier = Modifier.testTag("insights_rules_btn")) {
              Icon(Icons.Outlined.Tune, contentDescription = "Counting rules")
            }
            FilledTonalButton(
              onClick = onOpenExport,
              modifier = Modifier.testTag("insights_export_btn"),
            ) {
              Icon(Icons.Outlined.IosShare, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Export")
            }
          }
        }
      }

      // 7-Day Daily Writing Activity & Streak
      item {
        InsightCard(
          title = "Daily Writing Momentum",
          trailing = {
            Surface(
              color = MaterialTheme.colorScheme.tertiaryContainer,
              shape = RoundedCornerShape(999.dp),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  Icons.Outlined.LocalFireDepartment,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onTertiaryContainer,
                  modifier = Modifier.size(15.dp),
                )
                Text(
                  text = "${state.currentStreakDays}d streak",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
              }
            }
          },
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
          ) {
            Column {
              Text(
                text = "${TextAnalyzer.formatNumber(state.todayWordsWritten)} words today",
                style = TabularCounterStyle.copy(fontSize = 20.sp),
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = "Daily target: ${TextAnalyzer.formatNumber(state.preferences.dailyWordTarget)} words",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Spacer(Modifier.height(10.dp))
          GoalProgressBar(
            current = state.todayWordsWritten,
            goal = state.preferences.dailyWordTarget,
          )
          Spacer(Modifier.height(16.dp))
          WeeklyActivityChart(
            points = state.weeklyActivity,
            dailyTarget = state.preferences.dailyWordTarget,
          )
        }
      }

      // Readability & Academic Indices
      item {
        InsightCard(
          title = "Readability & Complexity",
          trailing = {
            Icon(
              Icons.Outlined.MenuBook,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
          },
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            ReadabilityGauge(
              score = stats.fleschReadingEase,
              label = stats.readabilityLabel,
            )
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              MetricLine("Flesch-Kincaid Grade", "Grade ${TextAnalyzer.formatDecimal(stats.fleschKincaidGrade)}")
              MetricLine("Coleman-Liau Index", "Grade ${TextAnalyzer.formatDecimal(stats.colemanLiauIndex)}")
              MetricLine("Lexical Diversity", "${TextAnalyzer.formatDecimal(stats.lexicalDiversityPercent)}%")
              MetricLine("Avg Sentence", "${TextAnalyzer.formatDecimal(stats.averageSentenceLength)} w")
              MetricLine("Avg Word", "${TextAnalyzer.formatDecimal(stats.averageWordLength)} ch")
            }
          }
        }
      }

      // Sentence Pacing & Style Lens (Academic + Creative)
      item {
        InsightCard(
          title = "Sentence Rhythm & Style",
          trailing = {
            Icon(
              Icons.Outlined.AutoGraph,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
          },
        ) {
          SentencePacingChart(buckets = stats.sentenceBuckets)
          Spacer(Modifier.height(14.dp))
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          Spacer(Modifier.height(12.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            MiniHighlightTile(
              label = "Dialogue",
              value = "${TextAnalyzer.formatNumber(stats.dialogueWordCount)} w (${stats.dialoguePercent.toInt()}%)",
              modifier = Modifier.weight(1f),
            )
            MiniHighlightTile(
              label = "Est. Pages",
              value = "${TextAnalyzer.formatDecimal(stats.estimatedPages)} pg",
              modifier = Modifier.weight(1f),
            )
          }
          Spacer(Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            MiniHighlightTile(
              label = "In-Text Citations",
              value = TextAnalyzer.formatNumber(stats.citationCount),
              modifier = Modifier.weight(1f),
            )
            MiniHighlightTile(
              label = "Passive / Fillers",
              value = TextAnalyzer.formatNumber(stats.passiveIndicatorCount),
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      // Top Keywords & Word Frequency
      item {
        val keywords = if (hideStopWords) stats.topWordsFiltered else stats.topWordsAll
        val peakCount = (keywords.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)

        InsightCard(
          title = "Word Frequency",
          trailing = {
            FilterChip(
              selected = hideStopWords,
              onClick = { hideStopWords = !hideStopWords },
              label = { Text(if (hideStopWords) "Key Terms" else "All Words") },
            )
          },
        ) {
          if (keywords.isEmpty()) {
            Text(
              text = "Start writing to discover your most frequent terms and catch overused words.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              keywords.take(10).forEach { wf ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = wf.word,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Medium,
                    )
                    Text(
                      text = "${wf.count} (${TextAnalyzer.formatDecimal(wf.percentage)}%)",
                      style = TabularCounterStyle.copy(fontSize = 12.sp),
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  LinearProgressIndicator(
                    progress = { (wf.count.toFloat() / peakCount.toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(6.dp)
                      .clip(RoundedCornerShape(3.dp)),
                  )
                }
              }
            }
          }
        }
      }

      // Complete Character & Structural Breakdown Matrix
      item {
        InsightCard(title = "Character & Structure Breakdown") {
          val rows = listOf(
            "Counted Words" to TextAnalyzer.formatNumber(stats.wordCount),
            "Total Raw Words" to TextAnalyzer.formatNumber(stats.rawWordCount),
            "Reference Words" to TextAnalyzer.formatNumber(stats.referenceWordCount),
            "Unique Words" to TextAnalyzer.formatNumber(stats.uniqueWordCount),
            "Long Words (7+)" to TextAnalyzer.formatNumber(stats.longWordCount),
            "Syllables" to TextAnalyzer.formatNumber(stats.syllableCount),
            "Chars (With Spaces)" to TextAnalyzer.formatNumber(stats.charCountWithSpaces),
            "Chars (No Spaces)" to TextAnalyzer.formatNumber(stats.charCountWithoutSpaces),
            "Letters" to TextAnalyzer.formatNumber(stats.letterCount),
            "Digits" to TextAnalyzer.formatNumber(stats.digitCount),
            "Punctuation" to TextAnalyzer.formatNumber(stats.punctuationCount),
            "Whitespace" to TextAnalyzer.formatNumber(stats.whitespaceCount),
            "Sentences" to TextAnalyzer.formatNumber(stats.sentenceCount),
            "Paragraphs" to TextAnalyzer.formatNumber(stats.paragraphCount),
            "Lines" to TextAnalyzer.formatNumber(stats.lineCount),
            "Reading Time" to TextAnalyzer.formatDuration(stats.readingTimeSeconds),
            "Speaking Time" to TextAnalyzer.formatDuration(stats.speakingTimeSeconds),
            "Longest Word" to stats.longestWord.ifBlank { "—" },
          )

          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.chunked(2).forEach { pair ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                pair.forEach { (label, valStr) ->
                  MiniHighlightTile(
                    label = label,
                    value = valStr,
                    modifier = Modifier.weight(1f),
                  )
                }
                if (pair.size == 1) {
                  Spacer(Modifier.weight(1f))
                }
              }
            }
          }
        }
      }

      item { Spacer(Modifier.height(12.dp)) }
    }
  }
}

@Composable
private fun InsightCard(
  title: String,
  trailing: (@Composable () -> Unit)? = null,
  content: @Composable () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    shape = MaterialTheme.shapes.large,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        if (trailing != null) trailing()
      }
      Spacer(Modifier.height(14.dp))
      content()
    }
  }
}

@Composable
private fun MetricLine(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = TabularCounterStyle.copy(fontSize = 13.sp),
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
private fun MiniHighlightTile(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    shape = MaterialTheme.shapes.small,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(Modifier.height(2.dp))
      Text(
        text = value,
        style = TabularCounterStyle.copy(fontSize = 15.sp),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
