# TapAlong

An offline Android coach for English Settings screens. Every tap and adjustment is yours. Lite includes the font-size tutorial. Smart adds experimental voice recognition of more Settings goals on high-memory ARM64 devices running Android 12 or later.

## Smart preview

The welcome and Help screens show the Gradle version name and build number just below TapAlong. Smart 0.4 shows **Version 0.4-smart · Build 4**. Lite shows **Version 0.4-lite · Build 4**. Update versionCode and versionName in app/build.gradle.kts for each new distribution. The model name on Help is independent of the app version.

Tap Help in Settings and ask “My screen goes dark too soon” or “How do I connect my wireless headphones?” Confirm the proposed setting before following the highlights. You can retry, stop or choose **Browse supported settings** without a microphone. The font tutorial can detect an increase. The other 11 goals locate a setting and leave the final choice to you.

Smart can look for brightness, screen timeout, dark mode, Wi-Fi, Bluetooth, volume, ringtone, battery, storage, wallpaper and vibration intensity. On Samsung Display screens, TapAlong looks for the brightness slider by its resource identifier or its position within the Brightness group. It explains which direction to slide. Some Settings layouts hide labels or use different names. Scroll to reveal more options.

Smart uses Qwen3 through LiteRT-LM on the CPU. Common requests can bypass model classification. Confirm a suggested topic to use the built-in steps without waiting for a menu prediction. **Try AI menu guidance** uses the transcript plus the suggested topic as a route check when one is available. Use **Browse supported settings** to correct a wrong suggestion. A missing step for a known goal displays a term to look up in Settings. Guidance stops when a text field receives focus.

During guidance, the model chooses a next item from up to 18 visible, approved Settings labels. Each new menu triggers a fresh decision. TapAlong independently checks the response, label uniqueness, relevance and updated position. It speaks a short instruction using the validated label. A model cannot invent a spoken instruction, touch the screen, or mark a task complete. Suggested menus can still be wrong. Stop if the guidance is confusing. Font size retains its deterministic tutorial.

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

The debug APK is in `app/build/outputs/apk/debug/`. The default Lite APK includes multiple CPU architectures. The first voice request also unpacks the speech model into app-private storage.

To build Smart, follow the same setup and run the following from the repository root. Gradle checks the pinned model digest. Allow at least 2 GB free on the phone for installation, extraction and runtime caches. Use a high-memory test device. The two builds share an application ID and replace one another.

```powershell
curl.exe -fL "https://huggingface.co/litert-community/Qwen3-0.6B/resolve/e6bb3e4a1eb3f663153f0c1c12b735d64be657a7/Qwen3-0.6B_dynamic_wi4b32_afp32.litertlm" -o qwen.litertlm
.\gradlew.bat -Psmart :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
.\gradlew.bat -Pprobe :probe:run
```

The optional desktop probe runs synthetic English questions through the same resolver and prints expected and observed destinations. It bypasses microphone input and the Android UI.

The Smart APK includes 0.6B. For the optional 1.7B upgrade on a high-memory debug device, install the Smart APK first. With USB debugging authorized, run the following in PowerShell, substituting your device serial. Reopen TapAlong after the transfer. The script verifies both copies and stages only public model weights. Allow several additional GB for weights and runtime caches. Clearing app data removes the upgrade and preferences.

```powershell
curl.exe -fL "https://huggingface.co/litert-community/Qwen3-1.7B/resolve/d6678881da6181864bbc893c80e10aa1ee0d3731/Qwen3_1.7B.litertlm" -o q17.litertlm
.\scripts\Install-NavigationModel.ps1 -Serial YOUR_DEVICE_SERIAL
```

See [device measurements](BENCHMARKS.md) for the separate benchmark package.

## Design and limitations

- Guidance.kt contains pure Kotlin matching rules and testable decisions. Add a test before extending a phrase or screen rule.
- GuideService.kt reads the current Android accessibility tree during a session, filters for Settings and passes known labels and bounds to the rules. Overlay.kt draws the controls and touch-through outline.
- MainActivity.kt provides Compose screens. OfflineSpeech.kt uses Vosk for one question per tap. Speech output depends on an installed English voice marked offline by the system TTS engine.
- This is a feasibility build. There is no launcher icon matching, automatic scrolling, general question answering, or Russian or Armenian speech support. English matching assumes com.android.settings and specific visible labels. Some devices may expose different or incomplete information.
- See [privacy](PRIVACY.md) and [device checks](DEVICE_TESTS.md). Do not distribute as a production accessibility tool before device, privacy, licensing and Play policy review.

## License

TapAlong code is offered under [Apache 2.0](LICENSE). The [English Vosk model](https://alphacephei.com/vosk/models) and the [Qwen3-0.6B LiteRT export](https://huggingface.co/litert-community/Qwen3-0.6B) are published under Apache 2.0. Third-party components retain their own licenses.
