//package com.geekym.face_recognition_engage.Authentication
//
//import android.Manifest
//import android.annotation.SuppressLint
//import android.app.Activity
//import android.content.Intent
//import android.content.pm.PackageManager
//import android.graphics.*
//import android.media.Image
//import android.os.Build
//import android.os.Bundle
//import android.util.Size
//import android.view.View
//import android.widget.Button
//import android.widget.ImageView
//import androidx.annotation.RequiresApi
//import androidx.appcompat.app.AppCompatActivity
//import androidx.appcompat.widget.TooltipCompat
//import androidx.camera.core.*
//import androidx.camera.lifecycle.ProcessCameraProvider
//import androidx.camera.view.PreviewView
//import androidx.core.content.ContextCompat
//import com.geekym.face_recognition_engage.R
//import com.geekym.face_recognition_engage.SimilarityClassifier
//import com.google.common.util.concurrent.ListenableFuture
//import com.google.gson.Gson
//import com.google.mlkit.vision.common.InputImage
//import com.google.mlkit.vision.face.FaceDetection
//import com.google.mlkit.vision.face.FaceDetector
//import com.google.mlkit.vision.face.FaceDetectorOptions
//import com.pranavpandey.android.dynamic.toasts.DynamicToast
//import org.tensorflow.lite.Interpreter
//import java.io.ByteArrayOutputStream
//import java.io.FileInputStream
//import java.io.IOException
//import java.nio.ByteBuffer
//import java.nio.ByteOrder
//import java.nio.MappedByteBuffer
//import java.nio.ReadOnlyBufferException
//import java.nio.channels.FileChannel
//import java.util.concurrent.ExecutionException
//import java.util.concurrent.Executors
//
//class SignUp_First_Activity : AppCompatActivity() {
//
//    private lateinit var infoIcon: ImageView
//    private lateinit var nextButton: Button
//    private lateinit var addFaceButton: Button
//    private lateinit var previewView: PreviewView
//
//    private lateinit var detector: FaceDetector
//    private lateinit var tfLite: Interpreter
//    private lateinit var cameraProviderFuture: ListenableFuture<ProcessCameraProvider>
//
//    private val map = HashMap<String, SimilarityClassifier.Recognition>()
//    private var embeddings: Array<FloatArray>? = null
//    private val inputSize = 112
//    private val outputSize = 192
//    private val imageMean = 128.0f
//    private val imageStd = 128.0f
//    private val modelFile = "mobile_face_net.tflite"
//    private val myCameraRequestCode = 100
//
//    @RequiresApi(Build.VERSION_CODES.M)
//    override fun onCreate(savedInstanceState: Bundle?) {
//        super.onCreate(savedInstanceState)
//        setContentView(R.layout.activity_sign_up_first)
//
//        initialization()
//
//        addFaceButton.visibility = View.INVISIBLE
//
//        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
//            requestPermissions(arrayOf(Manifest.permission.CAMERA), myCameraRequestCode)
//        }
//
//        TooltipCompat.setTooltipText(infoIcon, "Bring your face in the camera frame to register your face")
//
//        nextButton.setOnClickListener {
//            if (map.containsKey("added")) {
//                val json = Gson().toJson(map)
//                intentNow(SignUp_Second_Activity::class.java, "Face_Embeddings", json, true)
//            } else {
//                DynamicToast.makeError(this, "Face not added").show()
//            }
//        }
//
//        addFaceButton.setOnClickListener { addFace() }
//
//        try {
//            tfLite = Interpreter(loadModelFile(this, modelFile))
//        } catch (e: IOException) {
//            e.printStackTrace()
//        }
//
//        val highAccuracyOpts = FaceDetectorOptions.Builder()
//            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
//            .build()
//        detector = FaceDetection.getClient(highAccuracyOpts)
//
//        cameraBind()
//    }
//
//    private fun recognizeImage(bitmap: Bitmap) {
//        runOnUiThread { addFaceButton.visibility = View.VISIBLE }
//
//        val imgData = ByteBuffer.allocateDirect(inputSize * inputSize * 3 * 4).apply {
//            order(ByteOrder.nativeOrder())
//            rewind()
//        }
//
//        val intValues = IntArray(inputSize * inputSize)
//        bitmap.getPixels(intValues, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
//
//        for (i in 0 until inputSize) {
//            for (j in 0 until inputSize) {
//                val pixelValue = intValues[i * inputSize + j]
//                imgData.putFloat((((pixelValue shr 16 and 0xFF) - imageMean) / imageStd))
//                imgData.putFloat((((pixelValue shr 8 and 0xFF) - imageMean) / imageStd))
//                imgData.putFloat(((pixelValue and 0xFF) - imageMean) / imageStd)
//            }
//        }
//
//        val inputArray = arrayOf<Any>(imgData)
//        val outputMap = HashMap<Int, Any>()
//        embeddings = Array(1) { FloatArray(outputSize) }
//        outputMap[0] = embeddings!!
//
//        tfLite.runForMultipleInputsOutputs(inputArray, outputMap)
//    }
//
//    private fun addFace() {
//        map.clear()
//        val result = SimilarityClassifier.Recognition("0", "", -1f)
//        result.extra = embeddings
//        map["added"] = result
//
//        DynamicToast.make(this, "Face added successfully",
//            ContextCompat.getColor(this, R.color.white),
//            ContextCompat.getColor(this, R.color.green_desat)).show()
//    }
//
//    private fun cameraBind() {
//        cameraProviderFuture = ProcessCameraProvider.getInstance(this)
//        previewView = findViewById(R.id.previewView)
//        cameraProviderFuture.addListener({
//            try {
//                val cameraProvider = cameraProviderFuture.get()
//                bindPreview(cameraProvider)
//            } catch (e: Exception) {
//                e.printStackTrace()
//            }
//        }, ContextCompat.getMainExecutor(this))
//    }
//
//    @SuppressLint("UnsafeOptInUsageError")
//    private fun bindPreview(cameraProvider: ProcessCameraProvider) {
//        val preview = Preview.Builder().build().also {
//            it.setSurfaceProvider(previewView.surfaceProvider)
//        }
//
//        val cameraSelector = CameraSelector.Builder()
//            .requireLensFacing(CameraSelector.LENS_FACING_FRONT)
//            .build()
//
//        val imageAnalysis = ImageAnalysis.Builder()
//            .setTargetResolution(Size(640, 480))
//            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
//            .build()
//
//        val executor = Executors.newSingleThreadExecutor()
//        imageAnalysis.setAnalyzer(executor) { imageProxy ->
//            val mediaImage = imageProxy.image
//            if (mediaImage != null) {
//                val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
//                detector.process(image)
//                    .addOnSuccessListener { faces ->
//                        if (faces.isNotEmpty()) {
//                            val face = faces[0]
//                            val frameBmp = toBitmap(mediaImage)
//                            val rot = imageProxy.imageInfo.rotationDegrees
//                            val frameBmpRotated = rotateBitmap(frameBmp, rot, false)
//
//                            val boundingBox = RectF(face.boundingBox)
//                            var croppedFace = getCropBitmapByCPU(frameBmpRotated, boundingBox)
//                            croppedFace = rotateBitmap(croppedFace, 0, true)
//
//                            val scaled = getResizedBitmap(croppedFace, 112, 112)
//                            recognizeImage(scaled)
//                        } else {
//                            runOnUiThread { addFaceButton.visibility = View.INVISIBLE }
//                        }
//                    }
//                    .addOnCompleteListener { imageProxy.close() }
//            }
//        }
//        cameraProvider.bindToLifecycle(this, cameraSelector, imageAnalysis, preview)
//    }
//
//    // --- Bitmap Utilities ---
//
//    private fun getResizedBitmap(bm: Bitmap, newWidth: Int, newHeight: Int): Bitmap {
//        val width = bm.width
//        val height = bm.height
//        val matrix = Matrix().apply {
//            postScale(newWidth.toFloat() / width, newHeight.toFloat() / height)
//        }
//        val resizedBitmap = Bitmap.createBitmap(bm, 0, 0, width, height, matrix, false)
//        if (resizedBitmap != bm) bm.recycle()
//        return resizedBitmap
//    }
//
//    private fun getCropBitmapByCPU(source: Bitmap, cropRectF: RectF): Bitmap {
//        val resultBitmap = Bitmap.createBitmap(cropRectF.width().toInt(), cropRectF.height().toInt(), Bitmap.Config.ARGB_8888)
//        val canvas = Canvas(resultBitmap)
//        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply { color = Color.WHITE }
//
//        canvas.drawRect(RectF(0f, 0f, cropRectF.width(), cropRectF.height()), paint)
//        val matrix = Matrix().apply { postTranslate(-cropRectF.left, -cropRectF.top) }
//        canvas.drawBitmap(source, matrix, paint)
//
//        if (!source.isRecycled) source.recycle()
//        return resultBitmap
//    }
//
//    private fun rotateBitmap(bitmap: Bitmap, rotationDegrees: Int, flipX: Boolean): Bitmap {
//        val matrix = Matrix().apply {
//            postRotate(rotationDegrees.toFloat())
//            postScale(if (flipX) -1.0f else 1.0f, 1.0f)
//        }
//        val rotatedBitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
//        if (rotatedBitmap != bitmap) bitmap.recycle()
//        return rotatedBitmap
//    }
//
//    private fun toBitmap(image: Image): Bitmap {
//        val nv21 = yuv420888ToNV21(image)
//        val yuvImage = YuvImage(nv21, ImageFormat.NV21, image.width, image.height, null)
//        val out = ByteArrayOutputStream()
//        yuvImage.compressToJpeg(Rect(0, 0, yuvImage.width, yuvImage.height), 75, out)
//        val imageBytes = out.toByteArray()
//        return BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
//    }
//
//    private fun yuv420888ToNV21(image: Image): ByteArray {
//        val width = image.width
//        val height = image.height
//        val ySize = width * height
//        val uvSize = width * height / 4
//        val nv21 = ByteArray(ySize + uvSize * 2)
//
//        val yBuffer = image.planes[0].buffer
//        val uBuffer = image.planes[1].buffer
//        val vBuffer = image.planes[2].buffer
//
//        val rowStride = image.planes[0].rowStride
//        var pos = 0
//
//        if (rowStride == width) {
//            yBuffer.get(nv21, 0, ySize)
//            pos += ySize
//        } else {
//            for (row in 0 until height) {
//                yBuffer.position(row * rowStride)
//                yBuffer.get(nv21, pos, width)
//                pos += width
//            }
//        }
//
//        val uvRowStride = image.planes[2].rowStride
//        val pixelStride = image.planes[2].pixelStride
//
//        for (row in 0 until height / 2) {
//            for (col in 0 until width / 2) {
//                val vuPos = col * pixelStride + row * uvRowStride
//                nv21[pos++] = vBuffer.get(vuPos)
//                nv21[pos++] = uBuffer.get(vuPos)
//            }
//        }
//        return nv21
//    }
//
//    private fun intentNow(targetActivity: Class<*>, key: String, value: String, hasExtra: Boolean) {
//        val intent = Intent(this, targetActivity)
//        if (hasExtra) intent.putExtra(key, value)
//        startActivity(intent)
//        finish()
//    }
//
//    private fun initialization() {
//        infoIcon = findViewById(R.id.info_icon)
//        nextButton = findViewById(R.id.next)
//        addFaceButton = findViewById(R.id.addButton)
//    }
//
//    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
//        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
//        if (requestCode == myCameraRequestCode) {
//            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
//                DynamicToast.makeSuccess(this, "Camera permission granted").show()
//            } else {
//                DynamicToast.makeError(this, "Camera permission denied").show()
//                intentNow(SignIn_Activity::class.java, "", "", false)
//            }
//        }
//    }
//
//    @Throws(IOException::class)
//    private fun loadModelFile(activity: Activity, modelFile: String): MappedByteBuffer {
//        val fileDescriptor = activity.assets.openFd(modelFile)
//        val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
//        val fileChannel = inputStream.channel
//        return fileChannel.map(FileChannel.MapMode.READ_ONLY, fileDescriptor.startOffset, fileDescriptor.declaredLength)
//    }
//}

