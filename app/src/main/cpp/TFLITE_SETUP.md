# TensorFlow Lite Integration

## Required Setup

This project uses TensorFlow Lite for on-device deepfake detection inference.

### Add TensorFlow Lite Dependencies

The following dependencies are already included in `app/build.gradle.kts`:

```kotlin
implementation("org.tensorflow:tensorflow-lite:2.14.0")
implementation("org.tensorflow:tensorflow-lite-support:0.4.4")
implementation("org.tensorflow:tensorflow-lite-gpu:2.14.0")
implementation("org.tensorflow:tensorflow-lite-gpu-api:2.14.0")
```

### TensorFlow Lite C API

For native C++ inference, download the TensorFlow Lite C library:

1. **Download TFLite C Library**:
   - Build from source or download pre-built binaries
   - Place in: `app/src/main/tflite/`

2. **Directory Structure**:
   ```
   app/src/main/tflite/
   ├── include/
   │   └── tensorflow/lite/c/
   │       └── c_api.h
   └── libs/
       ├── arm64-v8a/
       │   └── libtensorflowlite_c.so
       └── armeabi-v7a/
           └── libtensorflowlite_c.so
   ```

### GPU Delegate

For GPU acceleration, include:

```
app/src/main/jniLibs/
├── arm64-v8a/
│   └── libtensorflowlite_gpu_delegate.so
└── armeabi-v7a/
    └── libtensorflowlite_gpu_delegate.so
```

## Model Optimization

### INT8 Quantization

The model should be quantized for efficient mobile inference:

```python
# Python script to quantize model
import tensorflow as tf

converter = tf.lite.TFLiteConverter.from_saved_model("model_path")
converter.optimizations = [tf.lite.Optimize.DEFAULT]
converter.target_spec.supported_types = [tf.int8]
converter.inference_input_type = tf.float32
converter.inference_output_type = tf.float32
tflite_model = converter.convert()

with open("deepfake_detector.tflite", "wb") as f:
    f.write(tflite_model)
```

### NNAPI Delegate

For devices supporting NNAPI (Android Neural Networks API):

```cpp
// In tflite_inference.cpp
#include <tensorflow/lite/delegates/nnapi/nnapi_delegate.h>

// Create NNAPI delegate
TfLiteDelegate* nnapi_delegate = TfLiteNnapiDelegateCreate(nullptr);
TfLiteInterpreterModifyGraphWithDelegate(interpreter, nnapi_delegate);
```

## Performance Tips

1. **Use GPU delegate when available**
2. **Set appropriate thread count** (typically 4 for mobile)
3. **Use INT8 quantized models**
4. **Batch processing for multiple frames**
5. **Warm up model on app start**