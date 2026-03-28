# OpenCV Android SDK Integration

## Required Setup

This project requires OpenCV Android SDK for face detection and preprocessing.

### Steps to Integrate OpenCV

1. **Download OpenCV Android SDK**:
   - Go to: https://opencv.org/releases/
   - Download OpenCV Android SDK (version 4.8.0 or later)

2. **Extract and Place SDK**:
   ```bash
   # Extract the downloaded archive
   # Copy the sdk directory to:
   app/src/main/opencv-sdk/
   ```

   The structure should be:
   ```
   app/src/main/opencv-sdk/
   └── native/
       └── jni/
           ├── include/
           │   └── opencv2/
           └── libs/
               ├── arm64-v8a/
               └── armeabi-v7a/
   ```

3. **Alternative: Use Gradle Dependency**:

   Add to `app/build.gradle.kts`:
   ```kotlin
   implementation("org.opencv:opencv:4.8.0")
   ```

### OpenCV Modules Used

- **core**: Core operations
- **imgproc**: Image preprocessing
- **objdetect**: Cascade classifier for face detection
- **dnn**: Deep neural network inference (optional)

### Haarcascade Files

Copy the required cascade files to:
```
app/src/main/assets/cascades/
├── haarcascade_frontalface_default.xml
├── haarcascade_eye.xml
└── haarcascade_smile.xml
```

These files are available in the OpenCV SDK at:
`opencv-sdk/etc/haarcascades/`

## Initialization Code

Add to `SentinelApp.kt`:
```kotlin
override fun onCreate() {
    super.onCreate()
    // Initialize OpenCV
    if (!OpenCVLoader.initDebug()) {
        Log.e("SentinelApp", "OpenCV initialization failed")
    }
}
```