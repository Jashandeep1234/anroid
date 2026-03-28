"""
Script to create a simple deepfake detection TFLite model.
Run this to generate the model file.
"""

import tensorflow as tf
import numpy as np
import os

def create_deepfake_model():
    """
    Creates a simple CNN model for deepfake detection.
    Input: 224x224x3 RGB image
    Output: 4 signal scores (facial, temporal, biological, texture)
    """

    # Input layer
    inputs = tf.keras.Input(shape=(224, 224, 3), name='input_image')

    # Preprocessing (normalize to [-1, 1])
    x = tf.keras.layers.Rescaling(scale=1./127.5, offset=-1)(inputs)

    # Feature extraction backbone (simplified MobileNet-like)
    # Block 1
    x = tf.keras.layers.Conv2D(32, 3, strides=2, padding='same', name='conv1')(x)
    x = tf.keras.layers.BatchNormalization(name='bn1')(x)
    x = tf.keras.layers.Activation('relu', name='relu1')(x)

    # Block 2
    x = tf.keras.layers.DepthwiseConv2D(3, padding='same', name='dw_conv2')(x)
    x = tf.keras.layers.BatchNormalization(name='bn2')(x)
    x = tf.keras.layers.Activation('relu', name='relu2')(x)
    x = tf.keras.layers.Conv2D(64, 1, name='conv2')(x)
    x = tf.keras.layers.BatchNormalization(name='bn3')(x)
    x = tf.keras.layers.Activation('relu', name='relu3')(x)

    # Block 3
    x = tf.keras.layers.DepthwiseConv2D(3, strides=2, padding='same', name='dw_conv3')(x)
    x = tf.keras.layers.BatchNormalization(name='bn4')(x)
    x = tf.keras.layers.Activation('relu', name='relu4')(x)
    x = tf.keras.layers.Conv2D(128, 1, name='conv3')(x)
    x = tf.keras.layers.BatchNormalization(name='bn5')(x)
    x = tf.keras.layers.Activation('relu', name='relu5')(x)

    # Block 4
    x = tf.keras.layers.DepthwiseConv2D(3, padding='same', name='dw_conv4')(x)
    x = tf.keras.layers.BatchNormalization(name='bn6')(x)
    x = tf.keras.layers.Activation('relu', name='relu6')(x)
    x = tf.keras.layers.Conv2D(128, 1, name='conv4')(x)
    x = tf.keras.layers.BatchNormalization(name='bn7')(x)
    x = tf.keras.layers.Activation('relu', name='relu7')(x)

    # Block 5
    x = tf.keras.layers.DepthwiseConv2D(3, strides=2, padding='same', name='dw_conv5')(x)
    x = tf.keras.layers.BatchNormalization(name='bn8')(x)
    x = tf.keras.layers.Activation('relu', name='relu8')(x)
    x = tf.keras.layers.Conv2D(256, 1, name='conv5')(x)
    x = tf.keras.layers.BatchNormalization(name='bn9')(x)
    x = tf.keras.layers.Activation('relu', name='relu9')(x)

    # Block 6
    x = tf.keras.layers.DepthwiseConv2D(3, padding='same', name='dw_conv6')(x)
    x = tf.keras.layers.BatchNormalization(name='bn10')(x)
    x = tf.keras.layers.Activation('relu', name='relu10')(x)
    x = tf.keras.layers.Conv2D(256, 1, name='conv6')(x)
    x = tf.keras.layers.BatchNormalization(name='bn11')(x)
    x = tf.keras.layers.Activation('relu', name='relu11')(x)

    # Block 7
    x = tf.keras.layers.DepthwiseConv2D(3, strides=2, padding='same', name='dw_conv7')(x)
    x = tf.keras.layers.BatchNormalization(name='bn12')(x)
    x = tf.keras.layers.Activation('relu', name='relu12')(x)
    x = tf.keras.layers.Conv2D(512, 1, name='conv7')(x)
    x = tf.keras.layers.BatchNormalization(name='bn13')(x)
    x = tf.keras.layers.Activation('relu', name='relu13')(x)

    # Global pooling
    x = tf.keras.layers.GlobalAveragePooling2D(name='global_pool')(x)

    # Dense layers for feature processing
    x = tf.keras.layers.Dense(256, activation='relu', name='dense1')(x)
    x = tf.keras.layers.Dropout(0.3, name='dropout1')(x)
    x = tf.keras.layers.Dense(128, activation='relu', name='dense2')(x)
    x = tf.keras.layers.Dropout(0.2, name='dropout2')(x)

    # Multi-head outputs for different detection signals
    # Output 1: Facial consistency
    facial = tf.keras.layers.Dense(64, activation='relu', name='facial_hidden')(x)
    facial_out = tf.keras.layers.Dense(1, activation='sigmoid', name='facial_consistency')(facial)

    # Output 2: Temporal coherence
    temporal = tf.keras.layers.Dense(64, activation='relu', name='temporal_hidden')(x)
    temporal_out = tf.keras.layers.Dense(1, activation='sigmoid', name='temporal_coherence')(temporal)

    # Output 3: Biological signals
    biological = tf.keras.layers.Dense(64, activation='relu', name='biological_hidden')(x)
    biological_out = tf.keras.layers.Dense(1, activation='sigmoid', name='biological_signals')(biological)

    # Output 4: Texture analysis
    texture = tf.keras.layers.Dense(64, activation='relu', name='texture_hidden')(x)
    texture_out = tf.keras.layers.Dense(1, activation='sigmoid', name='texture_analysis')(texture)

    # Combine outputs
    model = tf.keras.Model(
        inputs=inputs,
        outputs=[facial_out, temporal_out, biological_out, texture_out],
        name='deepfake_detector'
    )

    return model


