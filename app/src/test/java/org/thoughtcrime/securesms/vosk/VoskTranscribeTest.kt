package org.thoughtcrime.securesms.vosk

import android.content.Context
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito.mock
import org.mockito.junit.MockitoJUnitRunner

@RunWith(MockitoJUnitRunner::class)
class VoskTranscribeTest {

    @Mock
    private lateinit var mockContext: Context

    private lateinit var voskTranscribe: VoskTranscribe

    @Before
    fun setUp() {
        voskTranscribe = createInstance()
    }

    private fun createInstance(): VoskTranscribe {
        // Uses Reflection to access the private constructor
        val constructor = VoskTranscribe::class.java.declaredConstructors[0]
        constructor.isAccessible = true
        return constructor.newInstance(mockContext) as VoskTranscribe
    }

    // Test to ensure the app handles transcription requests gracefully when the model isn't loaded
    @Test
    fun `transcribe should throw IllegalStateException if model is not loaded`() {
        val mockUri = mock(Uri::class.java)

        val exception = assertThrows(IllegalStateException::class.java) {
            voskTranscribe.transcribe(mockUri)
        }

        assertEquals("model not loaded.", exception.message)
    }

    // Test to ensure valid audio MIME types are correctly identified as transcribable
    @Test
    fun `isTranscribable should return true for audio types`() {
        assertTrue(voskTranscribe.isTranscribable("audio/mpeg"))
        assertTrue(voskTranscribe.isTranscribable("audio/aac"))
        assertTrue(voskTranscribe.isTranscribable("audio/wav"))
        assertTrue(voskTranscribe.isTranscribable("audio/mp4"))
    }

    // Test to ensure non-audio files (text, images, videos) are rejected
    @Test
    fun `isTranscribable should return false for non-audio types`() {
        assertFalse("Should not transcribe plain text", voskTranscribe.isTranscribable("text/plain"))
        assertFalse("Should not transcribe images", voskTranscribe.isTranscribable("image/jpeg"))
        assertFalse("Should not transcribe videos", voskTranscribe.isTranscribable("video/mp4"))
        assertFalse("Should not transcribe null types", voskTranscribe.isTranscribable(null))
    }
}