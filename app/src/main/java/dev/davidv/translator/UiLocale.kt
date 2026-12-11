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

package dev.davidv.translator

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * Applies the user's chosen interface language.
 *
 * The setting is read straight from SharedPreferences, not through SettingsManager, because
 * attachBaseContext runs before an Activity has anything else available. An empty tag means
 * "follow the system", in which case the context is returned untouched.
 */
object UiLocale {
  private const val PREFS = "app_settings"
  const val KEY = "ui_language"

  fun currentTag(context: Context): String =
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "") ?: ""

  fun wrap(base: Context): Context {
    val tag = currentTag(base)
    if (tag.isEmpty()) return base
    val locale = Locale.forLanguageTag(tag)
    if (locale.language.isEmpty()) return base
    val config = Configuration(base.resources.configuration)
    config.setLocale(locale)
    config.setLayoutDirection(locale)
    return base.createConfigurationContext(config)
  }
}
