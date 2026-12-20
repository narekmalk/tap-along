# Physical device checks

Record Android version, manufacturer, RAM and outcome. Use a test profile without personal data. Never collect screenshots, transcripts, accessibility dumps or recordings.

- In airplane mode, verify that declining consent leaves the service off. Enable after agreeing. Check that Help can be moved and the service can be disabled.
- With microphone permission denied, complete the manual flow. With permission granted, test the example phrase, silence, unrelated questions and cancellation. Confirm the microphone indicator turns off. Check both first and subsequent question latency.
- Start in Settings, Display and the font size screen. Test duplicate labels, scrolling, switching apps, rotation and a locked screen. Verify stale outlines disappear. Check alignment at large font and display sizes and confirm the outlined control accepts a real tap.
- Verify that changing display size alone never reports font-size success. Increase font size, verify completion and restore the original value manually.
- Test with and without an offline English voice. Check Repeat, Stop, TalkBack coexistence and navigation at maximum text scale.
- On a 2 GB phone, measure idle and active memory with adb shell dumpsys meminfo org.tapalong. Record first model load time and any process restarts.
- Before wider testing, verify native library compatibility with a 16 KB page-size device and audit speech engine behavior.