def convert_to_tflite(model, output_path):
    """Convert Keras model to TFLite format."""

    # Convert to concrete functions
    run_model = tf.function(lambda x: model(x))
    concrete_func = run_model.get_concrete_function(
        tf.TensorSpec(model.inputs[0].shape, model.inputs[0].dtype)
    )

    # Convert to TFLite
    converter = tf.lite.TFLiteConverter.from_concrete_functions([concrete_func])

    # Enable default optimizations
    converter.optimizations = [tf.lite.Optimize.DEFAULT]

    # Convert
    tflite_model = converter.convert()

    # Save
    os.makedirs(os.path.dirname(output_path), exist_ok=True)
    with open(output_path, 'wb') as f:
        f.write(tflite_model)

    print(f"Model saved to: {output_path}")
    print(f"Model size: {len(tflite_model) / 1024:.2f} KB")

    return tflite_model


def create_combined_output_model():
    """
    Alternative model with single combined output (4 values).
    This is easier to use in the app.
    """

    inputs = tf.keras.Input(shape=(224, 224, 3), name='input')

    # Normalize
    x = tf.keras.layers.Rescaling(scale=1./127.5, offset=-1)(inputs)

    # Lightweight CNN backbone
    x = tf.keras.layers.Conv2D(32, 3, strides=2, padding='same', activation='relu')(x)
    x = tf.keras.layers.BatchNormalization()(x)

    x = tf.keras.layers.DepthwiseConv2D(3, padding='same', activation='relu')(x)
    x = tf.keras.layers.BatchNormalization()(x)
    x = tf.keras.layers.Conv2D(64, 1, activation='relu')(x)
    x = tf.keras.layers.BatchNormalization()(x)

    x = tf.keras.layers.DepthwiseConv2D(3, strides=2, padding='same', activation='relu')(x)
    x = tf.keras.layers.BatchNormalization()(x)
    x = tf.keras.layers.Conv2D(128, 1, activation='relu')(x)
    x = tf.keras.layers.BatchNormalization()(x)

    x = tf.keras.layers.DepthwiseConv2D(3, padding='same', activation='relu')(x)
    x = tf.keras.layers.BatchNormalization()(x)
    x = tf.keras.layers.Conv2D(128, 1, activation='relu')(x)
    x = tf.keras.layers.BatchNormalization()(x)

    x = tf.keras.layers.DepthwiseConv2D(3, strides=2, padding='same', activation='relu')(x)
    x = tf.keras.layers.BatchNormalization()(x)
    x = tf.keras.layers.Conv2D(256, 1, activation='relu')(x)
    x = tf.keras.layers.BatchNormalization()(x)

    x = tf.keras.layers.GlobalAveragePooling2D()(x)

    x = tf.keras.layers.Dense(128, activation='relu')(x)
    x = tf.keras.layers.Dropout(0.3)(x)

    # Single output with 4 values
    outputs = tf.keras.layers.Dense(4, activation='sigmoid', name='signals')(x)

    model = tf.keras.Model(inputs=inputs, outputs=outputs, name='deepfake_detector_v2')

    return model


def main():
    print("=" * 50)
    print("Deepfake Detection Model Generator")
    print("=" * 50)

    # Create model
    print("\nCreating model...")
    model = create_combined_output_model()

    # Print model summary
    print("\nModel Architecture:")
    model.summary()

    # Test with dummy input
    print("\nTesting with dummy input...")
    dummy_input = np.random.rand(1, 224, 224, 3).astype(np.float32)
    output = model.predict(dummy_input, verbose=0)
    print(f"Output shape: {output.shape}")
    print(f"Sample output: {output[0]}")

    # Convert to TFLite
    print("\nConverting to TFLite...")
    output_path = "app/src/main/assets/models/deepfake_detector.tflite"
    convert_to_tflite(model, output_path)

    # Verify TFLite model
    print("\nVerifying TFLite model...")
    interpreter = tf.lite.Interpreter(model_path=output_path)
    interpreter.allocate_tensors()

    input_details = interpreter.get_input_details()
    output_details = interpreter.get_output_details()

    print(f"Input shape: {input_details[0]['shape']}")
    print(f"Output shape: {output_details[0]['shape']}")

    # Test inference
    interpreter.set_tensor(input_details[0]['index'], dummy_input)
    interpreter.invoke()
    tflite_output = interpreter.get_tensor(output_details[0]['index'])
    print(f"TFLite output: {tflite_output[0]}")

    print("\n" + "=" * 50)
    print("Model creation complete!")
    print("=" * 50)


if __name__ == "__main__":
    main()