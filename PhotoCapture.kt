
package com.maenu.camera

import android.content.ContentValues
import android.content.Context
import android.provider.MediaStore
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PhotoCapture(
    private val context: Context
) {
    fun capture(
        imageCapture: ImageCapture,
        onResult: (String) -> Unit
    ) {
        val timestamp = SimpleDateFormat(
            "yyyyMMdd_HHmmss",
            Locale.US
        ).format(Date())

        val values = ContentValues().apply {
            put(
                MediaStore.MediaColumns.DISPLAY_NAME,
                CameraSettings.PHOTO_PREFIX + timestamp + ".jpg"
            )
            put(
                MediaStore.MediaColumns.MIME_TYPE,
                "image/jpeg"
            )
            put(
                MediaStore.MediaColumns.RELATIVE_PATH,
                CameraSettings.PHOTO_FOLDER
            )
            put(
                MediaStore.MediaColumns.IS_PENDING,
                1
            )
        }

        val outputOptions =
            ImageCapture.OutputFileOptions.Builder(
                context.contentResolver,
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                values
            ).build()

        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {

                override fun onImageSaved(
                    output: ImageCapture.OutputFileResults
                ) {
                    output.savedUri?.let { uri ->
                        val completedValues = ContentValues().apply {
                            put(
                                MediaStore.MediaColumns.IS_PENDING,
                                0
                            )
                        }

                        context.contentResolver.update(
                            uri,
                            completedValues,
                            null,
                            null
                        )
                    }

                    onResult("Fotografia guardada em Pictures/MÆNÜ")
                }

                override fun onError(
                    exception: ImageCaptureException
                ) {
                    onResult(
                        "Erro ao fotografar: ${exception.message}"
                    )
                }
            }
        )
    }
}
