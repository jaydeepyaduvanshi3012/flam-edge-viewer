package com.flam.edgeviewer

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.ImageFormat
import android.graphics.SurfaceTexture
import android.hardware.camera2.*
import android.media.ImageReader
import android.os.*
import android.view.*
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.flam.edgeviewer.gl.GLCameraView
import java.nio.ByteBuffer

class MainActivity : AppCompatActivity() {
    private lateinit var textureView: TextureView
    private lateinit var glView: GLCameraView
    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null
    private lateinit var cameraManager: CameraManager
    private var backgroundThread: HandlerThread? = null
    private var backgroundHandler: Handler? = null
    private var imageReader: ImageReader? = null
    private var applyCanny: Boolean = true
    private var rgbaBuffer: ByteBuffer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        textureView = findViewById(R.id.textureView)
        glView = findViewById(R.id.glView)
        cameraManager = getSystemService(CAMERA_SERVICE) as CameraManager

        textureView.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) { startCamera() }
            override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {}
            override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean { closeCamera(); return true }
            override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}
        }
    }

    override fun onResume() {
        super.onResume()
        startBackgroundThread()
        if (textureView.isAvailable) startCamera()
    }

    override fun onPause() {
        closeCamera()
        stopBackgroundThread()
        super.onPause()
    }

    private fun startBackgroundThread() {
        backgroundThread = HandlerThread("CameraBackground").also { it.start() }
        backgroundHandler = Handler(backgroundThread!!.looper)
    }

    private fun stopBackgroundThread() {
        backgroundThread?.quitSafely()
        try { backgroundThread?.join() } catch (_: InterruptedException) {}
        backgroundThread = null
        backgroundHandler = null
    }

    private fun startCamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA), 10)
            return
        }
        try {
            val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
                val characteristics = cameraManager.getCameraCharacteristics(id)
                val facing = characteristics.get(CameraCharacteristics.LENS_FACING)
                facing == CameraCharacteristics.LENS_FACING_BACK
            } ?: cameraManager.cameraIdList.first()

            cameraManager.openCamera(cameraId, object : CameraDevice.StateCallback() {
                override fun onOpened(device: CameraDevice) { cameraDevice = device; createPreviewSession() }
                override fun onDisconnected(device: CameraDevice) { device.close(); cameraDevice = null }
                override fun onError(device: CameraDevice, error: Int) { device.close(); cameraDevice = null }
            }, backgroundHandler)
        } catch (e: Exception) {
            Toast.makeText(this, "Failed to open camera: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun createPreviewSession() {
        val device = cameraDevice ?: return
        val texture = textureView.surfaceTexture ?: return
        val width = textureView.width.coerceAtLeast(640)
        val height = textureView.height.coerceAtLeast(480)
        texture.setDefaultBufferSize(width, height)
        val surface = Surface(texture)

        imageReader?.close()
        imageReader = ImageReader.newInstance(width, height, ImageFormat.YUV_420_888, 2)
        rgbaBuffer = ByteBuffer.allocateDirect(width * height * 4)
        imageReader?.setOnImageAvailableListener({ reader ->
            val image = reader.acquireLatestImage() ?: return@setOnImageAvailableListener
            val yPlane = image.planes[0]
            val yBuffer: ByteBuffer = yPlane.buffer
            val rowStride = yPlane.rowStride
            val contiguous = if (rowStride == width) {
                yBuffer
            } else {
                val tmp = ByteBuffer.allocateDirect(width * height)
                val src = ByteArray(rowStride)
                for (r in 0 until height) {
                    yBuffer.position(r * rowStride)
                    yBuffer.get(src, 0, rowStride)
                    tmp.put(src, 0, width)
                }
                tmp.flip()
                tmp
            }
            val out = rgbaBuffer ?: ByteBuffer.allocateDirect(width * height * 4).also { rgbaBuffer = it }
            NativeBridge.processFrameToRgbaInto(contiguous, width, height, applyCanny, out)
            glView.queueEvent { glView.updateFrame(width, height, out) }
            image.close()
        }, backgroundHandler)

        try {
            val requestBuilder = device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                addTarget(surface)
                addTarget(imageReader!!.surface)
                set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
            }
            device.createCaptureSession(listOf(surface, imageReader!!.surface), object : CameraCaptureSession.StateCallback() {
                override fun onConfigured(session: CameraCaptureSession) {
                    if (cameraDevice == null) return
                    captureSession = session
                    try { session.setRepeatingRequest(requestBuilder.build(), null, backgroundHandler) } catch (_: CameraAccessException) {}
                }
                override fun onConfigureFailed(session: CameraCaptureSession) { Toast.makeText(this@MainActivity, "Preview config failed", Toast.LENGTH_SHORT).show() }
            }, backgroundHandler)
        } catch (_: CameraAccessException) {}
    }

    private fun closeCamera() {
        imageReader?.close(); imageReader = null
        captureSession?.close(); captureSession = null
        cameraDevice?.close(); cameraDevice = null
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 10 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            if (textureView.isAvailable) startCamera()
        }
    }
}
