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

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.davidv.translator.FeedbackConfig
import dev.davidv.translator.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

enum class FeedbackKind { PROBLEM, COMMENT, SUGGESTION }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedbackScreen(
  kind: FeedbackKind,
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var text by remember { mutableStateOf("") }
  var busy by remember { mutableStateOf(false) }
  var result by remember { mutableStateOf<Int?>(null) }

  val titleRes =
    when (kind) {
      FeedbackKind.PROBLEM -> R.string.feedback_title_problem
      FeedbackKind.COMMENT -> R.string.feedback_title_comment
      FeedbackKind.SUGGESTION -> R.string.feedback_title_suggestion
    }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.surfaceContainer,
    topBar = {
      TopAppBar(
        title = { Text(stringResource(titleRes)) },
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
      modifier = Modifier.fillMaxSize().padding(paddingValues).padding(horizontal = 16.dp),
    ) {
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = stringResource(R.string.feedback_attached),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(12.dp))
      OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        modifier =
          Modifier
            .fillMaxWidth()
            .height(200.dp)
            .semantics { contentDescription = context.getString(R.string.a11y_feedback_field) },
        label = { Text(stringResource(R.string.feedback_hint)) },
      )
      Spacer(modifier = Modifier.height(16.dp))
      Button(
        enabled = !busy,
        onClick = {
          if (text.isBlank()) {
            result = 0
            return@Button
          }
          busy = true
          result = null
          scope.launch {
            val code =
              withContext(Dispatchers.IO) {
                sendFeedback(context, kind, text)
              }
            busy = false
            result = code
          }
        },
      ) {
        Text(stringResource(if (busy) R.string.feedback_sending else R.string.feedback_send))
      }
      Spacer(modifier = Modifier.height(16.dp))
      when (result) {
        0 -> StatusText(stringResource(R.string.feedback_empty))
        1 -> StatusText(stringResource(R.string.feedback_sent))
        2 -> StatusText(stringResource(R.string.feedback_offline))
        3 -> StatusText(stringResource(R.string.feedback_failed))
      }
    }
  }
}

@Composable
private fun StatusText(text: String) {
  Text(
    text = text,
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurface,
    modifier = Modifier.semantics { contentDescription = text },
  )
}

/** Returns 1 sent, 2 offline, 3 failed. */
private fun sendFeedback(
  context: Context,
  kind: FeedbackKind,
  message: String,
): Int {
  if (!isOnline(context)) return 2
  val endpoint = FeedbackConfig.ENDPOINT
  if (endpoint.isEmpty()) return 3
  val packageInfo =
    runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
  val payload =
    JSONObject()
      .put("kind", kind.name.lowercase(Locale.ROOT))
      .put("message", message)
      .put("appVersion", packageInfo?.versionName ?: "unknown")
      .put("versionCode", packageInfo?.let { if (Build.VERSION.SDK_INT >= 28) it.longVersionCode else it.versionCode.toLong() } ?: 0L)
      .put("device", "${Build.MANUFACTURER} ${Build.MODEL}")
      .put("android", "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
      .put("appLanguage", Locale.getDefault().toLanguageTag())

  return runCatching {
      val connection = URL(endpoint).openConnection() as HttpURLConnection
      connection.requestMethod = "POST"
      connection.connectTimeout = 15000
      connection.readTimeout = 15000
      connection.doOutput = true
      connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
      connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
      val code = connection.responseCode
      connection.disconnect()
      if (code in 200..299) 1 else 3
    }
    .getOrElse { 3 }
}

private fun isOnline(context: Context): Boolean {
  val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
  val network = manager.activeNetwork ?: return false
  val caps = manager.getNetworkCapabilities(network) ?: return false
  return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}
