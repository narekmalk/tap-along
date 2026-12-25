# Offline menu selection on a Galaxy S26+

The debug benchmark runs the same short English menu prompt and strict label parser as Smart 0.3. It uses 12 synthetic cases in [MenuBenchmark.kt](benchmark/src/main/java/org/tapalong/benchmark/MenuBenchmark.kt) with four CPU threads, a 512-token context and at most 24 output tokens. No microphone input, screen reads, UI actions or user data are involved. The benchmark package has no requested permissions.

| Quantized Qwen3 model | Matched expected result | Median per menu | Peak process RSS |
|---|---:|---:|---:|
| 0.6B | 5/12 | 342 ms | 0.79 GiB |
| 1.7B | 8/12 | 1,070 ms | 2.79 GiB |
| 4B | 6/12 | 5,182 ms | 5.01 GiB |

The S26+ test installation uses 1.7B. It matched more expected decisions and used less memory than 4B on this workload. A clean Smart APK installation starts with 0.6B. Lite has no language model.

| Test goal | Expected | 0.6B | 1.7B | 4B |
|---|---|---|---|---|
| Earbuds, top level | Connections | Connections | Connections | Connections |
| Earbuds, second menu | Bluetooth | Bluetooth | Bluetooth | Bluetooth |
| Screen goes off early | Display | Display | Display | Display |
| Screen awake longer | Screen timeout | Screen timeout | Screen timeout | Screen timeout |
| Free space | Device care | Display | Device care | Device care |
| Background picture | Wallpaper and style | Display | Display | Rejected |
| Keyboard language | General management | Display | Display | Display |
| Bluetooth unavailable | No suggestion | Battery | Rejected | Battery |
| Set the clock | General management | Display | Display | Rejected |
| Ring volume | Sounds and vibration | Display | Sounds and vibration | Sounds and vibration |
| Scrolling smoothness | Motion smoothness | Motion smoothness | Motion smoothness | Screen timeout |
| Order a taxi | No suggestion | General management | Connections | Device care |

The median includes the first generation and excludes engine initialization. Peak RSS is the process high-water mark from Android's /proc/self/status. Cache state varied. On the 1.7B model initialization took 3.89 seconds on the first eight-case trial and 0.50 seconds in the final run after caching. Treat these as development observations. The prompt was refined on some of these examples. They do not estimate accuracy on new questions or live Settings screens.

Ten cases have a single expected label and two expect no suggestion. An unavailable or malformed label counts as no suggestion. For example, 1.7B proposed Bluetooth when it was absent. The parser rejected it. Both smaller models proposed an unrelated menu for ordering a taxi. The app also checks topic relevance and known routes after parsing. Those extra checks are deliberately excluded from this score.

## Reproduce on a test device

Build the separate package with `./gradlew -Pbenchmark :benchmark:assembleDebug` and install its debug APK. Place one verified model at a time at `files/model.litertlm` in the debug package's private directory using ADB run-as. Check its SHA-256 on the device. Run `adb shell am instrument -w org.tapalong.benchmark/.MenuBenchmark`. Uninstall org.tapalong.benchmark afterward to delete benchmark weights and caches. Keep the phone connected and allow several GB of storage for each run.

| Model file | SHA-256 |
|---|---|
| [0.6B](https://huggingface.co/litert-community/Qwen3-0.6B/resolve/e6bb3e4a1eb3f663153f0c1c12b735d64be657a7/Qwen3-0.6B_dynamic_wi4b32_afp32.litertlm) | `03e7da1eb1108b50dffaa9bb52cc7bcbad2eb0c66ca990267f480c1e545d2856` |
| [1.7B](https://huggingface.co/litert-community/Qwen3-1.7B/resolve/d6678881da6181864bbc893c80e10aa1ee0d3731/Qwen3_1.7B.litertlm) | `362ec1c906a49bbe1e68b118fdb789b70a713063b00ac914043cbda03bcf3d9a` |
| [4B](https://huggingface.co/litert-community/Qwen3-4B/resolve/a45912eb8a7b33d6cb92aac6a08524b9463faec0/qwen3_4b_mixed_int4.litertlm) | `569fe029f51e55b6377f98ebd7f6d26431bc73e1d632034f5389f2fd720da701` |
