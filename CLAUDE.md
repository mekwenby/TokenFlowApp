# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project overview

一念通流 (TokenFlow) is a native Android AI client built with Kotlin, Jetpack Compose, Room, and OkHttp. It is a BYOK client: users configure providers, Base URLs, API keys, and optional custom auth headers, and requests go directly from the app to the configured endpoint. This repository contains only the Android app — there is no runtime dependency on the TokenFlow Go server or PWA.

- Application ID / namespace: `xyz.mek030399.tokenflow`; debug application ID: `xyz.mek030399.tokenflow.debug`
- Single Gradle module `:app`; root project `TokenFlowApp`; Kotlin, Compose Material 3, Room, KSP, OkHttp
- `minSdk 26`, `targetSdk`/`compileSdk 36`, Java target 17
- No Hilt/Dagger: dependencies are assembled manually in `AppContainer`
- Documentation and most code comments/resources are in Simplified Chinese; keep `README.md` and `docs/` updates consistent.
- A new application ID does not inherit the old `com.tokenflow.chat` sandbox or signing upgrade path.

## Commands

Run everything from the repository root through the checked-in Gradle wrapper. On Windows use PowerShell 7 (`C:\Program Files\PowerShell\7\pwsh.exe`).

Full local gate (JVM tests, lint, app and instrumentation APKs, license-notice check, Python helper tests):

```powershell
.\gradlew.bat testDebugUnitTest --rerun-tasks lintDebug assembleDebug assembleDebugAndroidTest verifyThirdPartyNotices
python -m unittest discover -s app/src/test/python -p 'test_*.py'
```

Use `--rerun-tasks` after package, serialization, database, or shared-behavior changes. CI runs with JDK 21; the build targets Java 17.

Other commands:

```powershell
# JVM unit tests only
.\gradlew.bat testDebugUnitTest

# A single JVM test class or method
.\gradlew.bat testDebugUnitTest --tests "xyz.mek030399.tokenflow.data.SseParserTest"
.\gradlew.bat testDebugUnitTest --tests "xyz.mek030399.tokenflow.data.SseParserTest.someTestName"

# Lint / Debug APK
.\gradlew.bat lintDebug
.\gradlew.bat assembleDebug

# F-Droid-compatible unsigned Release build (no signing values may be set)
.\gradlew.bat -PfdroidBuild=true assembleRelease --no-configuration-cache
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`.
AndroidTest APK: `app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk`.

Do not run bare `assemble` or `build`: the build treats those as Release builds and fails immediately unless all four `TOKENFLOW_*` signing values are present.

### Dependencies and notices

Any added, removed, or upgraded runtime dependency requires updating `app/src/main/res/raw/third_party_notices.md`; `verifyThirdPartyNotices` compares the backticked `group:artifact:version` coordinates against the resolved `releaseRuntimeClasspath` and fails on any mismatch. Update `docs/DEPENDENCIES.md` too. For changes touching JSch, reflection, or R8 rules, also verify the minified Release APK (the release workflow requires all JSch runtime classes to survive R8).

### Signing and release

Release signing is external and requires `TOKENFLOW_KEYSTORE_PATH`, `TOKENFLOW_KEYSTORE_PASSWORD`, `TOKENFLOW_KEY_ALIAS`, and `TOKENFLOW_KEY_PASSWORD`. All four must be present and non-blank, or all absent. `-PfdroidBuild=true` is the only path that builds Release without signing values and must be run with none set. Never commit keystores, passwords, API keys, `.tfcfg` files, `local.properties`, or build outputs.

Version bumps live in `app/build.gradle.kts` (`versionCode`, `versionName`) and must be mirrored in `README.md` and relevant docs. Release tags use `vX.Y.Z` and must point to a commit already on `main`; GitHub Actions publishes only the signed APK and its SHA-256.

## Device and instrumentation rules

- Default debugging endpoint: `127.0.0.1:5555`. Connect with `adb connect 127.0.0.1:5555` and always select it explicitly with `adb -s 127.0.0.1:5555 ...`. It is a daily-use device: preserve its app data and only deploy with `adb install -r`. Never uninstall, clear app data, install the AndroidTest APK, or run instrumentation there.
- Protected daily-use device: `127.0.0.1:5557` and any alias with the same Android boot ID (historically `emulator-5556`). On it, only explicit `adb install -r` is allowed; never uninstall, clear app data, install the AndroidTest APK, run `am instrument`, or run `connectedDebugAndroidTest`.
- Instrumentation tests must run only on a disposable isolated AVD whose boot ID differs from `127.0.0.1:5555`, `127.0.0.1:5557`, and any aliases of those. Verify boot IDs before installing the test APK.
- Never run the broad `connectedDebugAndroidTest` task while a protected device is connected; always target an explicit serial.

