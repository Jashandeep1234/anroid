#pragma once

#include <vector>
#include <cstdint>

namespace sentinel {

/**
 * Represents a detected face with bounding box and landmarks.
 */
struct Face {
    float x, y, width, height;  // Bounding box
    float confidence;           // Detection confidence
    std::vector<float> landmarks; // Facial landmarks (x,y pairs)
};

/**
 * Face detector using OpenCV Cascade Classifier.
 * Detects and tracks faces in video frames.
 */
class FaceDetector {
public:
    FaceDetector();
    ~FaceDetector();

    bool initialize();
    void release();

    /**
     * Detect faces in RGBA frame.
     * @param frameData RGBA frame data
     * @param width Frame width
     * @param height Frame height
     * @return Vector of detected faces
     */
    std::vector<Face> detect(const uint8_t* frameData, int width, int height);

    /**
     * Set minimum face size for detection.
     */
    void setMinFaceSize(int size);

    /**
     * Set detection scale factor.
     */
    void setScaleFactor(float factor);

    /**
     * Enable face tracking for temporal coherence.
     */
    void enableTracking(bool enable);

private:
    void* cascadeClassifier_;  // cv::CascadeClassifier pointer
    void* tracker_;             // Face tracker pointer
    bool initialized_;
    int minFaceSize_;
    float scaleFactor_;
    bool trackingEnabled_;

    // Convert RGBA to grayscale for OpenCV
    std::vector<uint8_t> rgbaToGrayscale(const uint8_t* rgba, int width, int height);
};

} // namespace sentinel