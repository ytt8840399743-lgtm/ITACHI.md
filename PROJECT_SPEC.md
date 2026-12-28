# ITACHI Android — Project Specification

## 1. Mission
Build **ITACHI**, an Android-native, voice-controlled, screen-aware personal AI assistant inspired by the interaction patterns of **OpenSky** (`saadkamal/opensky`), **Roamies** (`KenKaiii/Roamies`), and **OpenSkydive** (`Open-Dev-Society/OpenSkydive`).

This is a **native Kotlin + Jetpack Compose Android app**, not a web wrapper, desktop port, or ordinary chatbot.

## 2. Constraints
- **Spending goal:** INR 0. The app denies its own paid-action proposals, restricts provider model IDs, and has no paid-model fallback. It cannot inspect or control an external provider account's billing, tier, balance, or pricing.
- **Remote provider consent:** Remote routes are disabled by default and require explicit owner attestation. An attestation is not a billing lock; keep provider billing disabled and leave uncertain routes off.
- **No hardcoded secrets.**
- **No mock functionality:** Every control must connect to a real service, real database operation, or clearly report `UNCONFIGURED` / `PERMISSION_REQUIRED`.
- **Owner environment:** Minimal coding experience, working from an Android phone (Termux/AntiGem).

## 3. Core Capabilities
1. **Multilingual Voice Intelligence:** Natural conversation in English (`en-IN`), Hindi (`hi-IN`), and Hinglish, with pronunciation overrides and Gemini Live support where available on free tier.
2. **Multi-Provider AI Brain:** Primary provider **Google Gemini** with exact model allowlisting and owner opt-in, compatible fallback to Groq and OpenRouter's free-model router, plus a deterministic offline rule engine. Provider account billing is not app-verifiable. On-device LLM support is a later capability and is not implemented yet.
3. **Persistent Personal Memory:** Local Room/SQLite currently stores notes, tasks, chat history, and audit events. Approval records and full provenance/revision workflows are planned, not implemented in Phase 1.
4. **Screen Understanding & Visual Guidance:** `MediaProjection` capture (explicit user consent per session) and `AccessibilityService` UI-tree inspection, plus floating overlay guidance pointers/highlights.
5. **Android Action Execution:** Launch apps, read screen nodes, tap, scroll, type text, press back/home where Android permissions allow.
6. **Optical Sharingan-Inspired Interface:** Original vector/Compose Canvas animations representing assistant state (`IDLE`, `LISTENING`, `THINKING`, `SPEAKING`, `OBSERVING`, `WAITING_APPROVAL`, `STOPPED`).
7. **Contextual Intelligence & Reminders:** Local alarms/WorkManager reminders, task state machine, and permission-controlled autonomy (`observer`, `balanced`, `autonomous`).
8. **Safety & Privacy Controls:** Emergency stop (instant kill switch), action proposal & approval flow, audit logging, no silent destructive/external/paid actions.
9. **Cloud & Mobile Continuity:** Future optional sync/backup export/import (JSON encrypted backup, optional user-owned storage) without paid cloud lock-in.

## 4. Reference Repository Audit Summary (Phase 0)

| Repository | Platform & Language | License | Key Architecture / Capabilities Studied | Android Reuse Policy |
|---|---|---|---|---|
| [`saadkamal/opensky`](https://github.com/saadkamal/opensky) | macOS / Windows / Linux; Electron and JavaScript with native helpers per OS | **MIT** | The source guide identifies `main.js` as orchestration, with separate command and guard modules, provider/local model, voice/STT, screen capture, accessibility, pointing and workflow modules. Current product docs describe app launch, screen reading, clicks, scrolling, typing, provider selection, local models and Gemini Live. | Study interaction and guard patterns. MIT permits reuse with notice, but this app is clean-room Kotlin and carries over no desktop source. |
| [`KenKaiii/Roamies`](https://github.com/KenKaiii/Roamies) | macOS / Windows / Linux desktop; Tauri 2 shell (Rust), web UI and Node sidecar using `gg-*` agent packages | **AGPL-3.0**; third-party components retain their own terms | Current source describes floating companion UX, memory and reminders, ask-from-anywhere, provider and local-server choices, and desktop screen/app tools. It is not a docs/releases-only repository. | Study UX and architecture only; no Roamies source is copied into this app. |
| [`Open-Dev-Society/OpenSkydive`](https://github.com/Open-Dev-Society/OpenSkydive) | macOS 26+; native Swift / SwiftUI | **AGPL-3.0** | Current README describes a notch-resident assistant, speech and text requests, local deterministic commands, personal memory, screen reading and pointing/clicking/typing with permissions and tests. | Study UX and architecture only; no Swift source is copied into this app. |
| Local [`../itachi`](../itachi) | React / TypeScript / Vite web app / PWA | Local owner project | Domain contracts and app flow provide product-design context. The workspace contains no separate Windows ITACHI codebase. | Use only as a product reference. A separate Windows project can be audited if supplied here. |

Audit references: [Opensky product guide](https://github.com/saadkamal/opensky/blob/main/PRODUCT.md), [Opensky source map](https://github.com/saadkamal/opensky/blob/main/CONTRIBUTING.md), [Roamies README](https://github.com/KenKaiii/Roamies/blob/main/README.md), [Roamies third-party notices](https://github.com/KenKaiii/Roamies/blob/main/THIRD_PARTY_NOTICES.md), and [OpenSkydive README](https://github.com/Open-Dev-Society/OpenSkydive/blob/main/README.md). Rechecked 2026-12-26.

## 5. Out of Scope (v1)
- Bypassing Android OS security, root-only hacks, or silent accessibility enabling.
- Paid API tiers, auto-billing, or server-hosted multi-tenant cloud backends.
- Copying desktop binaries, Electron runtime, or SwiftUI code.
