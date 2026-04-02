# Changelog

All notable changes to CISSignal will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/).

---

## [v3.0.0] - 2026-04-02

### Added

#### Story Mentions *(merged to main: 2026-04-01 — `31c85b9`)*
- Added the ability to mention users in stories, with full UI integration. (`0c5b4a1`)
- Added UI tests for story mentions. (`247abc8`)

#### Event Filters *(merged to main: 2026-03-26 — `e5969a9`, updated 2026-04-01 — `92cc787`)*
- Added a filters bottom sheet for the events page supporting date filtering and sort options (name, date). (`e5a49d3`)
- Fixed small bug with sorting by name. (`f6437b4`)

#### Meeting Links *(merged to main: 2026-03-19 — `af8cbcb`, 2026-04-01 — `e96f0cf`)*
- Added meeting link support for events, including UI for creating and viewing links in event details. (`9a6210d`)
- Added UI tests for meeting links. (`c168f2a`)

#### Double-Tap Reactions *(merged to main: 2026-03-31 — `4e0a4c6`)*
- Added double-tap gesture to react to messages, with full UI implementation. (`bd95b56`)
- Added UI tests for double-tap reactions. (`61e8282`)

#### Event Notifications *(merged to main: 2026-03-31 — `464c173`)*
- Added push notification support for events, including database migration to store notification settings. (`f0d627e`)
- Added unit tests for event notifications. (`e330a72`)

#### Story Reactions *(merged to main: 2026-03-24 — `9209498`)*
- Added reaction support for stories. (`4464601`)

#### Performance Monitoring *(merged to main: 2026-03-11 — `98d4287`)*
- Integrated Firebase Performance Monitoring for activity tracking. (`791a97a`)

### CI / Tooling
- Added `analyze_logs.sh` script and a new `analyze` pipeline stage that parses build/lint/test logs and outputs a summary report. (`93aa261`, merged `3de4538`, iterated through `043eb94`)

---

## [v2.0.0] - 2026-03-05

### Added

#### Event Scheduling

- Added an Events page and icon, then integrated the event experience into the app navigation with `EventScheduleFragment`.
- Added event persistence with database table and migration support for event records.
- Added create/read/update/delete support for events, including adapter/layout resources and list rendering.

#### Camera Grid and Timer

- Added a camera grid overlay feature in the media send flow.
- Added base timer capture functionality and follow-up timer behavior improvements.

#### Event Sharing

- Added event sharing in chat flow, including dedicated activity/object handling and UI-level integration improvements.

### Changed

- Improved timer implementation quality by cleaning up setup logic and replacing countdown magic numbers with clearer constants.
- Refined event and event-sharing code comments and naming for better readability.
- Updated coverage report wiring to include additional class output locations used in this project build.

### Fixed

- Reverted accidental no-op commit (`"67"`) from the mainline by applying an explicit revert commit.
- Resolved multiple lint/style regressions (imports, trailing spaces, formatting) across feature and test files.
- Addressed several pipeline breakages introduced during CI/test iteration.

### Tests

- Added unit tests for camera grid and timer behavior.
- Added unit tests for event page behavior.
- Added unit tests for event sharing behavior.
- Added Espresso/UI tests for timer and event-sharing user flows.
- Added/updated broader UI test branch integration on main.

### CI / Tooling

- Added lint checks in merge request pipelines and strengthened lint enforcement.
- Added and iterated on CI test coverage reporting pipeline steps (JaCoCo + artifacts) on self-hosted runners.
- Updated build/test pipeline configuration for memory pressure issues by increasing Gradle/Kotlin daemon memory settings.
- Tuned pipeline behavior (including failure-policy adjustments) while stabilizing test and lint stages.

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

