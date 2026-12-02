# Snorelyzer

**Snorelyzer** is an Android proof of concept that detects snoring, coughing, gasping, and sleep talking in the background. Detection runs on the device, and recordings and history are stored locally.

The app saves clips around detected events. In Insights, you can play clips, review event times, and compare patterns across nights. You can export a clip or a full night of audio. The app keeps sleep history after audio expires.

## Under the hood

```text
Microphone → Adaptive audio gate → Framewise sound detection → Event spans and clips → Insights
```

- **Audio pipeline.** A foreground service captures 32 kHz audio. An adaptive gate schedules inference at two-second intervals during activity and probes periodically in quiet conditions. Ten-second windows are resampled to 16 kHz and converted to 128 normalized log-mel bands. Overlapping windows reuse resampled, pre-emphasized audio and log-mel frames.
- **Framewise detection.** Google LiteRT runs a dynamic-range INT8 export of EfficientSED's `fmn06_strong`, trained on AudioSet Strong. The model scores audio in 40 ms frames. The app uses one second of lookahead to build event spans and avoids counting overlapping frames twice. [Bundled model](app/src/main/assets/fmn06_strong_int8.tflite) · [Upstream EfficientSED checkpoint](https://github.com/theMoro/EfficientSED#checkpoints-of-models-trained-on-audioset-strong)
- **Event-based recording.** Model timestamps determine the clip boundaries. The recorder keeps one second of context on each side of an episode and a minimum clip length of three seconds when enough audio is available. Clips are saved as Ogg Opus or WAV.
- **Local history.** Room stores sessions, episodes, and event spans. Insights groups sessions by night and keeps each overnight session together.

## Tech stack

**Kotlin · Jetpack Compose · Material 3 · Coroutines & StateFlow · Koin · Room/KSP · Google LiteRT · JTransforms · Media3**

## Build & test

Open in Android Studio with **JDK 21** and **Android SDK 36.1**. Run on an Android device or emulator with microphone input (**API 26+**). The model is bundled with the app.

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:connectedDebugAndroidTest # Requires a connected device or emulator
```

An instrumentation test runs the bundled model through the app's audio pipeline on Android.
