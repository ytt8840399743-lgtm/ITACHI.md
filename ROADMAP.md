# ITACHI Android — Roadmap

| Phase | Name | Status |
|---|---|---|
| 0 | Research, source audit, Android architecture | Completed; project documentation is in the repository. |
| 1 | Functional AI brain, provider routing, memory | Implemented in source; Android CI has passed on the current `main` history. Live provider calls and physical-device behavior are not verified. |
| 2 | Android interface and optical animations | Existing native UI is in place. Final safety, provider, migration, test, and CI stabilization is in progress on `phase3/voice-intelligence`; completion depends on a successful workflow for the final commit. |
| 3 | Voice intelligence | Not started. Planned: foreground tap-to-speak `SpeechRecognizer`, runtime microphone permission, and `TextToSpeech`. No always-on wake word or paid real-time API. |
| 4 | Screen understanding and computer use | Planned; requires explicit Android system permissions and a separate safety review. The floating overlay belongs here, not in Phase 2. |
| 5 | Memory and integrations | Planned. |
| 6 | Proactive and autonomous intelligence | Planned. |
| 7 | Cloud and mobile continuity | Planned; no paid backend. |
| 8 | Testing, optimization, and final APK | Planned after feature phases. |

## Phase 2 exit evidence

Phase 2 is complete only after `testDebugUnitTest` and `assembleDebug` pass in GitHub Actions on the final branch commit, and the APK artifact is present. This report does not claim completion until those checks have run.

## Phase 3 boundaries

Do not start voice implementation until the Phase 2 exit evidence is recorded. Speech recognition and TTS must remain user-initiated, foreground-only, and optional; text chat must continue to work without microphone permission. Hindi and English voice availability depends on the Android speech services installed on the device.
