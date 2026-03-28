#include "native_processor.h"
#include <android/log.h>

#define LOG_TAG "NativeProcessor"
#define LOGD(...) __android_log_print(ANDROID_LOG_DEBUG, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace sentinel {

NativeProcessor& NativeProcessor::getInstance() {
    static NativeProcessor instance;
    return instance;
}

NativeProcessor::NativeProcessor()
    : initialized_(false)
    , currentConfidence_(0.5f)
    , framesProcessed_(0) {
    currentSignals_.resize(4, 0.5f);
}

NativeProcessor::~NativeProcessor() {
    release();
}

bool NativeProcessor::initialize(const std::string& modelPath) {
    std::lock_guard<std::mutex> lock(mutex_);

    if (initialized_) {
        LOGD("Already initialized");
        return true;
    }

    try {
        // Initialize components
        faceDetector_ = std::make_unique<FaceDetector>();
        if (!faceDetector_->initialize()) {
            LOGE("Failed to initialize face detector");
            return false;
        }

        framePreprocessor_ = std::make_unique<FramePreprocessor>();
        if (!framePreprocessor_->initialize()) {
            LOGE("Failed to initialize frame preprocessor");
            return false;
        }

        inference_ = std::make_unique<TFLiteInference>();
        if (!inference_->initialize(modelPath)) {
            LOGE("Failed to initialize TFLite inference");
            return false;
        }

        signalFusion_ = std::make_unique<SignalFusion>();
        if (!signalFusion_->initialize()) {
            LOGE("Failed to initialize signal fusion");
            return false;
        }

        initialized_ = true;
        framesProcessed_ = 0;
        currentConfidence_ = 0.5f;

        LOGD("NativeProcessor initialized successfully");
        return true;

    } catch (const std::exception& e) {
        LOGE("Initialization error: %s", e.what());
        return false;
    }
}

void NativeProcessor::release() {
    std::lock_guard<std::mutex> lock(mutex_);

    if (!initialized_) {
        return;
    }

    faceDetector_.reset();
    framePreprocessor_.reset();
    inference_.reset();
    signalFusion_.reset();

    initialized_ = false;
    LOGD("NativeProcessor released");
}

std::vector<float> NativeProcessor::processFrame(const uint8_t* frameData, int width, int height) {
    std::lock_guard<std::mutex> lock(mutex_);

    std::vector<float> result(6, 0.0f);

    if (!initialized_) {
        LOGE("Processor not initialized");
        return result;
    }

    try {
        // Step 1: Detect faces
        auto faces = faceDetector_->detect(frameData, width, height);

        result[5] = static_cast<float>(faces.size()); // Face count

        if (faces.empty()) {
            // No faces detected - return neutral confidence
            result[0] = 0.5f;
            std::fill(result.begin() + 1, result.begin() + 5, 0.5f);
            return result;
        }

        // Step 2: Preprocess frames
        auto preprocessed = framePreprocessor_->preprocess(frameData, width, height, faces);

        // Step 3: Run inference
        auto rawSignals = inference_->run(preprocessed);

        // Step 4: Fuse signals
        currentSignals_ = signalFusion_->fuse(rawSignals, framesProcessed_);

        // Step 5: Calculate confidence
        currentConfidence_ = signalFusion_->computeConfidence(currentSignals_);

        // Update result
        result[0] = currentConfidence_;
        result[1] = currentSignals_[0]; // Facial consistency
        result[2] = currentSignals_[1]; // Temporal coherence
        result[3] = currentSignals_[2]; // Biological signals
        result[4] = currentSignals_[3]; // Texture analysis

        framesProcessed_++;

    } catch (const std::exception& e) {
        LOGE("Frame processing error: %s", e.what());
    }

    return result;
}

float NativeProcessor::getConfidence() const {
    return currentConfidence_;
}

std::string NativeProcessor::getUncertaintyExplanation() const {
    if (!initialized_ || !signalFusion_) {
        return "Processor not initialized";
    }
    return signalFusion_->getUncertaintyExplanation();
}

void NativeProcessor::resetState() {
    std::lock_guard<std::mutex> lock(mutex_);

    framesProcessed_ = 0;
    currentConfidence_ = 0.5f;
    std::fill(currentSignals_.begin(), currentSignals_.end(), 0.5f);

    if (signalFusion_) {
        signalFusion_->reset();
    }
}

bool NativeProcessor::isGpuAvailable() const {
    return inference_ && inference_->isGpuAvailable();
}

int NativeProcessor::getModelInputSize() const {
    return inference_ ? inference_->getInputSize() : 224;
}

} // namespace sentinel

// JNI Implementation
extern "C" {

JNIEXPORT jboolean JNICALL Java_com_sentinel_native_NativeBridge_initDetector(
    JNIEnv* env, jobject thiz, jstring modelPath) {

    const char* path = env->GetStringUTFChars(modelPath, nullptr);
    std::string pathStr(path);
    env->ReleaseStringUTFChars(modelPath, path);

    return static_cast<jboolean>(sentinel::NativeProcessor::getInstance().initialize(pathStr));
}

JNIEXPORT jfloatArray JNICALL Java_com_sentinel_native_NativeBridge_processFrame(
    JNIEnv* env, jobject thiz, jbyteArray frameData, jint width, jint height) {

    jsize len = env->GetArrayLength(frameData);
    jbyte* data = env->GetByteArrayElements(frameData, nullptr);

    auto result = sentinel::NativeProcessor::getInstance().processFrame(
        reinterpret_cast<const uint8_t*>(data), width, height);

    env->ReleaseByteArrayElements(frameData, data, JNI_ABORT);

    jfloatArray resultArray = env->NewFloatArray(result.size());
    env->SetFloatArrayRegion(resultArray, 0, result.size(), result.data());

    return resultArray;
}

JNIEXPORT jfloat JNICALL Java_com_sentinel_native_NativeBridge_getConfidence(
    JNIEnv* env, jobject thiz) {

    return sentinel::NativeProcessor::getInstance().getConfidence();
}

JNIEXPORT jstring JNICALL Java_com_sentinel_native_NativeBridge_getUncertaintyExplanation(
    JNIEnv* env, jobject thiz) {

    std::string explanation = sentinel::NativeProcessor::getInstance().getUncertaintyExplanation();
    return env->NewStringUTF(explanation.c_str());
}

JNIEXPORT void JNICALL Java_com_sentinel_native_NativeBridge_resetState(
    JNIEnv* env, jobject thiz) {

    sentinel::NativeProcessor::getInstance().resetState();
}

JNIEXPORT void JNICALL Java_com_sentinel_native_NativeBridge_releaseDetector(
    JNIEnv* env, jobject thiz) {

    sentinel::NativeProcessor::getInstance().release();
}

JNIEXPORT jboolean JNICALL Java_com_sentinel_native_NativeBridge_isGpuAvailable(
    JNIEnv* env, jobject thiz) {

    return static_cast<jboolean>(sentinel::NativeProcessor::getInstance().isGpuAvailable());
}

JNIEXPORT jint JNICALL Java_com_sentinel_native_NativeBridge_getModelInputSize(
    JNIEnv* env, jobject thiz) {

    return sentinel::NativeProcessor::getInstance().getModelInputSize();
}

}