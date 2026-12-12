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

/**
 * Where the feedback form sends what the user writes.
 *
 * It is a Cloudflare Worker that turns the message into an issue in a private repository, so no
 * GitHub credential ever ships inside the app. Empty means the form reports a failure instead of
 * pretending to send, which is why this must be set before a build that includes the form.
 */
object FeedbackConfig {
  const val ENDPOINT: String = "https://advanced-translator-feedback.shamil-store.workers.dev"

  /** Where «مراسلة على واتساب» opens a chat. */
  const val SUPPORT_WHATSAPP_NUMBER: String = "201508172271"
}
