# Fix Installation Error: "Broken pipe (32)"

## Error Details
```
Error running 'app'
Installation failed due to: 'Broken pipe (32)'
```

## Quick Fixes (Try in Order)

### 🔧 FIX 1: Restart ADB (Most Common Solution)

Open PowerShell and run:

```powershell
# Kill ADB
adb kill-server

# Wait 2 seconds
Start-Sleep -Seconds 2

# Restart ADB
adb start-server

# Check devices
adb devices
```

**Expected Output:**
```
List of attached devices
emulator-5554          device
```

If devices appear, try again in Android Studio: `Shift + F10`

---

### 🔧 FIX 2: Clear Android Studio Cache

```powershell
# Use Android Studio menu:
File → Invalidate Caches → Invalidate and Restart

# OR manually:
rmdir "$env:USERPROFILE\.android" -Recurse -Force  # WARNING: Removes SDK data
```

---

### 🔧 FIX 3: Rebuild Project Clean

```powershell
cd c:\senti

# Deep clean
.\gradlew clean

# Wait 1-2 minutes, then rebuild
.\gradlew assembleDebug
```

---

### 🔧 FIX 4: Reconnect Device

**If using Physical Device:**
```
1. Unplug USB cable
2. Wait 10 seconds
3. Plug back in
4. Allow access permissions
5. Verify: adb devices (should show your phone)
```

**If using Emulator:**
```powershell
# Restart emulator
adb emu kill

# Wait 5 seconds, then:
# Tools → Device Manager → Start emulator

# Verify: adb devices
```

---

### 🔧 FIX 5: Uninstall Old App

```powershell
# Remove old installation
adb uninstall com.sentinel

# Then try running again
```

---

### 🔧 FIX 6: Manual APK Installation

```powershell
cd c:\senti

# Build fresh APK
.\gradlew clean
.\gradlew assembleDebug

# Install manually
adb install -r app\build\outputs\apk\debug\app-debug.apk

# Launch
adb shell am start -n com.sentinel/.MainActivity
```

---

### 🔧 FIX 7: Check Device Connection

```powershell
# List all devices
adb devices

# Get detailed device info
adb devices -l

# Test connection
adb shell echo "test"
```

**Expected: Should return "test"**

If fails, device connection is broken.

---

## Complete Fix Sequence (Copy & Paste)

Run this in PowerShell:

```powershell
# 1. Kill and restart ADB
Write-Host "Restarting ADB..." -ForegroundColor Green
adb kill-server
Start-Sleep -Seconds 2
adb start-server

# 2. Check devices
Write-Host "Checking devices..." -ForegroundColor Green
adb devices

# 3. Uninstall old app
Write-Host "Uninstalling old app..." -ForegroundColor Green
adb uninstall com.sentinel

# 4. Navigate to project
cd c:\senti

# 5. Clean build
Write-Host "Cleaning project..." -ForegroundColor Green
.\gradlew clean

# 6. Build fresh APK
Write-Host "Building APK..." -ForegroundColor Green
.\gradlew assembleDebug

# 7. Install fresh APK
Write-Host "Installing APK..." -ForegroundColor Green
adb install -r app\build\outputs\apk\debug\app-debug.apk

# 8. Launch app
Write-Host "Launching app..." -ForegroundColor Green
adb shell am start -n com.sentinel/.MainActivity

# 9. Show logs
Write-Host "Showing logs..." -ForegroundColor Green
adb logcat -s "Sentinel" | Select-Object -First 50
```

---

## Verify Device is Connected

```powershell
# Check if device/emulator is recognized
adb devices

# You should see:
# emulator-5554          device
# OR
# XXXXXXX                device
```

If you see **"offline"** or **"unauthorized"**:
- Physical Device: Tap "Allow" on permission popup
- Emulator: Restart emulator
- Both: Run `adb kill-server && adb start-server`

---

## Common Causes

| Issue | Solution |
|-------|----------|
| Device offline | Reconnect USB / Restart emulator |
| ADB crashed | `adb kill-server && adb start-server` |
| App already installed | `adb uninstall com.sentinel` |
| Corrupted APK | `.\gradlew clean && .\gradlew assembleDebug` |
| Wrong device selected | Check `adb devices` output |
| Storage full | Clear device cache: `adb shell pm clear com.sentinel` |

---

## If Still Failing

Run these diagnostics:

```powershell
# Show full error logs
adb logcat > logcat.txt

# Show device info
adb shell getprop

# Check free space
adb shell df

# Test basic connectivity
adb shell pm list packages

# Detailed error log
adb logcat -s "PackageManager" | Select-Object -First 100
```

---

## Check Device Requirements

```powershell
# Verify minimum Android version (API 24+)
adb shell getprop ro.build.version.sdk

# Should output: 24 or higher
```

If lower than 24, device is incompatible.

---

## Nuclear Option (If All Else Fails)

```powershell
# 1. Close Android Studio completely
# 2. Run this:

$adbPath = "$env:ANDROID_HOME\platform-tools\adb.exe"

# Kill all ADB processes
Get-Process adb -ErrorAction SilentlyContinue | Stop-Process -Force

# Start fresh
& $adbPath kill-server
Start-Sleep -Seconds 2
& $adbPath start-server

# Check
& $adbPath devices

# 3. Reopen Android Studio
# 4. Try again: Shift + F10
```

---

## Need More Help?

Share the output of:
```powershell
adb devices
adb logcat -s "PackageManager" -e ".*" | Select-Object -First 50
```
