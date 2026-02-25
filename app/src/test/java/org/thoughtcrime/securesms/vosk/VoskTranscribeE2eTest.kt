package org.thoughtcrime.securesms.vosk

import android.content.Context
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito.doReturn
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockConstruction
import org.mockito.Mockito.spy
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.mockito.junit.MockitoJUnitRunner
import org.vosk.Model
import java.io.File

@RunWith(MockitoJUnitRunner::class)
class VoskTranscribeE2eTest {

  @Mock private lateinit var mockContext: Context

  private lateinit var voskTranscribe: VoskTranscribe

  @Before
  fun setUp() {
    voskTranscribe = createInstanceViaReflection(mockContext)
  }

  @Test
  fun `transcribe e2e returns parsed text and deletes temp wav`() {
    // Using a temp wav file for these tests
    val tempWav = File.createTempFile("e2e", ".wav").apply {
      writeBytes(ByteArray(9000) { 1 })
      deleteOnExit()
    }

    // Mock model for null check
    val mockModel = mock(Model::class.java)
    setPrivateField(voskTranscribe, "model", mockModel)

    val mockUri = mock(Uri::class.java)

    // Use voskTranscribe to give transcribeAudioFile the proper file
    val spyTranscribe = spy(voskTranscribe)
    doReturn("hello test message").`when`(spyTranscribe).transcribeAudioFile(tempWav)

    // Mock AudioToWavConverter
    val mockedConstruction = mockConstruction(
      AudioToWavConverter::class.java
    ) { mockConverter, _ ->
      `when`(mockConverter.getDecryptedAudioFile(mockUri)).thenReturn(tempWav)
    }

    mockedConstruction.use {
      val result = spyTranscribe.transcribe(mockUri)

      assertEquals("hello test message", result)

      // Make sure transcribeAudioFile was called with the temp wav
      verify(spyTranscribe).transcribeAudioFile(tempWav)

      // Temp file should be deleted by transcribe(uri)
      assertFalse("Expected temp wav to be deleted after transcription", tempWav.exists())

      // Verify converter was actually constructed and used
      val constructed = mockedConstruction.constructed()
      assertEquals(1, constructed.size)
      verify(constructed[0]).getDecryptedAudioFile(mockUri)
    }
  }

  @Test
  fun `transcribe throws if model not loaded and does not invoke converter`() {
    // Make sure model has not been loaded
    setPrivateField(voskTranscribe, "model", null)

    val mockedConstruction = mockConstruction(AudioToWavConverter::class.java)

    mockedConstruction.use {
      val mockUri = mock(Uri::class.java)
      val ex = assertThrows(IllegalStateException::class.java) {
        voskTranscribe.transcribe(mockUri)
      }

      assertEquals("model not loaded.", ex.message)
      assertEquals(0, mockedConstruction.constructed().size)
    }
  }

  // ---- helpers ----

  private fun createInstanceViaReflection(ctx: Context): VoskTranscribe {
    val transcribe = VoskTranscribe::class.java.declaredConstructors[0]
    transcribe.isAccessible = true
    return transcribe.newInstance(ctx) as VoskTranscribe
  }

  private fun setPrivateField(target: Any, fieldName: String, value: Any?) {
    val field = target.javaClass.getDeclaredField(fieldName)
    field.isAccessible = true
    field.set(target, value)
  }
}
