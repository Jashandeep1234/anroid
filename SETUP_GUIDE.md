# Sentinel App - Complete Setup & Run Guide (Windows)

## ✅ PREREQUISITES CHECK

Your current setup:
- ✅ SDK Location: `C:\Users\Asus\AppData\Local\Android\Sdk`
- ✅ Gradle configured
- ✅ Java 17 configured

### You Need:
1. **Android Studio** (Hedgehog 2023.1.1+)
2. **Android SDK** (already installed)
3. **Physical Android Device** or **Android Emulator** (API 24+)
4. **USB Debugging Enabled** (if using physical device)

---

## 🚀 STEP 1: SETUP & PREREQUISITES (ONE-TIME)

### 1A. Install Android Studio (if not already installed)
```
Download from: https://developer.android.com/studio
Install normally
```

### 1B. Verify Android SDK is Installed
In PowerShell, run:
```powershell
$env:ANDROID_HOME
# Should show: C:\Users\Asus\AppData\Local\Android\Sdk
```

If not set, add to PowerShell profile:
```powershell
$profile
# Add this line to your profile:
$env:ANDROID_HOME = "C:\Users\Asus\AppData\Local\Android\Sdk"
```

### 1C. Install Required SDK Components
Open Android Studio → Tools → SDK Manager → Install:
- ✅ Android SDK Platform 34 (already installed)
- ✅ Android SDK Build-Tools 34.x
- ✅ Google Play services
- ✅ Emulator (if you don't have a physical device)

---

## 📱 STEP 2: PREPARE DEVICE/EMULATOR

### Option A: Use Physical Android Device (Recommended)
1. Connect Android device via USB
2. Enable **USB Debugging**:
   - Settings → Developer Options → USB Debugging (Enable)
3. Allow access on first connection prompt
4. Verify connection:
   ```powershell
   adb devices
   # Should list your device
   ```

### Option B: Use Android Emulator
1. Open Android Studio
2. Tools → Device Manager → Create New Device
3. Choose Pixel 6 (API 34)
4. Create and start the emulator
5. Wait for boot (2-3 minutes)

---

## 🎯 STEP 3: PREPARE TFLITE MODEL (IMPORTANT!)

The app requires a deepfake detection model:

### Option 1: Use Demo Mode (No Model Needed)
- App will work in heuristic/demo mode without a real model
- Creates dummy signals for testing UI

### Option 2: Add Real TFLite Model
1. Get your `deepfake_detector.tflite` model file
2. Create folder: `c:\senti\app\src\main\assets\models\`
3. Copy model file:
   ```powershell
   Copy-Item "path-to-model\deepfake_detector.tflite" `
     -Destination "c:\senti\app\src\main\assets\models\"
   ```

---

## 🔨 STEP 4: BUILD THE PROJECT

### 4A. Open Project in Android Studio
1. Open Android Studio
2. File → Open → Select `c:\senti` folder
3. Wait for Gradle sync (takes 1-2 min)

### 4B. Build from Command Line (Alternative)
In PowerShell (navigate to project root first):
```powershell
cd c:\senti

# Build debug APK
.\gradlew assembleDebug

# Output: c:\senti\app\build\outputs\apk\debug\app-debug.apk
```

Wait for build to complete (5-10 minutes first time).

---

## ▶️ STEP 5: RUN ON DEVICE/EMULATOR

### Option A: From Android Studio (Easiest)
1. Open Android Studio with project
2. Run → Run 'app' (or press Shift+F10)
3. Select your device/emulator
4. App launches automatically

### Option B: From Command Line
```powershell
cd c:\senti

# Build and run on connected device
.\gradlew installDebug
adb shell am start -n com.sentinel/.MainActivity

# Or install APK directly:
adb install app\build\outputs\apk\debug\app-debug.apk
adb shell am start -n com.sentinel/.MainActivity
```

---

## ✨ STEP 6: TEST THE APP

Once app launches:

1. ✅ **Camera Permission** → Grant permission
2. ✅ **Camera Preview** appears with "SENTINEL" title
3. ✅ **Point at face/video** → Detection starts
4. ✅ **Results show**:
   - Confidence score
   - Authenticity label
   - Signal breakdown (Facial, Temporal, etc.)

---

## 🐛 TROUBLESHOOTING

### Build Fails: "SDK not found"
```powershell
# Update local.properties with your SDK path
echo "sdk.dir=C:\Users\Asus\AppData\Local\Android\Sdk" | Out-File local.properties
```

### Build Fails: "Java 17 not found"
```powershell
# Android Studio uses bundled Java, should be automatic
# If not, go to: Tools → IDE Settings → Project Structure → JDK location
```

### "Permission denied" on device
```powershell
# Grant permissions manually:
adb shell pm grant com.sentinel android.permission.CAMERA
```

### App crashes on launch
```powershell
# Check logs:
adb logcat -s "Sentinel"
```

### Device not detected
```powershell
# Restart ADB:
adb kill-server
adb start-server
adb devices
```

### Emulator too slow
- Use GPU acceleration: Tools → Device Manager → Edit → Graphics → Hardware (GPU)
- Or use Genymotion (faster alternative)

---

## 📊 QUICK COMMAND REFERENCE

| Task | Command |
|------|---------|
| List devices | `adb devices` |
| Build debug | `.\gradlew assembleDebug` |
| Build release | `.\gradlew assembleRelease` |
| Install APK | `adb install app\build\outputs\apk\debug\app-debug.apk` |
| Launch app | `adb shell am start -n com.sentinel/.MainActivity` |
| View logs | `adb logcat -s "Sentinel"` |
| Clear app data | `adb shell pm clear com.sentinel` |
| Stop app | `adb shell am force-stop com.sentinel` |

---

## 📹 EXPECTED APP BEHAVIOR

✅ **Idle State**
- Camera preview active
- No faces detected message
- Switch camera button (top-right)

✅ **Detection Running**
- FPS counter (bottom)
- Live results appearing
- Confidence meter updating

✅ **Result Display**
- Authenticity label (Likely Authentic / Likely Manipulated)
- Confidence percentage
- 4 signal scores breakdown
- Refresh button at bottom

---

## 🎓 APP FEATURES TO TEST

1. **Camera Preview**: ✅ Should show clear video feed
2. **Camera Switching**: ✅ Tap camera icon to switch front/back
3. **Real-time Detection**: ✅ Results update as you move camera
4. **No Internet**: ✅ Works completely offline
5. **Privacy**: ✅ No data leaves device
6. **Performance**: ✅ Smooth 15+ FPS processing

---

## 💡 NEXT STEPS

1. **Test basic functionality** on emulator first
2. **Then test on physical device** for real camera performance
3. **Add real TFLite model** when ready (optional for testing)
4. **Fine-tune** detection signals if needed
5. **Release build** when satisfied: `.\gradlew assembleRelease`

---

## 📞 SUPPORT

- Check logcat for errors: `adb logcat`
- Verify device connection: `adb devices`
- Ensure API 24+ device
- Allow all permissions when prompted