See `docs/TESTING_AND_DEVICE.md` for boot-ID checks, deployment steps, and the manual acceptance matrix.

## Architecture

### Dependency and data flow

```
Compose UI (ChatApp / WorkspaceScreens / MarkdownRenderer)
  → AppViewModel (StateFlow<AppUiState>, per-conversation draft and generation state)
  → ChatDataSource / ChatRepository (transactions, context, persistence, titles, TTS, import/export)
  → DirectChatEngine (streaming events, retries, tool loop, usage aggregation)
  → ModelGateway / DirectApiTransport (OpenAI Chat, OpenAI Responses, Anthropic adapters)
  → user-configured provider endpoint
```

`TokenFlowApplication` creates `AppContainer`, which manually wires the database, `SecretStore`, `KnowledgeStore`, `AttachmentStore`, `WebToolExecutor`, `DirectChatEngine`, and `ChatRepository`. `MainActivity` creates `AppViewModel` via `AppViewModelFactory` and hosts Compose.

Background generation is owned at application scope by `GenerationCoordinator` (`background/`); `GenerationService` only promotes the process to a foreground service, shows generic status notifications, and handles stop actions. The ViewModel observes snapshots, so activity recreation or switching apps does not restart network generation. Process death marks in-progress messages as interrupted rather than replaying requests.

### Protocol normalization

The three model protocols are encoded only at the adapter boundary (`ApiClient.kt`, `SseParser.kt`). Everything above uses canonical message, stream-event, tool-call, usage, and stop-reason models in `Models.kt`. When adding protocol-specific fields, define compatibility defaults in `Models.kt` first, then add request/SSE/non-streaming parsing tests for all three protocols.

Provider request headers are read once as an immutable snapshot at the start of a model operation and reused for retries and tool rounds. They apply only to model and model-list requests — not to Exa, URL Reader, Infinite Cloud/MCP, or TTS. Model HTTP transport follows same-origin redirects only. Effective custom `Authorization`, `x-api-key`, or `api-key` headers suppress the protocol default auth and allow an empty API key.

### Persistence boundaries

- Room database `tokenflow-local.db`, schema version 13, `exportSchema = true`.
- Migration chain: `1 -> 2 -> 3 -> 4 -> 5 -> 6 -> 7 -> 9 -> 10 -> 12 -> 13`, plus compatibility migrations `8 -> 9` (pre-release v7 structure) and `11 -> 12` (existing v11 structure). `10 -> 12` adds the legacy v11 `conversations.kind` column and the `companion_profiles` table/index; `11 -> 12` preserves that existing structure and relies on Room validation to reject incompatible mapped schemas; `12 -> 13` adds `app_settings.userNickname` and `conversations.nicknameMode` (existing non-blank conversation nicknames become `OVERRIDE`). Never add destructive fallback or rely on Room's fallback-to-destructive.
- Commit every new schema JSON under `app/schemas/xyz.mek030399.tokenflow.data.TokenFlowDatabase/`.
- Preserve existing conversation `kind` values and companion profile rows when reading/writing conversations; the v12 compatibility structures must not be repurposed for new UI without a deliberate migration.
- Global user nickname lives in `app_settings.userNickname`; per-conversation `nicknameMode` (`INHERIT`/`OVERRIDE`) mirrors the system-prompt and avatar settings. `effectiveNickname(...)` resolves the trimmed value injected into the system prompt; assistant nickname remains global-only.
- Optional message data (process events, token usage, citations, vision descriptions, model/nickname snapshots) lives in the message row's JSON metadata with serialization defaults. Add a Room column only when relationships or queries require it.
- API keys, provider custom headers, SSH private keys/passphrases, MCP environment values, and HTTP header values belong only in `SecretStore` (AES-GCM via Android Keystore, private SharedPreferences). Room stores non-sensitive configuration and indexes; attachments, knowledge source files, avatars, and share-draft copies (`share_drafts/`) live in app-private files; camera captures are temporary cache files; MiMo speech audio is a rebuildable segmented WAV cache in `cacheDir/mimo_tts` (`v2/` holds current segments; legacy single-file entries are still read).

### Tool execution