package com.geekym.face_recognition_engage.Authentication

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.*
import android.media.Image
import android.os.Build
import android.os.Bundle
import android.util.Size
import android.view.View
import android.widget.Button
import android.widget.ImageView
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.TooltipCompat
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import com.geekym.face_recognition_engage.R
import com.geekym.face_recognition_engage.SimilarityClassifier
import com.google.common.util.concurrent.ListenableFuture
import com.google.gson.Gson
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.pranavpandey.android.dynamic.toasts.DynamicToast
import org.tensorflow.lite.Interpreter
import java.io.ByteArrayOutputStream
import java.io.FileInputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import java.util.concurrent.Executors

class SignUp_First_Activity : AppCompatActivity() {

    private lateinit var infoIcon: ImageView
    private lateinit var nextButton: Button
    private lateinit var addFaceButton: Button
    private lateinit var previewView: PreviewView

    private lateinit var detector: FaceDetector
    private lateinit var tfLite: Interpreter
    private lateinit var cameraProviderFuture: ListenableFuture<ProcessCameraProvider>

    private val map = HashMap<String, SimilarityClassifier.Recognition>()
    private var embeddings: Array<FloatArray>? = null
    private val inputSize = 112
    private val outputSize = 192
    private val imageMean = 128.0f
    private val imageStd = 128.0f
    private val modelFile = "mobile_face_net.tflite"
    private val myCameraRequestCode = 100

