# Smart AI Call Assistant V9.0

An update to the user's V8 Android Java application. Application ID remains com.smartai.call. All seven previous permissions remain declared. Build using the existing GitHub Actions workflow (JDK 17, Gradle 8.9, Android SDK 35). The workflow runs local intent tests before building a debug APK. No paid API included.

## New features
- Answer the spoken or typed question "आप कौन-कौन से काम कर सकते हैं?" (Hindi, English and common Roman Hindi variations). A Home and Chat button asks this question too. The reply is spoken when voice replies and a device TTS engine are available.
- Hindi/English command shortcuts for call history, permissions, voice settings, automatic answer settings, and an exact manual pickup command.
- New call diagnostics (ringing, answer request, active/dialing and idle, in chronological reverse order), with refresh and clear.
- Call receiver listens for Android phone-state broadcasts, including a receiver while the app is visible. Duplicate state events are suppressed. A single delayed retry is attempted if the same incoming call is still ringing. The answer request uses the public TelecomManager API. This API was deprecated in Android 10 and may not work on some phones. Android 8+ and phone permissions required. No hidden APIs.
- V9 requires a fresh explicit auto-answer opt-in; the prior auto-answer switch does not turn it on. Auto-answer may connect any incoming calls, and callers may hear the phone microphone. Disable it after a controlled test.
- Existing V8 recent call list, saved notes and personal voice notes after calls remain. This is not a live call recording.

## How to test
1. Update the previous APK using the same signing key. If Android rejects an update because of different keys, do not uninstall until any important local notes/audio are saved externally.
2. Open Home > "आप कौन-कौन से काम कर सकते हैं?" and listen to the answer. Test the microphone using the Chat screen. Check Settings > voice replies. Android speech recognition can use Internet and depends on the phone's recognition service.
3. Home > "कॉल उठाने की सेटिंग" -> grant answer and phone state permissions; enable "स्वतः सभी कॉल उठाएं" and confirm. Test using a second phone. Call screening is separate, not required for the auto-answer attempt.
4. Open Call diagnostic report > Refresh report. If no RINGING event appears, the phone did not deliver the broadcast to the app. If an answer request appears but the call still rings, Android/device restrictions may be preventing it. OFFHOOK alone does not prove auto-answer (it may represent dialing or manual pickup).
5. Disable auto-answer after testing.

## Limits and verification
Local rule-based assistant, not a general-purpose generative AI. Android SIM call audio cannot be sent to or received from this app through these APIs, so AI live call reply and live call recording are not implemented. Android SDK and Gradle were not available in the current workspace; no APK build or phone test was performed. Java parser checks and 19 intent recognition cases plus two capability-disclosure assertions passed locally. These are not handset or Android build tests.
