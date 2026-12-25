# Physical device checks

## Desktop baseline

The Windows CPU probe used 12 synthetic English text inputs. Six direct matches found the expected settings. The model handled the remaining six. It identified Bluetooth for pairing earbuds, returned no match for two unrelated questions and missed two indirect questions about storage and battery. For eye strain at night it suggested Dark mode, while the test expected Brightness. This small development sample does not measure general accuracy, speech recognition or phone performance.

## Android checks

### Samsung brightness regression

1. In Samsung Settings, open Display. Tap Help and check the version under TapAlong.
2. Choose Browse supported settings → Brightness. The outline should surround the draggable bar, excluding the heading and Adaptive brightness switch. Verify that the spoken instruction explains both directions.
3. Return to Settings and ask “How do I adjust brightness?” Confirm the topic. Follow the Display instruction and verify the same highlight. Repeat with AI menu guidance.
4. Scroll the slider out of view. Confirm the old highlight clears. Scroll it back into view and verify the new outline follows the slider. With no slider available, verify the guidance never targets Adaptive brightness.

Compare the version and build under TapAlong on both the welcome and Help screens with the installed package. In Settings try **Browse supported settings → Bluetooth**, then repeat by voice. A failure in both paths suggests a screen matching problem. If only the voice path fails, check the transcript and proposed topic. Confirm the topic for direct guidance. Repeat with **Try AI menu guidance** to check model behavior separately. Scroll during inference and check that only a current target is shown. Use Stop while the model is loading and verify no late instruction appears. See [the CPU benchmark](BENCHMARKS.md) for synthetic results.

For Smart, test an explicit phrase such as “Wi-Fi” and an indirect question such as “How can I pair my earbuds?” in airplane mode. Time first and repeat requests separately. Reject an incorrect suggestion and check no guidance begins. Try an unrelated request, leave the screen during inference, and verify no stale result appears. Follow Settings → Connections → Bluetooth on Samsung, checking that nothing toggles on its own. Confirm Stop restores Help. Test with the default Lite APK afterward.

Record Android version, manufacturer, RAM and outcome. Use a test profile without personal data. Never collect screenshots, transcripts, accessibility dumps or recordings.

- In airplane mode, verify that declining consent leaves the service off. Enable after agreeing. Check that Help can be moved and the service can be disabled.
- With microphone permission denied, complete the manual flow. With permission granted, test the example phrase, silence, unrelated questions and cancellation. Confirm the microphone indicator turns off. Check both first and subsequent question latency.
- Start in Settings, Display and the font size screen. Test duplicate labels, scrolling, switching apps, rotation and a locked screen. Verify stale outlines disappear. Check alignment at large font and display sizes and confirm the outlined control accepts a real tap.
- Verify that changing display size alone never reports font-size success. Increase font size, verify completion and restore the original value manually.
- Test with and without an offline English voice. Check Repeat, Stop, TalkBack coexistence and navigation at maximum text scale.
- On a 2 GB phone, measure idle and active memory with adb shell dumpsys meminfo org.tapalong. Record first model load time and any process restarts.
- Before wider testing, verify native library compatibility with a 16 KB page-size device and audit speech engine behavior.