    @RequiresApi(Build.VERSION_CODES.M)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sign_up_first)

        initialization()
        addFaceButton.visibility = View.INVISIBLE

        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.CAMERA), myCameraRequestCode)
        }

        TooltipCompat.setTooltipText(infoIcon, "Bring your face in the camera frame to register your face")

        nextButton.setOnClickListener {
            if (map.containsKey("added")) {
                val json = Gson().toJson(map)
                intentNow(SignUp_Second_Activity::class.java, "Face_Embeddings", json, true)
            } else {
                DynamicToast.makeError(this, "Face not added").show()
            }
        }

        addFaceButton.setOnClickListener { addFace() }

        try {
            tfLite = Interpreter(loadModelFile(this, modelFile))
        } catch (e: IOException) {
            e.printStackTrace()
        }

        detector = FaceDetection.getClient(FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
            .build())

        cameraBind()
    }

    private fun recognizeImage(bitmap: Bitmap) {
        runOnUiThread { addFaceButton.visibility = View.VISIBLE }

        val imgData = ByteBuffer.allocateDirect(inputSize * inputSize * 3 * 4).apply {
            order(ByteOrder.nativeOrder())
            rewind()
        }

        val intValues = IntArray(inputSize * inputSize)
        bitmap.getPixels(intValues, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)

        for (i in 0 until inputSize) {
            for (j in 0 until inputSize) {
                val pixelValue = intValues[i * inputSize + j]
                imgData.putFloat(((pixelValue shr 16 and 0xFF) - imageMean) / imageStd)
                imgData.putFloat(((pixelValue shr 8 and 0xFF) - imageMean) / imageStd)
                imgData.putFloat(((pixelValue and 0xFF) - imageMean) / imageStd)
            }
        }

        embeddings = Array(1) { FloatArray(outputSize) }
        val outputMap = mutableMapOf<Int, Any>(0 to embeddings!!)
        tfLite.runForMultipleInputsOutputs(arrayOf<Any>(imgData), outputMap)
    }

    private fun addFace() {
        map.clear()
        val result = SimilarityClassifier.Recognition("0", "", -1f)
        result.extra = embeddings
        map["added"] = result

        DynamicToast.make(this, "Face added successfully",
            ContextCompat.getColor(this, R.color.white),
            ContextCompat.getColor(this, R.color.green_desat)).show()
    }

    private fun cameraBind() {
        cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                bindPreview(cameraProvider)
            } catch (e: Exception) { e.printStackTrace() }
        }, ContextCompat.getMainExecutor(this))
    }

    @SuppressLint("UnsafeOptInUsageError")
    private fun bindPreview(cameraProvider: ProcessCameraProvider) {
        val preview = Preview.Builder().build().also {
            it.setSurfaceProvider(previewView.surfaceProvider)
        }

        val cameraSelector = CameraSelector.Builder()
            .requireLensFacing(CameraSelector.LENS_FACING_FRONT)
            .build()

        val imageAnalysis = ImageAnalysis.Builder()
            .setTargetResolution(Size(640, 480))
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()

        imageAnalysis.setAnalyzer(Executors.newSingleThreadExecutor()) { imageProxy ->
            val mediaImage = imageProxy.image
            if (mediaImage != null) {
                val rot = imageProxy.imageInfo.rotationDegrees
                val image = InputImage.fromMediaImage(mediaImage, rot)
                detector.process(image)
                    .addOnSuccessListener { faces ->
                        if (faces.isNotEmpty()) {
                            // 1. Convert to Bitmap (Quality 75)
                            val frameBmp = toBitmap(mediaImage)

                            // 2. Initial Rotation
                            val frameBmpRotated = rotateBitmap(frameBmp, rot, false)

                            // 3. Canvas-based Crop
                            val boundingBox = RectF(faces[0].boundingBox)
                            val croppedFace = getCropBitmapByCPU(frameBmpRotated, boundingBox)

                            // 4. Mirror Flip (Essential for Front Camera Sync)
                            val finalizedFace = rotateBitmap(croppedFace, 0, true)

                            // 5. Resize and Recognize
                            val scaled = getResizedBitmap(finalizedFace, 112, 112)
                            recognizeImage(scaled)
                        } else {
                            runOnUiThread { addFaceButton.visibility = View.INVISIBLE }
                        }
                    }
                    .addOnCompleteListener { imageProxy.close() }
            } else {
                imageProxy.close()
            }
        }
        cameraProvider.bindToLifecycle(this, cameraSelector, imageAnalysis, preview)
    }

    // --- Utilities (Now matching Scanner exactly) ---

    private fun getCropBitmapByCPU(source: Bitmap, cropRectF: RectF): Bitmap {
        val resultBitmap = Bitmap.createBitmap(
            cropRectF.width().toInt().coerceAtLeast(1),
            cropRectF.height().toInt().coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(resultBitmap)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply { color = Color.WHITE }
        canvas.drawRect(RectF(0f, 0f, cropRectF.width(), cropRectF.height()), paint)
        val matrix = Matrix().apply { postTranslate(-cropRectF.left, -cropRectF.top) }
        canvas.drawBitmap(source, matrix, paint)
        if (!source.isRecycled) source.recycle()
        return resultBitmap
    }

    private fun rotateBitmap(bitmap: Bitmap, rotationDegrees: Int, flipX: Boolean): Bitmap {
        val matrix = Matrix().apply {
            postRotate(rotationDegrees.toFloat())
            postScale(if (flipX) -1.0f else 1.0f, 1.0f)
        }
        val rotatedBitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotatedBitmap != bitmap) bitmap.recycle()
        return rotatedBitmap
    }

    private fun toBitmap(image: Image): Bitmap {
        val yuvImage = YuvImage(yuv420888ToNV21(image), ImageFormat.NV21, image.width, image.height, null)
        val out = ByteArrayOutputStream()
        yuvImage.compressToJpeg(Rect(0, 0, image.width, image.height), 75, out)
        return BitmapFactory.decodeByteArray(out.toByteArray(), 0, out.size())
    }

    private fun yuv420888ToNV21(image: Image): ByteArray {
        val yBuffer = image.planes[0].buffer
        val vBuffer = image.planes[2].buffer
        val uBuffer = image.planes[1].buffer
        val ySize = yBuffer.remaining()
        val vSize = vBuffer.remaining()
        val uSize = uBuffer.remaining()
        val nv21 = ByteArray(ySize + uSize + vSize)
        yBuffer.get(nv21, 0, ySize)
        vBuffer.get(nv21, ySize, vSize)
        uBuffer.get(nv21, ySize + vSize, uSize)
        return nv21
    }

    private fun getResizedBitmap(bm: Bitmap, newWidth: Int, newHeight: Int): Bitmap {
        val resized = Bitmap.createScaledBitmap(bm, newWidth, newHeight, true)
        if (resized != bm) bm.recycle()
        return resized
    }

    private fun initialization() {
        infoIcon = findViewById(R.id.info_icon)
        nextButton = findViewById(R.id.next)
        addFaceButton = findViewById(R.id.addButton)
        previewView = findViewById(R.id.previewView)
        cameraProviderFuture = ProcessCameraProvider.getInstance(this)
    }

    private fun intentNow(targetActivity: Class<*>, key: String, value: String, hasExtra: Boolean) {
        val intent = Intent(this, targetActivity)
        if (hasExtra) intent.putExtra(key, value)
        startActivity(intent)
        finish()
    }

    private fun loadModelFile(activity: Activity, modelFile: String): MappedByteBuffer {
        val fileDescriptor = activity.assets.openFd(modelFile)
        val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
        val fileChannel = inputStream.channel
        return fileChannel.map(FileChannel.MapMode.READ_ONLY, fileDescriptor.startOffset, fileDescriptor.declaredLength)
    }
}