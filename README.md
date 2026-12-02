# ULTRON — Standalone Multilingual Android AI Assistant

Brand-new standalone Android AI assistant (`com.ultron.assistant`) built natively in **Kotlin + Jetpack Compose**, adapting the modular J.A.R.V.I.S. architecture (HUD Reactor Core, Multilingual Voice Routing, Long-Term Fact Memory, Notification Listener, Skills Catalog, and Routines) under a clean, modern codebase.

---

## 1. Visual HUD & Multilingual Support

- **Languages:** Bengali (`bn-IN` / `bn-BD`, primary default), Hindi (`hi-IN`), English (`en-US` / `en-IN`), plus **Auto-Detect** mode with mixed/conversational support.
- **Futuristic Dark Cyan HUD:**
  - **Top Header:** `U L T R O N` display title, online/listening indicator, live `HH:mm` clock, and instant language switcher pill.
  - **Greeting & Telemetry Row:** Dynamic time- & name-aware greeting card paired with live Battery %, RAM %, and Network connectivity card.
  - **Animated Reactor Core (`ReactorCoreCanvas`):** Multi-layer concentric segmented rings and 6-beam core reacting to `IDLE`, `LISTENING` (RMS audio-reactive), `THINKING`, `SPEAKING`, and `ERROR` states.
  - **Live Mode & Listening Banner:** Continuous hands-free toggle, wake-word vs wake-free toggle, live partial transcript, and animated cyan dot waveform.
  - **4 Quick Action Cards:** Quick Actions, Routines, System Status, and Situation / Web Analysis.
  - **6-Tab Bottom Dock + Central Glowing Mic FAB:** Home, Chat, Memory, Live, Skills, and More.

---

## 2. Clean 5-Module Architecture

```
app/src/main/java/com/ultron/assistant/
├── UltronApplication.kt
├── di/UltronContainer.kt
├── model/
│   ├── UltronModels.kt
│   └── LocalizedStrings.kt
├── ui/
│   ├── MainActivity.kt
│   ├── UltronViewModel.kt
│   ├── theme/UltronTheme.kt
│   ├── components/
│   │   ├── HudHeader.kt
│   │   ├── ReactorCoreCanvas.kt
│   │   ├── TelemetryCards.kt
│   │   ├── LiveListeningBar.kt
│   │   ├── QuickActionGrid.kt
│   │   ├── UltronBottomBar.kt
│   │   └── ConfirmationDialog.kt
│   └── screens/
│       ├── HomeHudScreen.kt
│       ├── ChatScreen.kt
│       ├── MemoryScreen.kt
│       ├── LiveScreen.kt
│       ├── SkillsScreen.kt
│       ├── MoreScreen.kt
│       └── SubSheets.kt
├── voice/
│   ├── LanguageDetector.kt
│   ├── WakeWordMatcher.kt
│   ├── MultilingualSttEngine.kt
│   ├── MultilingualTtsEngine.kt
│   └── UltronVoiceService.kt
├── ai/
│   ├── UltronBrain.kt
│   ├── RuleBasedIntentParser.kt
│   ├── CloudLlmClient.kt
│   ├── WebSearchHandler.kt
│   ├── SkillCatalogRepository.kt
│   └── RoutineEngine.kt
├── device/
│   ├── DeviceController.kt
│   ├── CallAndContactsBridge.kt
│   ├── SmsBridge.kt
│   ├── WhatsAppBridge.kt
│   ├── MediaAndAppBridge.kt
│   ├── CameraBridge.kt
│   ├── SystemTelemetryProvider.kt
│   ├── UltronNotificationListener.kt
│   ├── ReminderScheduler.kt
│   ├── ReminderReceiver.kt
│   └── UltronAutomationReceiver.kt
└── memory/
    ├── MemoryStore.kt
    ├── FactExtractor.kt
    └── SecureConfigStore.kt
```

---

## 3. Permissions & Fallback Plan

| Permission | Purpose | Graceful Fallback if Denied |
|---|---|---|
| `RECORD_AUDIO` + `FOREGROUND_SERVICE_MICROPHONE` | Voice input, wake word, Live Mode | Prompts user clearly; text chat & quick actions still work; FGS guarded against Android 14+ `SecurityException`. |
| `READ_CONTACTS` & `CALL_PHONE` | Resolve contact names & place calls (with confirmation dialog) | Falls back to `ACTION_DIAL` pre-filled dialer or spoken phone numbers. |
| `SEND_SMS` & `READ_SMS` | Send SMS & read recent inbox SMS aloud | Falls back to `ACTION_SENDTO` (`smsto:`) SMS composer; notification listener can still read message alerts. |
| `BIND_NOTIFICATION_LISTENER_SERVICE` | Read incoming WhatsApp, SMS & app alerts aloud | Deep-link to Notification Access settings in **More → Permissions Hub**. |
| `CAMERA` | Photo capture, video recording, Camera2 flashlight | Uses safe `INTENT_ACTION_STILL_IMAGE_CAMERA` / `VIDEO_CAMERA` intents without throwing `SecurityException`. |
| `POST_NOTIFICATIONS` & `SCHEDULE_EXACT_ALARM` | Reminders & foreground voice notification | Falls back to inexact `setAndAllowWhileIdle` alarms on Android 12+. |

---

## 4. API Keys & Building the APK

### Option A: Configure in App
Open **More → AI Models & API Keys** to store encrypted keys (`EncryptedSharedPreferences`) for:
- **Groq** (`GROQ_API_KEY`, default `llama-3.3-70b-versatile`)
- **Google Gemini** (`GEMINI_API_KEY`, default `gemini-2.5-flash`)
- **Custom OpenAI-Compatible Endpoint** (`AI_BASE_URL`, `OPENAI_API_KEY`)
- **ElevenLabs TTS** (`ELEVENLABS_API_KEY`, optional)

> Note: Keyless **Wikipedia summaries**, **DuckDuckGo instant answers**, **Open-Meteo weather**, **Google News RSS**, and all **Device Control** actions work immediately even before configuring an LLM key.

### Option B: Build Locally or via GitHub Actions
1. Copy `local.properties.example` to `local.properties` and set `sdk.dir` (and optional API keys).
2. Run tests, lint, and build APKs:
   ```bash
   ./gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease
   ```
3. Or push to GitHub (`main`/`master`/`develop`) — `.github/workflows/android.yml` automatically runs unit tests, lint, and uploads `Ultron-Debug-APK` and `Ultron-Release-APK` artifacts.
