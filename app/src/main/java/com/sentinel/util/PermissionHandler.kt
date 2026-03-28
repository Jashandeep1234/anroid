package com.sentinel.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat

/**
 * Handles camera permission requests.
 */
class PermissionHandler(private val activity: ComponentActivity) {

    private var _hasCameraPermission by mutableStateOf(
        ContextCompat.checkSelfPermission(
            activity,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    )

    val hasCameraPermission: Boolean
        get() = _hasCameraPermission

    private var onPermissionResult: ((Boolean) -> Unit)? = null

    private val permissionLauncher = activity.registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        _hasCameraPermission = isGranted
        onPermissionResult?.invoke(isGranted)
    }

    /**
     * Request camera permission.
     * @param onResult Callback when permission result is available
     */
    fun requestCameraPermission(onResult: (Boolean) -> Unit) {
        onPermissionResult = onResult

        when {
            _hasCameraPermission -> {
                onResult(true)
            }
            else -> {
                permissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }

    /**
     * Check if camera permission is granted.
     */
    fun checkCameraPermission(): Boolean {
        _hasCameraPermission = ContextCompat.checkSelfPermission(
            activity,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        return _hasCameraPermission
    }

    companion object {
        const val CAMERA_PERMISSION = Manifest.permission.CAMERA
    }
}

/**
 * Composable to remember permission state.
 */
@Composable
fun rememberPermissionState(
    activity: ComponentActivity,
    onPermissionResult: (Boolean) -> Unit = {}
): PermissionHandler {
    val handler = remember { PermissionHandler(activity) }

    return handler
}