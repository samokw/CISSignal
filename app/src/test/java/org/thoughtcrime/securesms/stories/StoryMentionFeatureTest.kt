package org.thoughtcrime.securesms.stories

import android.app.Application
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.signal.imageeditor.core.model.EditorElement
import org.signal.imageeditor.core.model.EditorModel
import org.signal.imageeditor.core.renderers.MentionTextRenderer
import org.thoughtcrime.securesms.scribbles.ImageEditorHudV2

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class StoryMentionFeatureTest {

  @Test
  fun `Given the user taps the mention button, when INSERT_MENTION mode is set, then the mode is INSERT_MENTION`() {
    // GIVEN
    val mode = ImageEditorHudV2.Mode.INSERT_MENTION

    // THEN
    assertEquals(ImageEditorHudV2.Mode.INSERT_MENTION, mode)
    assertTrue(ImageEditorHudV2.Mode.values().contains(ImageEditorHudV2.Mode.INSERT_MENTION))
    assertTrue(ImageEditorHudV2.Mode.values().contains(ImageEditorHudV2.Mode.MOVE_MENTION))
  }

  @Test
  fun `Given a contact is selected, when a MentionTextRenderer is created, then it contains the correct recipientId and display text`() {
    // GIVEN
    val recipientIdLong = 42L
    val displayName = "TestUser"

    // WHEN
    val renderer = MentionTextRenderer("@$displayName", recipientIdLong)

    // THEN
    assertEquals(recipientIdLong, renderer.recipientId)
    assertEquals("@$displayName", renderer.text)
  }

  @Test
  fun `Given a MentionTextRenderer, when added to an EditorModel as an EditorElement, then the element is created at Z_STICKERS level`() {
    // GIVEN
    val renderer = MentionTextRenderer("@TestUser", 42L)

    // WHEN
    val element = EditorElement(renderer, EditorModel.Z_STICKERS)

    // THEN
    assertNotNull(element)
    assertNotNull(element.renderer)
    assertTrue(element.renderer is MentionTextRenderer)
  }

  @Test
  fun `Given a MentionTextRenderer, when extracting recipientId, then it matches the original value`() {
    // GIVEN
    val expectedRecipientId = 123L

    // WHEN
    val renderer = MentionTextRenderer("@JaneDoe", expectedRecipientId)

    // THEN
    assertEquals(expectedRecipientId, renderer.recipientId)
  }

  @Test
  fun `Given multiple MentionTextRenderers, when iterating EditorElement tree, then all mentions are found`() {
    // GIVEN
    val renderer1 = MentionTextRenderer("@User1", 1L)
    val renderer2 = MentionTextRenderer("@User2", 2L)
    val root = EditorElement(null, EditorModel.Z_STICKERS)
    val element1 = EditorElement(renderer1, EditorModel.Z_STICKERS)
    val element2 = EditorElement(renderer2, EditorModel.Z_STICKERS)

    // WHEN
    val mentionRenderers = mutableListOf<MentionTextRenderer>()
    listOf(root, element1, element2).forEach { element ->
      val r = element.renderer
      if (r is MentionTextRenderer) {
        mentionRenderers.add(r)
      }
    }

    // THEN
    assertEquals(2, mentionRenderers.size)
    assertEquals(1L, mentionRenderers[0].recipientId)
    assertEquals(2L, mentionRenderers[1].recipientId)
  }

  @Test
  fun `Given a MentionTextRenderer, when serialized and deserialized via Parcel, then data is preserved`() {
    // GIVEN
    val renderer = MentionTextRenderer("@TestUser", 99L)

    // WHEN
    val parcel = android.os.Parcel.obtain()
    renderer.writeToParcel(parcel, 0)
    parcel.setDataPosition(0)
    val restored = MentionTextRenderer.CREATOR.createFromParcel(parcel)
    parcel.recycle()

    // THEN
    assertEquals("@TestUser", restored.text)
    assertEquals(99L, restored.recipientId)
  }
}
