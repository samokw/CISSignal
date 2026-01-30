/*
 * Copyright 2026 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.whisper

import android.content.Context
import android.net.Uri
import io.reactivex.rxjava3.core.Single
import org.signal.core.util.concurrent.SignalExecutors
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.io.FileNotFoundException
import java.nio.channels.FileChannel

class WhisperManager (private val context: Context){
  private var interpreter: Interpreter? = null
  var isModelLoaded: Boolean = false
    private set
  fun transcribe(uri: Uri): Single<String> {return Single.just("test")
  }

  fun loadModel() {
    val fd = try {
      context.assets.openFd("whisper/whisper-tiny.en.tflite")
    } catch (e: FileNotFoundException) {
      throw FileNotFoundException("Model asset not found")
    }

    val buffer = fd.use { afd ->
      afd.createInputStream().use { input ->
        val channel = input.channel
        channel.map(FileChannel.MapMode.READ_ONLY, afd.startOffset, afd.length)
      }
    }

    interpreter = Interpreter(buffer)
    isModelLoaded = true

  }

}