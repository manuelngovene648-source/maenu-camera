
package com.maenu.camera

import androidx.camera.core.Camera
import androidx.camera.core.ImageCapture

class CameraControls(
    private val camera: Camera,
    private val imageCapture: ImageCapture
) {
    fun setExposure(index: Int) {
        val range = camera.cameraInfo
            .exposureState.exposureCompensationRange

        val safeIndex = index.coerceIn(
            range.lower,
            range.upper
        )

        camera.cameraControl
            .setExposureCompensationIndex(safeIndex)
    }

    fun setZoom(progress: Int) {
        val zoomState = camera.cameraInfo.zoomState.value
            ?: return

        val fraction = progress.coerceIn(0, 100) / 100f

        val ratio = zoomState.minZoomRatio +
            (zoomState.maxZoomRatio - zoomState.minZoomRatio) * fraction

        camera.cameraControl.setZoomRatio(ratio)
    }

    fun setFlash(enabled: Boolean) {
        imageCapture.flashMode = if (enabled) {
            ImageCapture.FLASH_MODE_ON
        } else {
            ImageCapture.FLASH_MODE_OFF
        }
    }
}
