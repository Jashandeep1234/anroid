# Add project specific ProGuard rules here.

# TensorFlow Lite
-keep class org.tensorflow.** { *; }
-keep class org.tensorflow.lite.** { *; }
-dontwarn org.tensorflow.**

# Keep native methods
-keepclasseswithmembernames class * {
    native <methods>;
}

# OpenCV
-keep class org.opencv.** { *; }
-dontwarn org.opencv.**

# Keep detection result data classes
-keep class com.sentinel.domain.** { *; }