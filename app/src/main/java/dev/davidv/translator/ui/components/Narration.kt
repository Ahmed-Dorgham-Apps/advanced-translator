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

package dev.davidv.translator.ui.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

/**
 * Whether the user asked every control to explain itself. Provided once at the app root from the
 * settings, so a control deep in the tree does not have to thread the flag through every parameter.
 */
val LocalNarrationEnabled = compositionLocalOf { false }

/**
 * The same flag for code that is not a composable, such as the action buttons built outside a
 * settings scope. SettingsManager keeps it in step with the stored setting.
 */
object NarrationState {
  @Volatile var enabled: Boolean = false
}

/**
 * Speaks [text] through the active screen reader when this screen opens.
 *
 * It goes through announceForAccessibility rather than a second text-to-speech engine on purpose:
 * that way the explanation arrives in the same voice the user already hears, and it never talks
 * over the screen reader.
 */
@Composable
fun AnnounceOnOpen(
  enabled: Boolean,
  text: String,
) {
  val view = LocalView.current
  LaunchedEffect(enabled, text) {
    if (enabled && text.isNotBlank()) {
      view.announceForAccessibility(text)
    }
  }
}

/**
 * Adds the explanation of a control to what the screen reader reads for it, when narration is on.
 *
 * The label stays first so the user still hears what the control is called; the explanation follows.
 */
fun Modifier.narrated(
  label: String,
  explanation: String?,
  enabled: Boolean,
): Modifier =
  if (enabled && !explanation.isNullOrBlank()) {
    semantics(mergeDescendants = true) { contentDescription = "$label. $explanation" }
  } else {
    this
  }

/**
 * The modifier for a control that already announces its own state, such as a switch: the label and
 * the explanation become its description, and the control still reports whether it is on or off.
 */
@Composable
fun narratedControl(
  @StringRes labelRes: Int,
  @StringRes explanationRes: Int,
  enabled: Boolean,
): Modifier {
  val label = stringResource(labelRes)
  val explanation = stringResource(explanationRes)
  return if (enabled) {
    Modifier.semantics { contentDescription = "$label. $explanation" }
  } else {
    Modifier
  }
}
