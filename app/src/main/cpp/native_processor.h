#pragma once

#include <jni.h>
#include <string>
#include <memory>
#include <mutex>
#include "face_detector.h"
#include "frame_preprocessor.h"
#include "tflite_inference.h"
#include "signal_fusion.h"

namespace sentinel {

/**
 * Main native processor that coordinates all detection components.
 */
class NativeProcessor {
public:
    static NativeProcessor& getInstance();

    bool initialize(const std::string& modelPath);
    void release();

    std::vector<float> processFrame(const uint8_t* frameData, int width, int height);
    float getConfidence() const;
    std::string getUncertaintyExplanation() const;
    void resetState();
    bool isGpuAvailable() const;
    int getModelInputSize() const;

private:
    NativeProcessor();
    ~NativeProcessor();
    NativeProcessor(const NativeProcessor&) = delete;
    NativeProcessor& operator=(const NativeProcessor&) = delete;

    bool initialized_;
    std::mutex mutex_;

    std::unique_ptr<FaceDetector> faceDetector_;
    std::unique_ptr<FramePreprocessor> framePreprocessor_;
    std::unique_ptr<TFLiteInference> inference_;
    std::unique_ptr<SignalFusion> signalFusion_;

    std::vector<float> currentSignals_;
    float currentConfidence_;
    int framesProcessed_;
};

// JNI helper functions
extern "C" {
    JNIEXPORT jboolean JNICALL Java_com_sentinel_native_NativeBridge_initDetector(JNIEnv* env, jobject thiz, jstring modelPath);
    JNIEXPORT jfloatArray JNICALL Java_com_sentinel_native_NativeBridge_processFrame(JNIEnv* env, jobject thiz, jbyteArray frameData, jint width, jint height);
    JNIEXPORT jfloat JNICALL Java_com_sentinel_native_NativeBridge_getConfidence(JNIEnv* env, jobject thiz);
    JNIEXPORT jstring JNICALL Java_com_sentinel_native_NativeBridge_getUncertaintyExplanation(JNIEnv* env, jobject thiz);
    JNIEXPORT void JNICALL Java_com_sentinel_native_NativeBridge_resetState(JNIEnv* env, jobject thiz);
    JNIEXPORT void JNICALL Java_com_sentinel_native_NativeBridge_releaseDetector(JNIEnv* env, jobject thiz);
    JNIEXPORT jboolean JNICALL Java_com_sentinel_native_NativeBridge_isGpuAvailable(JNIEnv* env, jobject thiz);
    JNIEXPORT jint JNICALL Java_com_sentinel_native_NativeBridge_getModelInputSize(JNIEnv* env, jobject thiz);
}

} // namespace sentinel