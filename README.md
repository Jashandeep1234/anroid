# Sentinel - Offline Deepfake Detection

A fully offline, on-device Android application for real-time deepfake video detection.

## Features

- **Fully Offline**: No internet required, all processing on-device
- **Real-Time Analysis**: Instant feedback while pointing camera
- **Multi-Signal Detection**: Uses facial, temporal, biological, and texture signals
- **Confidence-Based Results**: Probability scores with uncertainty explanations
- **Privacy-First**: No data leaves your device

## Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                     Kotlin/UI Layer                         │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────────────┐  │
│  │ CameraScreen│  │ResultOverlay│  │ ConfidenceMeter     │  │
│  └─────────────┘  └─────────────┘  └─────────────────────┘  │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                   Camera/Capture Layer                      │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────────────┐  │
│  │CameraManager│  │FrameAnalyzer│  │PermissionHandler    │  │
│  └─────────────┘  └─────────────┘  └─────────────────────┘  │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                    Detection Engine                         │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────────────┐  │
│  │DetectionEng.│  │ SignalFusion│  │ConfidenceCalculator │  │
│  └─────────────┘  └─────────────┘  └─────────────────────┘  │
└─────────────────────────────────────────────────────────────┘
                              │ JNI
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                    Native C++ Layer                         │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────────────┐  │
│  │FaceDetector │  │FramePreproc.│  │TFLiteInference      │  │
│  │  (OpenCV)   │  │             │  │  (TensorFlow Lite)  │  │
│  └─────────────┘  └─────────────┘  └─────────────────────┘  │
└─────────────────────────────────────────────────────────────┘
```

## Tech Stack

| Layer | Technology |
|-------|------------|
| UI | Jetpack Compose, Material 3 |
| Camera | CameraX |
| ML Inference | TensorFlow Lite (INT8) |
| Computer Vision | OpenCV Android SDK |
| Native Processing | C++17, Android NDK |
| Bridge | JNI (Java Native Interface) |

## Project Structure

```
app/
├── src/main/
│   ├── java/com/sentinel/
│   │   ├── MainActivity.kt           # Entry point
│   │   ├── SentinelApp.kt            # Application class
│   │   ├── camera/                   # Camera handling
│   │   ├── detection/                # Detection logic
│   │   ├── domain/                   # Data models
│   │   ├── native/                   # JNI bridge
│   │   ├── ui/                       # Compose UI
│   │   └── util/                     # Utilities
│   ├── cpp/                          # Native C++ code
│   │   ├── CMakeLists.txt
│   │   ├── native_processor.cpp
│   │   ├── face_detector.cpp
│   │   ├── frame_preprocessor.cpp
│   │   ├── tflite_inference.cpp
│   │   └── signal_fusion.cpp
│   ├── assets/models/                # TFLite models
│   └── res/                          # Android resources
└── build.gradle.kts
```

## Setup Instructions

### Prerequisites

- Android Studio Hedgehog (2023.1.1) or later
- Android SDK 34
- Android NDK 25.x
- CMake 3.22.1

### Build Steps

1. **Clone the repository**:
   ```bash
   git clone https://github.com/your-repo/sentinel.git
   cd sentinel
   ```

2. **Add OpenCV SDK**:
   - Download OpenCV Android SDK 4.8.0+
   - Extract and copy to `app/src/main/opencv-sdk/`
   - See `app/src/main/cpp/OPENCV_SETUP.md` for details

3. **Add TensorFlow Lite model**:
   - Place your model as `app/src/main/assets/models/deepfake_detector.tflite`
   - See `app/src/main/assets/models/README.md` for model requirements

4. **Build the project**:
   ```bash
   ./gradlew assembleDebug
   ```

5. **Install on device**:
   ```bash
   adb install app/build/outputs/apk/debug/app-debug.apk
   ```

### Configuration

Edit `app/build.gradle.kts` for customization:

```kotlin
android {
    defaultConfig {
        // Minimum SDK: Android 7.0 (API 24)
        minSdk = 24

        // Target SDK: Android 14 (API 34)
        targetSdk = 34

        // NDK version
        ndkVersion = "25.2.9519653"
    }
}
```

## Detection Signals

The system analyzes multiple signals for deepfake detection:

1. **Facial Consistency** (35% weight)
   - Face boundary artifacts
   - Facial landmark stability
   - Skin texture coherence

2. **Temporal Coherence** (30% weight)
   - Frame-to-frame consistency
   - Motion patterns
   - Blinking frequency

3. **Biological Signals** (20% weight)
   - Eye blinking patterns
   - Head movement dynamics
   - Facial micro-expressions

4. **Texture Analysis** (15% weight)
   - Skin texture patterns
   - Compression artifacts
   - Color distribution

## Performance

| Metric | Target | Typical |
|--------|--------|---------|
| FPS | 15-30 | 20+ |
| Inference Time | <100ms | 50-80ms |
| Memory | <500MB | ~300MB |
| Model Size | <20MB | ~15MB |
| App Size | <50MB | ~40MB |

## Testing

```bash
# Run unit tests
./gradlew test

# Run instrumentation tests
./gradlew connectedAndroidTest
```

## Security & Privacy

- **No network permissions** in manifest
- **All processing on-device**
- **No data collection**
- **Camera frames processed in memory, never stored**

## License

MIT License - See LICENSE file for details.

## Contributing

1. Fork the repository
2. Create feature branch (`git checkout -b feature/amazing-feature`)
3. Commit changes (`git commit -m 'Add amazing feature'`)
4. Push to branch (`git push origin feature/amazing-feature`)
5. Open Pull Request

## Acknowledgments

- TensorFlow Lite team for mobile ML framework
- OpenCV for computer vision primitives
- CameraX for camera abstraction