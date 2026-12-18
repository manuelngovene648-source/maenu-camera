
package com.maenu.camera

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import android.widget.SeekBar
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {

    private lateinit var previewView: PreviewView
    private lateinit var statusText: TextView
    private lateinit var exposureSeekBar: SeekBar
    private lateinit var zoomSeekBar: SeekBar
    private lateinit var flashButton: Button
    private lateinit var switchButton: Button
    private lateinit var captureButton: Button

    private var cameraProvider: ProcessCameraProvider? = null
    private var currentCamera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var controls: CameraControls? = null

    private var useFrontCamera = false
    private var flashEnabled = false
    private var capabilities: CameraCapabilities? = null

    private val permissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                startCamera()
            } else {
                statusText.text =
                    "É necessário permitir o acesso à câmara."
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        previewView = findViewById(R.id.previewView)
        statusText = findViewById(R.id.statusText)
        exposureSeekBar = findViewById(R.id.exposureSeekBar)
        zoomSeekBar = findViewById(R.id.zoomSeekBar)
        flashButton = findViewById(R.id.flashButton)
        switchButton = findViewById(R.id.switchButton)
        captureButton = findViewById(R.id.captureButton)

        previewView.scaleType =
            PreviewView.ScaleType.FILL_CENTER

        configureButtons()
        checkPermission()
    }

    private fun configureButtons() {
        flashButton.setOnClickListener {
            val caps = capabilities

            if (caps == null || !caps.hasFlash) {
                statusText.text =
                    "O flash não está disponível nesta câmara."
                return@setOnClickListener
            }

            flashEnabled = !flashEnabled

            controls?.setFlash(flashEnabled)

            flashButton.text = if (flashEnabled) {
                getString(R.string.flash_on)
            } else {
                getString(R.string.flash_off)
            }
        }

        switchButton.setOnClickListener {
            useFrontCamera = !useFrontCamera
            flashEnabled = false
            flashButton.text = getString(R.string.flash_off)
            startCamera()
        }

        captureButton.setOnClickListener {
            takePhoto()
        }

        exposureSeekBar.setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {

                override fun onProgressChanged(
                    seekBar: SeekBar?,
                    progress: Int,
                    fromUser: Boolean
                ) {
                    if (!fromUser) return

                    val minimum =
                        capabilities?.minExposure ?: 0

                    controls?.setExposure(
                        minimum + progress
                    )
                }

                override fun onStartTrackingTouch(
                    seekBar: SeekBar?
                ) {}

                override fun onStopTrackingTouch(
                    seekBar: SeekBar?
                ) {}
            }
        )

        zoomSeekBar.setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {

                override fun onProgressChanged(
                    seekBar: SeekBar?,
                    progress: Int,
                    fromUser: Boolean
                ) {
                    if (fromUser) {
                        controls?.setZoom(progress)
                    }
                }

                override fun onStartTrackingTouch(
                    seekBar: SeekBar?
                ) {}

                override fun onStopTrackingTouch(
                    seekBar: SeekBar?
                ) {}
            }
        )
    }

    private fun checkPermission() {
        if (
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            startCamera()
        } else {
            permissionLauncher.launch(
                Manifest.permission.CAMERA
            )
        }
    }

    private fun startCamera() {
        statusText.text = "A iniciar a câmara..."

        val future =
            ProcessCameraProvider.getInstance(this)

        future.addListener(
            {
                try {
                    cameraProvider = future.get()
                    bindCamera()
                } catch (exception: Exception) {
                    statusText.text =
                        "Erro ao iniciar a câmara: ${exception.message}"
                }
            },
            ContextCompat.getMainExecutor(this)
        )
    }

    private fun bindCamera() {
        val provider = cameraProvider ?: return

        val selector = if (useFrontCamera) {
            CameraSelector.DEFAULT_FRONT_CAMERA
        } else {
            CameraSelector.DEFAULT_BACK_CAMERA
        }

        try {
            if (!provider.hasCamera(selector)) {
                statusText.text =
                    "Esta câmara não está disponível."
                return
            }

            provider.unbindAll()

            val resolutionSelector =
                ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY
                    )
                    .build()

            val preview = Preview.Builder()
                .setResolutionSelector(resolutionSelector)
                .build()

            val capture = ImageCapture.Builder()
                .setCaptureMode(
                    ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY
                )
                .setJpegQuality(
                    CameraSettings.JPEG_QUALITY
                )
                .setResolutionSelector(resolutionSelector)
                .build()

            preview.setSurfaceProvider(
                previewView.surfaceProvider
            )

            val camera = provider.bindToLifecycle(
                this,
                selector,
                preview,
                capture
            )

            currentCamera = camera
            imageCapture = capture

            capabilities =
                CameraCapabilities.read(camera.cameraInfo)

            controls = CameraControls(camera, capture)

            configureExposure()
            zoomSeekBar.progress =
                CameraSettings.INITIAL_ZOOM_PROGRESS

            flashEnabled = false
            controls?.setFlash(false)

            flashButton.isEnabled =
                capabilities?.hasFlash == true

            flashButton.text =
                getString(R.string.flash_off)

            statusText.text =
                capabilities?.description() ?: "Câmara pronta"

        } catch (exception: Exception) {
            statusText.text =
                "Não foi possível configurar a câmara: ${exception.message}"
        }
    }

    private fun configureExposure() {
        val caps = capabilities ?: return

        val range = caps.maxExposure - caps.minExposure

        exposureSeekBar.max = range.coerceAtLeast(0)
        exposureSeekBar.progress =
            (0 - caps.minExposure).coerceIn(0, range.coerceAtLeast(0))
    }

    private fun takePhoto() {
        val capture = imageCapture ?: run {
            statusText.text = "A câmara ainda não está pronta."
            return
        }

        captureButton.isEnabled = false
        statusText.text = "A guardar fotografia..."

        PhotoCapture(this).capture(capture) { result ->
            statusText.text = result
            captureButton.isEnabled = true
        }
    }

    override fun onDestroy() {
        cameraProvider?.unbindAll()
        currentCamera = null
        imageCapture = null
        super.onDestroy()
    }
}
