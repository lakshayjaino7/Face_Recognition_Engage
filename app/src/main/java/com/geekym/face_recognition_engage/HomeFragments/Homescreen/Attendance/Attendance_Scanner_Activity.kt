
package com.geekym.face_recognition_engage.HomeFragments.Homescreen.Attendance

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.*
import android.media.Image
import android.net.ConnectivityManager
import android.os.Build
import android.os.Bundle
import android.util.Pair
import android.util.Size
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import com.geekym.face_recognition_engage.R
import com.geekym.face_recognition_engage.SimilarityClassifier
import com.geekym.face_recognition_engage.Users
import com.google.common.util.concurrent.ListenableFuture
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.pranavpandey.android.dynamic.toasts.DynamicToast
import org.tensorflow.lite.Interpreter
import java.io.ByteArrayOutputStream
import java.io.FileInputStream
import java.io.IOException
import java.io.Serializable
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.Executors

// Keeping your Attendance Data Class as is...
data class Attendance(
    var userId: String? = null,
    var checkInTime: String? = null,
    var isCheckedIn: Boolean? = false,
    var checkOutTime: String? = null,
    var isCheckedOut: Boolean? = false,
    @get:PropertyName("isCheckInApproved") @set:PropertyName("isCheckInApproved")
    var isCheckInApproved: Boolean? = false,
    @get:PropertyName("isCheckOutApproved") @set:PropertyName("isCheckOutApproved")
    var isCheckOutApproved: Boolean? = false,
    var time: String? = null,
    var id: String? = null,
    var name: String? = null,
    var email: String? = null,
    var phone: String? = null,
    var embeddings: String? = null,
    var status: String? = null,
    var purpose: String? = null,
    var vehicleNumber: String? = null
) : Serializable

class Attendance_Scanner_Activity : AppCompatActivity() {

    private lateinit var faceStatus: TextView
    private lateinit var detector: FaceDetector
    private lateinit var cameraProviderFuture: ListenableFuture<ProcessCameraProvider>
    private lateinit var previewView: PreviewView
    private lateinit var tfLite: Interpreter
    private lateinit var reference: DatabaseReference

    private var userID = ""
    private val inputSize = 112
    private val outputSize = 192
    private val imageMean = 128.0f
    private val imageStd = 128.0f
    private val modelFile = "mobile_face_net.tflite"
    private val myCameraRequestCode = 100

    private var embeddings: Array<FloatArray>? = null
    private val global = HashMap<String, SimilarityClassifier.Recognition>()
    private var isProcessing = false
    private var isModelLoaded = false

