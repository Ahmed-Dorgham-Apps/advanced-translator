/*
 * Copyright (C) 2024 David V
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

package dev.davidv.translator.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.davidv.translator.R
import dev.davidv.translator.ui.components.AnnounceOnOpen
import dev.davidv.translator.ui.components.AppCard

/**
 * The one Help screen: three rows. The first opens the spoken guide, the second opens the report
 * form, and the third holds the three ways to reach us.
 *
 * Every row carries its explanation in the accessibility description, because this screen is the
 * voice guide: a screen reader reads the row and then what it does, without the user having to
 * open anything else.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpScreen(
  onBack: () -> Unit,
  onOpenGuide: () -> Unit,
  onOpenFeedback: (FeedbackKind) -> Unit,
  onWhatsApp: () -> Unit,
  whatsAppAvailable: Boolean = true,
) {
  var supportExpanded by remember { mutableStateOf(false) }

  AnnounceOnOpen(enabled = true, text = stringResource(R.string.narrate_screen_help))

  Scaffold(
    containerColor = MaterialTheme.colorScheme.surfaceContainer,
    topBar = {
      TopAppBar(
        title = { Text(stringResource(R.string.help_title)) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(
              painter = painterResource(id = R.drawable.arrow_back),
              contentDescription = stringResource(R.string.a11y_back),
            )
          }
        },
      )
    },
  ) { paddingValues ->
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .padding(paddingValues)
          .padding(horizontal = 16.dp)
          .verticalScroll(rememberScrollState()),
    ) {
      Spacer(modifier = Modifier.height(8.dp))

      AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
          HelpRow(
            labelRes = R.string.help_row_get_help,
            narrationRes = R.string.help_narr_get_help,
            iconRes = R.drawable.question,
            onClick = onOpenGuide,
          )
          HelpRow(
            labelRes = R.string.help_row_report,
            narrationRes = R.string.help_narr_report,
            iconRes = R.drawable.info,
            onClick = { onOpenFeedback(FeedbackKind.PROBLEM) },
          )
          HelpRow(
            labelRes = R.string.help_row_support,
            narrationRes = R.string.help_narr_support,
            iconRes = R.drawable.heart,
            expanded = supportExpanded,
            onClick = { supportExpanded = !supportExpanded },
          )
          if (supportExpanded) {
            Column(
              modifier = Modifier.padding(start = 24.dp, top = 4.dp, bottom = 4.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              if (whatsAppAvailable) {
                HelpRow(
                  labelRes = R.string.help_row_whatsapp,
                  narrationRes = R.string.help_narr_whatsapp,
                  iconRes = R.drawable.share,
                  onClick = onWhatsApp,
                )
              }
              HelpRow(
                labelRes = R.string.help_row_comment,
                narrationRes = R.string.help_narr_comment,
                iconRes = R.drawable.draft,
                onClick = { onOpenFeedback(FeedbackKind.COMMENT) },
              )
              HelpRow(
                labelRes = R.string.help_row_suggestion,
                narrationRes = R.string.help_narr_suggestion,
                iconRes = R.drawable.alt_route,
                onClick = { onOpenFeedback(FeedbackKind.SUGGESTION) },
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

@Composable
private fun HelpRow(
  labelRes: Int,
  narrationRes: Int,
  iconRes: Int,
  expanded: Boolean? = null,
  onClick: () -> Unit,
) {
  val label = stringResource(labelRes)
  val narration = stringResource(narrationRes)
  val spoken = if (expanded == null) "$label. $narration" else "$label. $narration"

  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .clickable(onClick = onClick)
        .semantics(mergeDescendants = true) { contentDescription = spoken }
        .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      painter = painterResource(id = iconRes),
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.size(24.dp),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.padding(start = 16.dp),
    )
  }
}
