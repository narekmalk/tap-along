# TapAlong

An offline Android coach for people who want to make text easier to read. This first prototype understands a small set of English requests for larger text. It supports English Settings screens with matching labels. Every tap and adjustment is yours.

## Try the prototype

1. Open TapAlong and review the screen access disclosure. If you agree, choose TapAlong in Android Accessibility settings and enable it.
2. Open the main Settings screen. Tap the floating **Help** button. Drag it vertically if it covers something.
3. Choose **Make text bigger**, or tap **Ask by voice**, allow microphone access and wait for **Listening**. Ask “How do I make the letters bigger?”
4. Follow each direction yourself. Use **Repeat** or **Stop** at any time during guidance. If Settings shows multiple unnamed sliders, the prototype will decline to guess.
5. To remove the button, open TapAlong and choose **Turn off TapAlong** or disable it in Android Accessibility settings.

## Build

Use Android SDK 36, Build Tools 35.0.0, and JDK 17 or 21. Set ANDROID_HOME or configure local.properties. The model is excluded from source control. Download it once in the repository root before building.

```powershell
curl.exe -fL https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip -o english.zip
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

On Linux or macOS use curl and sh gradlew with the same arguments. Gradle checks the archive SHA-256 and packages the model. The first build fetches dependencies. The installed app needs no network connection.

The debug APK is in `app/build/outputs/apk/debug/`. The universal APK includes multiple CPU architectures. The first voice request also unpacks the model into app-private storage.

## Design and limitations

- Guidance.kt contains pure Kotlin matching rules and testable decisions. Add a test before extending a phrase or screen rule.
- GuideService.kt reads the current Android accessibility tree during a session, filters for Settings and passes known labels and bounds to the rules. Overlay.kt draws the controls and touch-through outline.
- MainActivity.kt provides Compose screens. OfflineSpeech.kt uses Vosk for one question per tap. Speech output depends on an installed English voice marked offline by the system TTS engine.
- This is a feasibility build. There is no launcher icon matching, automatic scrolling, general question answering, or Russian or Armenian speech support. English matching assumes com.android.settings and specific visible labels. Some devices may expose different or incomplete information.
- See [privacy](PRIVACY.md) and [device checks](DEVICE_TESTS.md). Do not distribute as a production accessibility tool before device, privacy, licensing and Play policy review.

## License

TapAlong code is offered under [Apache 2.0](LICENSE). The [English Vosk model](https://alphacephei.com/vosk/models) is published under Apache 2.0. Third-party components retain their own licenses.
