package org.thoughtcrime.securesms.conversation;

import android.app.Application;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.MockitoAnnotations;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.lang.reflect.Field;

import org.thoughtcrime.securesms.conversation.mutiselect.MultiselectPart;
import org.thoughtcrime.securesms.conversation.ConversationMessage;
import org.thoughtcrime.securesms.conversation.mutiselect.MultiselectCollection;
import org.thoughtcrime.securesms.database.model.MessageRecord;
import org.thoughtcrime.securesms.database.model.MmsMessageRecord;
import org.thoughtcrime.securesms.mms.AudioSlide;
import org.thoughtcrime.securesms.mms.SlideDeck;
import org.thoughtcrime.securesms.recipients.Recipient;
import org.thoughtcrime.securesms.util.RemoteConfig;
import org.thoughtcrime.securesms.keyvalue.SignalStore;
import org.thoughtcrime.securesms.attachments.Attachment;

import java.util.Collections;
import java.util.Set;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class)
public class MenuStateTest {

    @Mock private Recipient mockRecipient;

    @Mock private MultiselectPart.Message mockMultiselectPart;
    @Mock private ConversationMessage mockConversationMessage;

    // The different messages to test
    @Mock private MmsMessageRecord mockVoiceMessageRecord;
    @Mock private MessageRecord mockTextMessageRecord;

    @Mock private SlideDeck mockSlideDeck;
    @Mock private AudioSlide mockAudioSlide;
    @Mock private Attachment mockAttachment;
    @Mock private Attachment mockVoiceAttachment; // Separate attachment for voice notes

    private MockedStatic<RemoteConfig> remoteConfigMock;
    private MockedStatic<SignalStore> signalStoreMock;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);

        // Prevent Database Crashes
        signalStoreMock = mockStatic(SignalStore.class);
        remoteConfigMock = mockStatic(RemoteConfig.class);
        remoteConfigMock.when(RemoteConfig::sendPinnedMessages).thenReturn(false);

        configureSafeMessage(mockVoiceMessageRecord);
        configureSafeMessage(mockTextMessageRecord);

        // Setting up attachment 
        lenient().when(mockAudioSlide.asAttachment()).thenReturn(mockAttachment);

        
        MultiselectCollection multiselectCollection = new MultiselectCollection.Single(mockMultiselectPart);
        when(mockMultiselectPart.getConversationMessage()).thenReturn(mockConversationMessage);
        when(mockConversationMessage.getMultiselectCollection()).thenReturn(multiselectCollection);
    }

    private void configureSafeMessage(MessageRecord record) {
        when(record.getBody()).thenReturn("");
        when(record.isInMemoryMessageRecord()).thenReturn(false);
        when(record.isPending()).thenReturn(false);
        when(record.isFailed()).thenReturn(false);
        when(record.isRemoteDelete()).thenReturn(false);
        when(record.isOutgoing()).thenReturn(true);
    }

    @After
    public void tearDown() {
        if (remoteConfigMock != null) remoteConfigMock.close();
        if (signalStoreMock != null) signalStoreMock.close();
    }

    //TEST CASE 1: Voice Message Should Show Transcribe
    @Test
    public void shouldShowTranscribe_WhenVoiceMessageSelected() {
        // Tell the part it holds a Voice Record
        when(mockMultiselectPart.getMessageRecord()).thenReturn(mockVoiceMessageRecord);

        // Configuring the mock to make it look like a real Voice Note
        when(mockVoiceMessageRecord.isMms()).thenReturn(true);          
        when(mockVoiceMessageRecord.getSlideDeck()).thenReturn(mockSlideDeck);
        when(mockSlideDeck.getAudioSlide()).thenReturn(mockAudioSlide); 
        when(mockAudioSlide.asAttachment()).thenReturn(mockVoiceAttachment); 

        // setting Voice Note to true to simulate a voice message
        try {
            Field voiceNoteField = mockVoiceAttachment.getClass().getSuperclass().getDeclaredField("voiceNote");
            voiceNoteField.setAccessible(true);
            voiceNoteField.set(mockVoiceAttachment, true);
        } catch (Exception e) {
            throw new RuntimeException("Failed to set voiceNote field", e);
        }

        // 3. Generate Menu State
        Set<MultiselectPart> selectedParts = Collections.singleton(mockMultiselectPart);
        MenuState menuState = MenuState.getMenuState(mockRecipient, selectedParts, false, false, true);

        // 4. Verify
        assertTrue("Transcribe button should be VISIBLE for voice notes", menuState.shouldShowTranscribeAction());
    }

    //TEST CASE 2: Text Message Should Hide Transcribe
    @Test
    public void shouldHideTranscribe_WhenTextMessageSelected() {
        //Tell the part it holds a Text Record
        when(mockMultiselectPart.getMessageRecord()).thenReturn(mockTextMessageRecord);

        //Making it a text message
        when(mockTextMessageRecord.isMms()).thenReturn(false); 

        //Selecting the menu state
        Set<MultiselectPart> selectedParts = Collections.singleton(mockMultiselectPart);
        MenuState menuState = MenuState.getMenuState(mockRecipient, selectedParts, false, false, true);

        assertFalse("Transcribe button should be HIDDEN for text messages", menuState.shouldShowTranscribeAction());
    }
}