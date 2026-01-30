/*
 * Copyright 2026 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.whisper

import android.content.Context
import android.net.Uri
import android.util.Log
import java.io.File

class WhisperManager {

  companion object {
    private const val TAG = "WhisperManager"
  }


  fun voiceToTemp(context: Context, uri: Uri?): File? {
    uri ?: return null

    return try {
      val tempFile = File.createTempFile("voice_", ".m4a", context.cacheDir)

      context.contentResolver.openInputStream(uri)?.use { stream ->
        tempFile.outputStream().use { output ->
          stream.copyTo(output)
        }
      }

      Log.d(TAG, "voiceToTemp: $tempFile")
      Log.d(TAG, "temp created at ${tempFile.absolutePath}")

      tempFile
    } catch (e: Exception) {
      Log.e(TAG, "Error creating temp file", e)
      null
    }
  }
}
