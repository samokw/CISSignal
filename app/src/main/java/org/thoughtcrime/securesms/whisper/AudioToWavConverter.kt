/*
 * Copyright 2026 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.whisper

import android.content.Context
import android.net.Uri
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.ReturnCode
import org.signal.core.util.logging.Log
import org.thoughtcrime.securesms.mms.PartAuthority
import java.io.File

/**
 * Converts Signal's encrypted audio attachments to WAV format for Vosk.
 * 
 * Uses FFmpeg to convert audio to 16kHz mono WAV (required by Vosk).
 */
class AudioToWavConverter(private val context: Context) {

    companion object {
        private val TAG = Log.tag(AudioToWavConverter::class.java)
    }

    /**
     * Converts audio from Signal's encrypted attachment to a WAV file.
     * 
     * Steps:
     * 1. Decrypt Signal's encrypted audio to a temp file
     * 2. Use FFmpeg to convert to 16kHz mono WAV
     * 
     * @param uri The URI of the audio file
     * @return WAV file that Vosk can read
     */
    fun getDecryptedAudioFile(uri: Uri): File {
        // Step 1: Decrypt Signal's attachment to temp file
        val inputFile = File.createTempFile("input", ".aac", context.cacheDir)
        val outputFile = File.createTempFile("output", ".wav", context.cacheDir)
        
        Log.d(TAG, "Decrypting audio from URI: $uri")
        
        val inputStream = PartAuthority.getAttachmentStream(context, uri)
            ?: throw IllegalStateException("Could not open attachment: $uri")
        
        inputStream.use { input ->
            inputFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        
        Log.d(TAG, "Decrypted to: ${inputFile.absolutePath} (${inputFile.length()} bytes)")
        
        // Step 2: Convert to 16kHz mono WAV using FFmpeg
        val command = "-i ${inputFile.absolutePath} -ar 16000 -ac 1 -y ${outputFile.absolutePath}"
        Log.d(TAG, "Running FFmpeg: $command")
        
        val session = FFmpegKit.execute(command)
        
        // Clean up input file
        inputFile.delete()
        
        if (ReturnCode.isSuccess(session.returnCode)) {
            Log.d(TAG, "Converted to WAV: ${outputFile.absolutePath} (${outputFile.length()} bytes)")
            return outputFile
        } else {
            outputFile.delete()
            throw IllegalStateException("FFmpeg failed: ${session.failStackTrace}")
        }
    }
}