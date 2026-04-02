package org.thoughtcrime.securesms.scribbles

import android.content.Context
import android.content.Intent
import android.os.Bundle
import org.thoughtcrime.securesms.ContactSelectionActivity
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.contacts.ContactSelectionDisplayMode
import org.thoughtcrime.securesms.contacts.paged.ChatType
import org.thoughtcrime.securesms.contacts.selection.ContactSelectionArguments
import org.thoughtcrime.securesms.recipients.Recipient
import org.thoughtcrime.securesms.recipients.RecipientId
import java.util.Optional
import java.util.function.Consumer

/**
 * Simple contact picker that returns a single selected recipient for story mentions.
 */
class StoryMentionContactPickerActivity : ContactSelectionActivity() {

  companion object {
    const val EXTRA_RECIPIENT_ID = "recipient_id"
    const val EXTRA_DISPLAY_NAME = "display_name"

    fun createIntent(context: Context): Intent {
      return Intent(context, StoryMentionContactPickerActivity::class.java).apply {
        putExtra(
          ContactSelectionArguments.DISPLAY_MODE,
          ContactSelectionDisplayMode.FLAG_PUSH or ContactSelectionDisplayMode.FLAG_SELF
        )
      }
    }
  }

  override fun onCreate(icicle: Bundle?, ready: Boolean) {
    super.onCreate(icicle, ready)
    toolbar?.setTitle(R.string.StoryMentionContactPickerActivity__mention_someone)
    toolbar?.setNavigationOnClickListener { finish() }
  }

  override fun onBeforeContactSelected(
    isFromUnknownSearchKey: Boolean,
    recipientId: Optional<RecipientId>,
    number: String?,
    chatType: Optional<ChatType>,
    callback: Consumer<Boolean>
  ) {
    if (recipientId.isPresent) {
      val resolved = Recipient.resolved(recipientId.get())
      val intent = Intent().apply {
        putExtra(EXTRA_RECIPIENT_ID, recipientId.get())
        putExtra(EXTRA_DISPLAY_NAME, resolved.getDisplayName(this@StoryMentionContactPickerActivity))
      }
      setResult(RESULT_OK, intent)
      finish()
    }
    callback.accept(false)
  }

  override fun onSelectionChanged() = Unit
}
