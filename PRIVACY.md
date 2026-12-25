# TapAlong prototype privacy

Smart uses an offline model to interpret questions and select visible Settings items. Classification receives the question and a fixed list of topics. Navigation receives the confirmed topic or, if you choose guidance for your own words, the spoken request, plus approved titles matching visible controls. The model never receives screenshots, the accessibility tree, arbitrary screen text or coordinates. It runs on the phone with a new conversation per decision. Only a validated label can reach a spoken instruction. The model can stay loaded for 30 seconds between requests. Weights and optimized model files remain in private storage.

Android grants an enabled accessibility service broad screen access. The floating button stays available while the service runs. While idle, TapAlong ignores accessibility events without requesting the screen hierarchy. During help it checks the foreground window and examines accessible elements in Android Settings. It looks for known labels, control bounds and slider state. It stops on detected sensitive fields. Android may expose other content in the same tree. Detection is imperfect, so stop before entering private information.

Voice input is optional. Each tap of Ask by voice starts one local recognition attempt after permission is granted. Leaving the listening screen cancels capture. TapAlong saves neither microphone recordings, transcripts nor screen data. It stores consent and an unpacked English speech model privately.

The app has no Internet permission, ads or analytics. It sends fixed instruction phrases to the device's configured speech engine using a voice marked as offline. That separate engine has its own permissions and privacy practices. TapAlong does not send it screen text or questions.

Stop ends guidance. Disable TapAlong in Android Accessibility settings to remove access. Revoke microphone access under Android app permissions. Clearing app storage removes local preferences and model files.
