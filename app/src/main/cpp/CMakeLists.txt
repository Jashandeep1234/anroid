# CMakeLists.txt for Sentinel
# Note: Native code is optional - the app works with pure Kotlin implementation
cmake_minimum_required(VERSION 3.22.1)

# This project can build without native code
# Native C++ implementation is optional for advanced features

# If you want to use native OpenCV/TFLite integration:
# 1. Download OpenCV Android SDK
# 2. Place it in app/src/main/opencv-sdk/
# 3. Uncomment the native build sections below

# Optional: Native build configuration
# project("sentinel_native")

# set(CMAKE_CXX_STANDARD 17)
# set(CMAKE_CXX_STANDARD_REQUIRED ON)

# Source files (uncomment to enable native build)
# file(GLOB_RECURSE NATIVE_SOURCES
#     "native_processor.cpp"
#     "face_detector.cpp"
#     "frame_preprocessor.cpp"
#     "tflite_inference.cpp"
#     "signal_fusion.cpp"
# )

# add_library(sentinel_native SHARED ${NATIVE_SOURCES})

# target_link_libraries(sentinel_native
#     android
#     log
# )