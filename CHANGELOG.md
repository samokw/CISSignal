# Changelog

All notable changes to CISSignal will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/).

---

## [v1.0.0] - 2026-02-04

### Added

#### Audio Transcription Feature
- **Voice Message Transcription**: Users can now transcribe voice messages directly within the app
  - Added "Transcribe" option to the conversation message context menu for voice notes
  - Transcription text displays below the audio player in the conversation view
  - Transcriptions are stored in the database for quick access on subsequent views

- **Vosk Speech Recognition Integration**: Implemented offline speech-to-text using [Vosk](https://alphacephei.com/vosk/)
  - Added Vosk model files for English speech recognition (`app/src/main/assets/vosk/`)
  - Created `VoskTranscribe.kt` - singleton class that manages the Vosk speech recognition model
  - Created `AudioToWavConverter.kt` - utility class to convert Signal's encrypted audio to WAV format for processing
  - Model is loaded lazily on first transcription request to optimize app startup time

- **Database Updates**
  - Added new `transcription` column to the message database (`V300_AddTranscriptionColumn.kt`)
  - Migration support for existing databases prior to version 300

- **UI Components**
  - Updated `audio_view.xml` layout to include space for transcription text below voice messages
  - Added transcription-related strings to `strings.xml`
  - Integrated transcription display into `ConversationItem.java` and `ConversationFragment.kt`

### Changed

- **Menu State**: Updated `MenuState.java` to conditionally show the "Transcribe" option only for voice note messages
- **AudioView**: Enhanced `AudioView.java` to support displaying transcription text
- **ConversationViewModel**: Added transcription handling methods

### Fixed

- **CI/CD Pipeline**: Optimized GitLab CI memory settings to prevent Out of Memory (OOM) kills during builds

---

## How It Works

1. User long-presses on a voice message in a conversation
2. User selects "Transcribe" from the context menu
3. The app decrypts the audio file and converts it to WAV format
4. Vosk processes the audio and returns the transcribed text
5. The transcription is saved to the database and displayed below the audio player

---

## Technical Notes

- The Vosk model is approximately 40MB and is bundled with the app in the assets folder
- Transcription is performed entirely offline - no data is sent to external servers
- The model uses a sample rate of 16kHz for optimal recognition accuracy
- A singleton pattern is used to prevent loading the model multiple times