    @RequiresApi(Build.VERSION_CODES.M)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_attendance_scanner)

        initialization()
        userID = FirebaseAuth.getInstance().currentUser?.uid.toString()

        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.CAMERA), myCameraRequestCode)
        }

        loadUserEmbeddings()

        try {
            tfLite = Interpreter(loadModelFile(this, modelFile))
            isModelLoaded = true
        } catch (e: IOException) { e.printStackTrace() }

        detector = FaceDetection.getClient(FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
            .build())

        cameraBind()
    }

    private fun loadUserEmbeddings() {
        reference.child("Users").child(userID).child("embeddings")
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val embStr = snapshot.value?.toString() ?: ""
                    if (embStr.isNotEmpty()) {
                        val retrievedMap = stringToMap(embStr)
                        global.clear()
                        val embedding = retrievedMap["added"]
                        if (embedding != null) {
                            global[userID] = embedding
                        } else {
                            runOnUiThread { faceStatus.text = "Error: No Face Data Found" }
                        }
                    } else {
                        runOnUiThread { faceStatus.text = "Error: No Face Data Found" }
                    }
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }
    // ... (keep your existing imports and class setup)

    @SuppressLint("SetTextI18n")
    private fun recognizeImage(bitmap: Bitmap) {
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
        val outputMap = mutableMapOf<Int, Any>()
        outputMap[0] = embeddings!!

        tfLite.runForMultipleInputsOutputs(arrayOf<Any>(imgData), outputMap)

        if (global.isNotEmpty()) {
            val currentEmb = embeddings!![0]
            val nearest = findNearest(currentEmb)

            val matchedName = nearest[0].first
            val distance = nearest[0].second

            // LOG: Helpful for tuning. 1.0 is usually the "sweet spot"
            android.util.Log.d("FaceDebug", "Matched With: $matchedName | Distance: $distance")

            runOnUiThread {
                // Check 1: Distance must be below threshold (similarity)
                // Check 2: The ID found must match the logged-in UserID (identity)
                if (distance < 0.35f) {
                    faceStatus.text = "Verified"
                    if (isConnected && !isProcessing) {
                        isProcessing = true
                        checkUserStatusAndStartListener()
                    }
                } else {
                    // Show distance in UI temporarily to help you calibrate
                    faceStatus.text = "Not Recognized (${"%.2f".format(distance)})"
                }
            }
        }
    }

    private fun findNearest(emb: FloatArray): List<Pair<String, Float>> {
        var ret: Pair<String, Float>? = null

        for ((name, value) in global) {
            val knownEmb = (value.extra as Array<FloatArray>)[0]

            var distance = 0f
            for (i in emb.indices) {
                val diff = emb[i] - knownEmb[i]
                distance += diff * diff
            }
            distance = Math.sqrt(distance.toDouble()).toFloat()

            if (ret == null || distance < ret!!.second) {
                ret = Pair(name, distance)
            }
        }
        // Return a very high distance if no match is found to prevent accidental verification
        return listOf(ret ?: Pair("Unknown", 10.0f))
    }
    @SuppressLint("UnsafeOptInUsageError")
    private fun bindPreview(cameraProvider: ProcessCameraProvider) {
        val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
        val cameraSelector = CameraSelector.Builder().requireLensFacing(CameraSelector.LENS_FACING_FRONT).build()
        val imageAnalysis = ImageAnalysis.Builder()
            .setTargetResolution(Size(640, 480))
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()

        imageAnalysis.setAnalyzer(Executors.newSingleThreadExecutor()) { imageProxy ->
            val mediaImage = imageProxy.image
            if (mediaImage != null && !isProcessing && isModelLoaded) {
                val rot = imageProxy.imageInfo.rotationDegrees
                detector.process(InputImage.fromMediaImage(mediaImage, rot))
                    .addOnSuccessListener { faces ->
                        if (faces.isNotEmpty()) {
                            val frameBmp = toBitmap(mediaImage)
                            val frameBmpRotated = rotateBitmap(frameBmp, rot, false)
                            val croppedFace = getCropBitmapByCPU(frameBmpRotated, RectF(faces[0].boundingBox))
                            val finalizedFace = rotateBitmap(croppedFace, 0, true) // Essential Mirror
                            val scaled = getResizedBitmap(finalizedFace, 112, 112)
                            recognizeImage(scaled)
                        } else {
                            runOnUiThread { faceStatus.text = "No Face Detected" }
                        }
                    }
                    .addOnCompleteListener { imageProxy.close() }
            } else { imageProxy.close() }
        }
        cameraProvider.bindToLifecycle(this, cameraSelector, imageAnalysis, preview)
    }

    // --- Unified Utilities to match SignUp exactly ---

    private fun getCropBitmapByCPU(source: Bitmap, cropRectF: RectF): Bitmap {
        val result = Bitmap.createBitmap(cropRectF.width().toInt().coerceAtLeast(1), cropRectF.height().toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawRect(RectF(0f, 0f, cropRectF.width(), cropRectF.height()), Paint().apply { color = Color.WHITE })
        canvas.drawBitmap(source, Matrix().apply { postTranslate(-cropRectF.left, -cropRectF.top) }, Paint(Paint.FILTER_BITMAP_FLAG))
        if (!source.isRecycled) source.recycle()
        return result
    }

    private fun rotateBitmap(bitmap: Bitmap, rotationDegrees: Int, flipX: Boolean): Bitmap {
        val matrix = Matrix().apply {
            postRotate(rotationDegrees.toFloat())
            postScale(if (flipX) -1.0f else 1.0f, 1.0f)
        }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated != bitmap) bitmap.recycle()
        return rotated
    }

    private fun toBitmap(image: Image): Bitmap {
        val out = ByteArrayOutputStream()
        val yuvImage = YuvImage(yuv420888ToNV21(image), ImageFormat.NV21, image.width, image.height, null)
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
//    private fun findNearest(emb: FloatArray): List<Pair<String, Float>> {
//        var ret: Pair<String, Float>? = null
//        for ((name, value) in global) {
//            val knownEmb = (value.extra as Array<FloatArray>)[0]
//            var distance = 0f
//            for (i in emb.indices) {
//                val diff = emb[i] - knownEmb[i]
//                distance += diff * diff
//            }
//            // Squared distance is often more sensitive than the Square Root
//            distance = Math.sqrt(distance.toDouble()).toFloat()
//
//            // DEBUG: Add this line to see the actual numbers in Logcat
//            android.util.Log.d("FaceDistance", "Comparing with $name: Distance = $distance")
//
//            if (ret == null || distance < ret!!.second) ret = Pair(name, distance)
//        }
//        return listOf(ret ?: Pair("None", 10f))
//    }

    private fun stringToMap(fetched: String): HashMap<String, SimilarityClassifier.Recognition> {
        val token = object : TypeToken<HashMap<String, SimilarityClassifier.Recognition>>() {}
        val retrievedMap: HashMap<String, SimilarityClassifier.Recognition> = Gson().fromJson(fetched, token.type) ?: HashMap()
        for (entry in retrievedMap.entries) {
            val recognition = entry.value
            try {
                val outerList = recognition.extra as? ArrayList<*>
                if (outerList != null && outerList.isNotEmpty()) {
                    val innerList = outerList[0] as? ArrayList<*>
                    if (innerList != null) {
                        val floatArray = FloatArray(outputSize)
                        for (i in innerList.indices) floatArray[i] = (innerList[i] as Number).toFloat()
                        recognition.extra = arrayOf(floatArray)
                    }
                }
            } catch (e: Exception) { e.printStackTrace() }
        }
        return retrievedMap
    }

    private fun checkUserStatusAndStartListener() {
        reference.child("Users").child(userID).child("status")
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.getValue(String::class.java) == "Verified") markAttendanceInFirebase()
                    else {
                        isProcessing = false
                        Toast.makeText(this@Attendance_Scanner_Activity, "Account Not Verified", Toast.LENGTH_LONG).show()
                    }
                }
                override fun onCancelled(error: DatabaseError) { isProcessing = false }
            })
    }

    private fun markAttendanceInFirebase() {
        val calendar = Calendar.getInstance()
        val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
        val dateFormat = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
        val currentTime = timeFormat.format(calendar.time)
        val todayDate = dateFormat.format(calendar.time)
        val hour = calendar.get(Calendar.HOUR_OF_DAY)

        reference.child("Users").child(userID).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(userSnap: DataSnapshot) {
                if (!isFinishing) {
                    val user = userSnap.getValue(Users::class.java)
                    val attRef = reference.child("Attendance").child(todayDate).child(userID)
                    attRef.addListenerForSingleValueEvent(object : ValueEventListener {
                        override fun onDataChange(snapshot: DataSnapshot) {
                            val finalAttendance: Attendance
                            if (snapshot.exists()) {
                                finalAttendance = snapshot.getValue(Attendance::class.java) ?: Attendance()
                                if (finalAttendance.isCheckOutApproved == true) {
                                    DynamicToast.makeSuccess(this@Attendance_Scanner_Activity, "Already marked").show()
                                    isProcessing = false
                                    return
                                }
                                finalAttendance.apply {
                                    checkOutTime = currentTime
                                    isCheckedOut = true
                                    isCheckOutApproved = false
                                    name = user?.name
                                }
                            } else {
                                val currentStatus = if (hour >= 9) "Late" else "Present"
                                finalAttendance = Attendance(
                                    userId = userID, checkInTime = currentTime, isCheckedIn = true,
                                    isCheckInApproved = false, checkOutTime = "--", isCheckedOut = false,
                                    isCheckOutApproved = false, time = todayDate, name = user?.name,
                                    email = user?.email, phone = user?.phone, status = currentStatus,
                                    vehicleNumber = user?.vehicleNumber
                                )
                            }
                            attRef.setValue(finalAttendance).addOnSuccessListener { navigateToResult(finalAttendance) }
                        }
                        override fun onCancelled(error: DatabaseError) { isProcessing = false }
                    })
                }
            }
            override fun onCancelled(error: DatabaseError) { isProcessing = false }
        })
    }

    private fun navigateToResult(attendanceData: Attendance) {
        val intent = Intent(this, Attendance_Result_Activity::class.java)
        intent.putExtra("attendance_data", attendanceData)
        startActivity(intent)
        finish()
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

    private fun initialization() {
        faceStatus = findViewById(R.id.face_status)
        reference = FirebaseDatabase.getInstance().reference
        previewView = findViewById(R.id.previewView)
    }

    private fun loadModelFile(activity: Activity, modelFile: String): MappedByteBuffer {
        val fileDescriptor = activity.assets.openFd(modelFile)
        val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
        return inputStream.channel.map(FileChannel.MapMode.READ_ONLY, fileDescriptor.startOffset, fileDescriptor.declaredLength)
    }

    private val isConnected: Boolean
        get() {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            return cm.activeNetworkInfo?.isConnectedOrConnecting == true
        }
}