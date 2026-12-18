
package com.maenu.camera

import androidx.camera.core.CameraInfo

data class CameraCapabilities(
    val hasFlash: Boolean,
    val minExposure: Int,
    val maxExposure: Int,
    val minZoom: Float,
    val maxZoom: Float
) {
    companion object {
        fun read(info: CameraInfo): CameraCapabilities {
            val exposureRange =
                info.exposureState.exposureCompensationRange

            val zoom = info.zoomState.value

            return CameraCapabilities(
                hasFlash = info.hasFlashUnit(),
                minExposure = exposureRange.lower,
                maxExposure = exposureRange.upper,
                minZoom = zoom?.minZoomRatio ?: 1f,
                maxZoom = zoom?.maxZoomRatio ?: 1f
            )
        }
    }

    fun description(): String {
        val flashText = if (hasFlash) {
            "Flash disponível"
        } else {
            "Sem flash nesta câmara"
        }

        return "$flashText • Zoom máximo: %.1fx".format(maxZoom)
    }
}
