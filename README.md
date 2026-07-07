# Voice Assistant (Android)

A starter voice-assistant app for Android that listens for spoken commands
and can make calls, send texts, open apps, and set alarms/timers — the
core of what you asked for.

## How it works
1. **`MainActivity.kt`** — mic button, requests permissions, launches
   Android's built-in speech recognizer, and speaks results back with
   text-to-speech.
2. **`CommandProcessor.kt`** — turns the recognized sentence into a
   structured `Command` using simple pattern matching (e.g. "call John" →
   `Command.Call("John")`).
3. **`ActionExecutor.kt`** — takes a `Command` and actually performs it via
   Android system APIs/intents (dialer, SMS manager, contacts lookup,
   package manager, AlarmClock intents).

## Commands it currently understands
- "Call [name]" / "Phone [name]" / "Dial [name]"
- "Text [name] saying [message]"
- "Open [app name]" / "Launch [app name]"
- "Set an alarm for [time]" / "Wake me up at [time]"
- "Set a timer for [n] minutes/seconds"
- "Search for [query]" / "Google [query]"

Add more patterns in `CommandProcessor.parse()` — it's plain Kotlin, no
build step needed beyond a normal rebuild.

## Setup
1. Open this folder in **Android Studio** (Hedgehog/2023.1+ recommended).
2. Let Gradle sync — it will pull the AndroidX/Material dependencies.
3. Run on a device or emulator with **API 26+**. Note: the emulator has no
   microphone by default — test calls/SMS/alarms on a real phone, or
   enable your host mic in the emulator's extended controls for the voice
   part.
4. On first tap of the mic button, the app requests: Record Audio, Call
   Phone, Send SMS, Read Contacts. Grant them for full functionality.

## Known limitations / things to harden before real use
- **NLU is keyword/regex-based.** It's easy to extend but will miss
  phrasing it doesn't recognize. For something closer to Siri's language
  understanding, swap `CommandProcessor` for a call to an LLM API (you
  could literally POST the recognized text to the Claude API and ask it
  to return a JSON command — happy to wire that up if you want).
- **No wake word** ("Hey Assistant") — this version is tap-to-talk. A
  true always-listening wake word needs a foreground service, battery
  optimizations handled carefully, and typically a dedicated wake-word
  engine (e.g. Porcupine) since continuously running Android's cloud
  speech recognizer would drain battery and data fast.
- **SMS sending** uses the deprecated single-arg `SmsManager.getDefault()`
  — fine for minSdk 26+, but on Android 12+ you may want the
  context-aware `SmsManager` variant.
- **Contact matching** is a simple `LIKE %name%` query — ambiguous names
  (multiple "John"s) will just grab the first match. You could add a
  disambiguation prompt.
- **Icons are placeholders** generated for this draft — regenerate a real
  one via Android Studio's Image Asset Studio (`res > New > Image Asset`).
- **Exact alarms on Android 12+**: the `AlarmClock.ACTION_SET_ALARM`
  intent hands off to the Clock app's own UI/permissions, so you don't
  need `SCHEDULE_EXACT_ALARM` for this — only if you later set alarms
  directly via `AlarmManager` yourself.

## Suggested next features (Siri parity roadmap)
- Reminders/notes (via `Intent.ACTION_INSERT` for Calendar, or a local Room DB)
- Weather (needs a weather API key)
- General Q&A / conversation (LLM API call)
- Music control (MediaSession / Spotify intent)
- Smart home (Google Home API or Matter)
- Always-listening wake word (Porcupine or similar)

## Permissions summary
| Permission | Why |
|---|---|
| `RECORD_AUDIO` | speech recognition |
| `CALL_PHONE` | placing calls |
| `SEND_SMS` | sending texts |
| `READ_CONTACTS` | resolving names to phone numbers |
| `SET_ALARM` | alarm/timer intents |
