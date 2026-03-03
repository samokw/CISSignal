package org.thoughtcrime.securesms.eventschedule

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import org.thoughtcrime.securesms.PassphraseRequiredActivity
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.conversation.mutiselect.forward.MultiselectForwardFragment
import org.thoughtcrime.securesms.conversation.mutiselect.forward.MultiselectForwardFragmentArgs
import org.thoughtcrime.securesms.sharing.MultiShareArgs
import org.thoughtcrime.securesms.util.DynamicNoActionBarTheme

class EventShareActivity : PassphraseRequiredActivity(), MultiselectForwardFragment.Callback {

  private val dynamicTheme = DynamicNoActionBarTheme()

  companion object {
    private const val EXTRA_TEXT = "event_text"

    fun createIntent(context: Context, eventText: String): Intent = Intent(
      context,
      EventShareActivity::class.java
    ).putExtra(EXTRA_TEXT, eventText)
  }

  override fun onPreCreate() {
    super.onPreCreate()
    dynamicTheme.onCreate(this)
  }

  override fun onCreate(savedInstanceState: Bundle?, ready: Boolean) {
    val eventText = intent.getStringExtra(EXTRA_TEXT) ?: run { finish(); return }

    setContentView(R.layout.share_activity_v2)

    if (savedInstanceState == null) {
      val multiShareArgs = MultiShareArgs.Builder()
        .withDraftText(eventText)
        .build()

      supportFragmentManager.beginTransaction()
        .replace(
          R.id.fragment_container,
          MultiselectForwardFragment.create(
            MultiselectForwardFragmentArgs(
              multiShareArgs = listOf(multiShareArgs),
              forceDisableAddMessage = true
            )
          )
        )
        .commitNow()
    }
  }

  override fun onResume() {
    super.onResume()
    dynamicTheme.onResume(this)
  }

  override fun setResult(bundle: Bundle) = finish()
  override fun getContainer(): ViewGroup = findViewById(R.id.container)
  override fun getDialogBackgroundColor(): Int = ContextCompat.getColor(this, R.color.signal_background_primary)
  override fun onFinishForwardAction() = finish()
  override fun exitFlow() = finish()
  override fun onSearchInputFocused() = Unit
}
