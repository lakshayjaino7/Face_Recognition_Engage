package com.geekym.face_recognition_engage.HomeFragments.Tools.PDFs

import android.Manifest
import android.app.ProgressDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.geekym.face_recognition_engage.HomeFragments.Tools.AppwriteManager
import com.geekym.face_recognition_engage.R
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.karumi.dexter.Dexter
import com.karumi.dexter.PermissionToken
import com.karumi.dexter.listener.PermissionDeniedResponse
import com.karumi.dexter.listener.PermissionGrantedResponse
import com.karumi.dexter.listener.PermissionRequest
import com.karumi.dexter.listener.single.PermissionListener
import com.pranavpandey.android.dynamic.toasts.DynamicToast
import kotlinx.coroutines.launch

class Add_PDF_Activity : AppCompatActivity() {

    private lateinit var fileIcon: ImageView
    private lateinit var cancel: ImageView
    private lateinit var browse: Button
    private lateinit var upload: Button
    private lateinit var fileTitle: EditText

    private var filePath: Uri? = null
    private lateinit var databaseReference: DatabaseReference

    // Initialize Appwrite Manager
    private val appwriteManager by lazy { AppwriteManager.getInstance(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_pdfs)

        initialization()

        val userDataSP = getSharedPreferences("userData", Context.MODE_PRIVATE)
        val collegeName = userDataSP.getString("collegeName", "0") ?: "0"
        val userID = userDataSP.getString("userID", "0") ?: "0"

        cancel.setOnClickListener { resetUI() }

        browse.setOnClickListener {
            // Note: On Android 13+ (API 33), READ_EXTERNAL_STORAGE is deprecated.
            // Consider checking SDK version for modern permissions if needed.
            Dexter.withContext(this)
                .withPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
                .withListener(object : PermissionListener {
                    override fun onPermissionGranted(response: PermissionGrantedResponse) {
                        val intent = Intent().apply {
                            type = "application/pdf"
                            action = Intent.ACTION_GET_CONTENT
                        }
                        startActivityForResult(Intent.createChooser(intent, "Select Pdf Files"), 101)
                    }
                    override fun onPermissionDenied(response: PermissionDeniedResponse) {
                        DynamicToast.makeError(this@Add_PDF_Activity, "Permission Denied").show()
                    }
                    override fun onPermissionRationaleShouldBeShown(request: PermissionRequest, token: PermissionToken) {
                        token.continuePermissionRequest()
                    }
                }).check()
        }

        upload.setOnClickListener { processUpload(filePath, collegeName, userID) }
    }

    private fun initialization() {
        databaseReference = FirebaseDatabase.getInstance().reference
        fileTitle = findViewById(R.id.filetitle)
        browse = findViewById(R.id.imagebrowse)
        upload = findViewById(R.id.imageupload)
        fileIcon = findViewById(R.id.filelogo)
        cancel = findViewById(R.id.cancelfile)

        fileIcon.visibility = View.INVISIBLE
        cancel.visibility = View.INVISIBLE
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 101 && resultCode == RESULT_OK) {
            filePath = data?.data
            fileIcon.visibility = View.VISIBLE
            cancel.visibility = View.VISIBLE
            browse.visibility = View.INVISIBLE
        }
    }

    private fun processUpload(uri: Uri?, collegeName: String, userID: String) {
        val title = fileTitle.text.toString().trim()

        when {
            uri == null -> DynamicToast.makeError(this, "Select a file first").show()
            title.isEmpty() -> DynamicToast.makeError(this, "Add file title").show()
            else -> {
                val pd = ProgressDialog(this).apply {
                    setTitle("Uploading PDF to Appwrite")
                    setMessage("Please wait...")
                    setCancelable(false)
                    show()
                }

                // Launching Coroutine for Appwrite Upload
                lifecycleScope.launch {
                    try {
                        // 1. Upload to Appwrite Storage
                        val downloadUrl = appwriteManager.uploadImageFromUri(uri)

                        // 2. Save Metadata to Firebase Realtime Database
                        val obj = PDFsModel(title, downloadUrl, userID)
                        val pushKey = databaseReference.push().key ?: System.currentTimeMillis().toString()

                        databaseReference.child("PDFs").child(collegeName).child(pushKey).setValue(obj)
                            .addOnSuccessListener {
                                pd.dismiss()
                                DynamicToast.makeSuccess(this@Add_PDF_Activity, "File Uploaded Successfully").show()
                                resetUI()
                            }
                            .addOnFailureListener {
                                pd.dismiss()
                                DynamicToast.makeError(this@Add_PDF_Activity, "Database Error: ${it.message}").show()
                            }

                    } catch (e: Exception) {
                        pd.dismiss()
                        DynamicToast.makeError(this@Add_PDF_Activity, "Upload Failed: ${e.localizedMessage}").show()
                    }
                }
            }
        }
    }

    private fun resetUI() {
        fileIcon.visibility = View.INVISIBLE
        cancel.visibility = View.INVISIBLE
        browse.visibility = View.VISIBLE
        fileTitle.text.clear()
        filePath = null
    }
}