# 🚀 EASIEST WAY TO RUN YOUR APP - Simple Steps

## **BEFORE YOU START**
1. ✅ Connect your Android phone with USB cable
2. ✅ On phone: Settings → Developer Options → USB Debugging (Turn ON)
3. ✅ When phone asks "Allow USB Debugging?", tap **YES**

---

## **METHOD 1: Using Android Studio (EASIEST) ⭐**

### **Step 1: Open Android Studio**
- Click Android Studio icon
- Wait for it to fully load (takes 1-2 minutes)

### **Step 2: Open Your Project**
- Top menu → File → Open
- Select folder: `c:\senti`
- Click OK
- **Wait 2-3 minutes** for it to load (you'll see progress at bottom)

### **Step 3: Make Sure Your Phone is Detected**
- Bottom right corner of Android Studio
- Look for your phone name (or "emulator-5554")
- If you don't see it, close/open Android Studio or unplug/replug phone

### **Step 4: Click the Green RUN Button**
- Top toolbar, look for green **▶ RUN** button
- OR press: **Shift + F10** on keyboard

### **Step 5: Select Your Device**
- Pop-up appears asking "Select Device"
- Click on your phone
- Click OK

### **Step 6: Wait 30 Seconds**
- App is installing...
- App will open automatically on your phone! 🎉

### **Step 7: Test It**
- You'll see camera preview with "SENTINEL" title
- Any permission popups? Tap **Allow**
- Point camera at a face
- Results appear! ✅

---

## **METHOD 2: Using Windows Commands (If Studio Doesn't Work)**

### **Step 1: Add ADB to Your Computer**

Open PowerShell and copy-paste this:

```powershell
$androidSdk = "C:\Users\Asus\AppData\Local\Android\Sdk\platform-tools"
$currentPath = [Environment]::GetEnvironmentVariable("Path", "User")
if ($currentPath -notlike "*$androidSdk*") {
    [Environment]::SetEnvironmentVariable("Path", "$currentPath;$androidSdk", "User")
    Write-Host "✅ DONE! Close PowerShell and reopen"
}
```

Then **close PowerShell completely** and **reopen** it.

### **Step 2: Copy This Entire Command**

```powershell
cd c:\senti; adb uninstall com.sentinel 2>$null; .\gradlew clean; .\gradlew assembleDebug; adb install app\build\outputs\apk\debug\app-debug.apk; adb shell am start -n com.sentinel/.MainActivity
```

### **Step 3: Paste in PowerShell**
- Right-click in PowerShell → Paste
- Press Enter
- **Wait 3-5 minutes** (it's building)

### **Step 4: Check Your Phone**
- When done, app launches automatically! 🎉

---

## **WHAT TO EXPECT**

### ✅ When App Opens:
```
1. "Allow camera permission?" → Tap YES
2. Black screen with SENTINEL title
3. Your face appears on camera
4. At bottom: Results like "80% Authentic"
5. Switch camera button (top right)
```

### ✅ If Stuck:
- Wait 2-3 minutes (it's working)
- Don't close anything
- Be patient! First run takes longer

---

## **QUICK TROUBLESHOOTING**

### ❌ "Can't find device"
**Solution:**
```
1. Unplug phone
2. Wait 5 seconds
3. Plug back in
4. Tap "Allow" on phone when asked
```

### ❌ "Build failed"
**Solution:**
```powershell
cd c:\senti
.\gradlew clean
# Wait 1 minute
.\gradlew assembleDebug
```

### ❌ "Installation failed"
**Solution:**
```powershell
adb uninstall com.sentinel
# Try installing again
```

### ❌ "ADB not found"
**Solution:**
```powershell
# Close PowerShell
# Reopen it
# Try again
```

---

## **SIMPLEST COMMAND (Copy & Paste)**

If using PowerShell method, just paste this one line:

```powershell
cd c:\senti; .\gradlew assembleDebug; adb install app\build\outputs\apk\debug\app-debug.apk; adb shell am start -n com.sentinel/.MainActivity
```

---

## **MY RECOMMENDATION**

✅ **Use Android Studio** (Method 1) - it's the easiest and most reliable!

1. Open Android Studio
2. Open project
3. Click green RUN button
4. Done! ✨

---

## **IMPORTANT CHECKS**

Before running, verify:
- ✅ Phone connected with USB
- ✅ USB Debugging enabled
- ✅ Phone asks for permission - tap YES
- ✅ Android Studio fully loaded
- ✅ Green RUN button visible

---

## **FOR QUICK UPDATE AFTER FIRST RUN**

After first successful run, next times just:

```powershell
cd c:\senti
.\gradlew assembleDebug
adb install app\build\outputs\apk\debug\app-debug.apk
adb shell am start -n com.sentinel/.MainActivity
```

Takes only 1-2 minutes!

---

## **QUESTIONS?**

If something doesn't work:
1. Close everything
2. Unplug phone (wait 5 seconds)
3. Plug back in
4. Try again
5. Tell me what error you see

You got this! 🚀
