/*
 * Copyright 2026 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.whisper

import android.content.Context
import android.net.Uri
import androidx.annotation.WorkerThread
import org.json.JSONObject
import org.signal.core.util.logging.Log
import org.vosk.Model
import org.vosk.Recognizer
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

class VoskTranscribe(private val context: Context) {

  companion object {
    private val TAG = Log.tag(VoskTranscribe::class.java)
    private const val MODEL_NAME = "vosk"
    private const val SAMPLE_RATE = 16000f
  }

  private var model: Model? = null
  private var recognizer: Recognizer? = null

  val isModelLoaded: Boolean
    get() = model != null


  fun loadModel() {
    if (model != null) {
      Log.d(TAG, "Model already loaded")
      return
    }

    Log.d(TAG, "Loading Vosk model")

    // Check if model exists in cache
    val modelDir = File(context.filesDir, MODEL_NAME)

    if (!modelDir.exists()) {
      Log.d(TAG, "Get model from assets")
      extractModelFromAssets(modelDir)
    }

    // Load the model from the assets folder
    model = Model(modelDir.absolutePath)
    recognizer = Recognizer(model, SAMPLE_RATE)

    Log.d(TAG, "Vosk model loaded successfully")
  }




  fun transcribe(uri: Uri): String {
    if (model == null) {
      throw IllegalStateException("model not loaded.")
    }

    Log.d(TAG, "starting transcription for URI: $uri")

    // Convert audio to wav
    val converter = AudioToWavConverter(context)
    val wavAudio = converter.convert(uri)

    Log.d(TAG, "Audio converted to ${wavAudio.size} samples")

    return transcribeAudio(wavAudio)
  }


  fun transcribeAudio(audioSamples: FloatArray): String {
    if (recognizer == null) {
      throw IllegalStateException("Model not loaded")
    }

    // we need to convert this audio into short because vosk doesn't take in floats, just
    //16 bit ints
    val shortSamples = ShortArray(audioSamples.size) { i ->
      (audioSamples[i] * Short.MAX_VALUE).toInt().coerceIn(
        Short.MIN_VALUE.toInt(),
        Short.MAX_VALUE.toInt()
      ).toShort()
    }

    // Feed audio to recognizer
    recognizer?.acceptWaveForm(shortSamples, shortSamples.size)

    // Get final result
    val resultJson = recognizer?.finalResult ?: "{}"

    Log.d(TAG, "Vosk result: $resultJson")

    // Parse json to get text
    val json = JSONObject(resultJson)
    val transcription = json.optString("text", "")

    // Reset recognizer for next use
    recognizer?.reset()

    Log.d(TAG, "transcription: $transcription")

    return transcription
  }

  //this is called when transcription is done and returned
  fun release() {
    recognizer?.close()
    recognizer = null
    model?.close()
    model = null
    Log.d(TAG, "Release complete")
  }


  private fun extractModelFromAssets(targetDir: File) {
    targetDir.mkdirs()

    val assetManager = context.assets
    val modelPath = MODEL_NAME


    copyAssetFolder(assetManager, modelPath, targetDir)
  }

  private fun copyAssetFolder(
    assetManager: android.content.res.AssetManager,
    assetPath: String,
    targetDir: File
  ) {
    val files = assetManager.list(assetPath) ?: emptyArray()

    if (files.isEmpty()) {
      //if file, copy
      copyAssetFile(assetManager, assetPath, targetDir)
    } else {
      // if folder, recurse
      for (file in files) {
        val subPath = if (assetPath.isEmpty()) file else "$assetPath/$file"
        val subTarget = File(targetDir, file)
        copyAssetFolder(assetManager, subPath, subTarget)
      }
    }
  }

  private fun copyAssetFile(
    assetManager: android.content.res.AssetManager,
    assetPath: String,
    targetDir: File
  ) {
    targetDir.parentFile?.mkdirs()

    assetManager.open(assetPath).use { input ->
      FileOutputStream(targetDir).use { output ->
        input.copyTo(output)
      }
    }
  }
}