`DirectChatEngine` calls `WebToolExecutor`, which creates one `ToolSession` per generation and dispatches to: offline calculator/unit converter, device time/timezone/battery, local knowledge FTS search, Exa search, URL reading (built-in or InfoFlow), and Infinite Cloud (SSH/SFTP/remote scripts/MCP). A tool budget of `0` means no tool definitions are sent. Cloud tool discovery and SSH/MCP channels are reused within the session and released on completion, error, or cancellation.

Provider Base URL validation and URL Reader SSRF protection are intentionally different policies; do not merge or loosen them. HTML preview uses a fixed CSP and blocks external scripts, navigation, forms, and file/content access.

### Context, knowledge, and citations

`ContextBuilder` selects recent turns and estimates tokens; `ContextCompressor` produces rolling summaries (manual or automatic). “Clear context” writes a logical boundary without deleting messages. Knowledge retrieval uses Room FTS, injects at most 5 chunks (20,000 characters) as untrusted `<local_knowledge>`, and only permits `[[KB:<chunkId>]]` citations that exist in the assistant message metadata. Knowledge scope filtering happens before the FTS limit.

### Speech and notes

MiMo TTS is optional and user-configured. `SpeechTextFormatter` and `SpeechSegmenter` turn Markdown into speakable text and split it into segments on-device before any request; `MimoTtsClient` plus `SpeechCache` store per-segment WAVs, and `SpeechSynthesisCoordinator` / `SpeechPlaybackController` (UI) prefetch and play one reply at a time. Only completed assistant replies are speakable. Playback survives rotation, but switching conversation, leaving the chat page, or deleting the playing message cancels it.

Notes live in the Room `notes` table (at most one note per source assistant message). Saving a note to the knowledge base creates an independent knowledge copy linked by non-FK `sourceNoteId`, so later note edits or deletion do not alter already-indexed knowledge. `.md` import and export go through the system document picker.

### UI

Compose with Material 3, responsive via `BoxWithConstraints` (not WindowSizeClass):

| Width | Layout |
| --- | --- |
| `< 600dp` | phone layout, navigation drawer |
| `>= 600dp` | persistent navigation rail/sidebar |
| `>= 1000dp` | Chat gains a third inspector column |

Give fixed-format controls stable sizes so streaming text, token rows, and dynamic buttons do not shift layout.

## Project-specific constraints

- Keep the app independent of the Go backend/PWA at runtime.
- The app ships no default agents or role prompts. Agents are user-created or imported from Markdown; do not reintroduce bundled defaults.
- Do not log API keys, full request bodies, attachment/knowledge text, decrypted `.tfcfg` contents, or signing secrets.
- Persist process events, usage, citations, and message body consistently on success, error, and cancellation paths.
- Database changes require an explicit migration, a committed schema snapshot, and migration coverage; verify legacy data is retained and incompatible structures are rejected rather than cleared.
- Deleting a conversation relies on Room foreign-key cascades for messages, attachments, bookmarks, and companion profiles; also filter stale UI state immediately.
- Preserve unrelated local changes and generated Room migration assets; prefer existing repository patterns and keep changes scoped to the requested behavior.
- Update `README.md` and the relevant `docs/` file when build, signing, storage, dependencies, testing, or deployment behavior changes. Add new external services to the data-egress list in `docs/DATA_AND_SECURITY.md` and the in-app user agreement when applicable.

## CI

- `.github/workflows/android-ci.yml` runs on `main` pushes and pull requests: Python helper tests, the full Gradle gate, `verifyThirdPartyNotices`, and an unsigned F-Droid Release build; it uploads the Debug APK for 7 days.
- `.github/workflows/android-release.yml` runs only on stable `vX.Y.Z` tags reachable from `main`, builds the signed APK using the `release` Environment, verifies certificate SHA-256, metadata, R8/JSch retention, and SHA-256 checksum, then publishes the APK and checksum.

## Where to read further

- `docs/ARCHITECTURE.md` — layered design, generation flow, context/knowledge, responsive UI
- `docs/FEATURES.md` — implemented capabilities and numeric limits
- `docs/DATA_AND_SECURITY.md` — storage, credentials, archives, network boundaries, egress
- `docs/TESTING_AND_DEVICE.md` — test coverage, instrumentation isolation, manual acceptance
- `docs/SIGNING_AND_RELEASE.md` — release keys, GitHub workflow, verification
- `docs/LOCAL_BUILD.md` — SDK/JDK setup and troubleshooting
- `docs/PROJECT_MIGRATION.md` — project origin, migration boundaries, historical assets

`design-references/` and `archive/` are historical design material only and are not authoritative for current UI or behavior.
