package com.ultron.assistant.device

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File

/**
 * Camera & Flashlight bridge handling photo capture, video recording, and Camera2 torch control
 * with graceful fallback if CAMERA runtime permission is denied.
 */
class CameraBridge(private val context: Context) {

    private val cameraManager by lazy {
        context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    }

    private var torchEnabled: Boolean = false

    fun hasCameraPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED

    fun capturePhoto(): Result<String> {
        if (hasCameraPermission()) {
            val captureResult = runCatching {
                val outDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                    ?: File(context.cacheDir, "camera").apply { mkdirs() }
                val photoFile = File(outDir, "ultron_photo_${System.currentTimeMillis()}.jpg")
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    photoFile
                )
                val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
                    putExtra(MediaStore.EXTRA_OUTPUT, uri)
                    addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                "Camera ready to capture photo"
            }
            if (captureResult.isSuccess) return captureResult
        }

        // Safe fallback that does not throw SecurityException when CAMERA permission is not granted
        val stillIntent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return runCatching {
            context.startActivity(stillIntent)
            "Opened Camera (photo mode)"
        }
    }

    fun recordVideo(): Result<String> {
        if (hasCameraPermission()) {
            val videoResult = runCatching {
                val outDir = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)
                    ?: File(context.cacheDir, "camera").apply { mkdirs() }
                val videoFile = File(outDir, "ultron_video_${System.currentTimeMillis()}.mp4")
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    videoFile
                )
                val intent = Intent(MediaStore.ACTION_VIDEO_CAPTURE).apply {
                    putExtra(MediaStore.EXTRA_OUTPUT, uri)
                    addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                "Video camera ready to record"
            }
            if (videoResult.isSuccess) return videoResult
        }

        val fallbackIntent = Intent(MediaStore.INTENT_ACTION_VIDEO_CAMERA).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return runCatching {
            context.startActivity(fallbackIntent)
            "Opened Camera (video mode)"
        }
    }

    fun toggleFlashlight(targetState: Boolean? = null): Result<String> {
        return runCatching {
            val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: error("Flashlight hardware unavailable")

            val newState = targetState ?: !torchEnabled
            cameraManager.setTorchMode(cameraId, newState)
            torchEnabled = newState
            if (newState) "Flashlight ON" else "Flashlight OFF"
        }
    }
}
