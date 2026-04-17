package com.geekym.face_recognition_engage.Authentication

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.os.Bundle
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.util.Patterns
import android.view.MotionEvent
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import com.geekym.face_recognition_engage.R
import com.geekym.face_recognition_engage.Users
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.pranavpandey.android.dynamic.toasts.DynamicToast

class SignUp_Second_Activity : AppCompatActivity() {

    // UI Elements mapped to your latest XML
    private lateinit var nameEditText: EditText
    private lateinit var emailEditText: EditText
    private lateinit var phoneEditText: EditText
    private lateinit var vehicleEditText: EditText
    private lateinit var purposeEditText: EditText
    private lateinit var passwordEditText: EditText
    private lateinit var loginPageTv: TextView
    private lateinit var createAccountButton: View
    private lateinit var buttonProgress: ProgressBar
    private lateinit var createAccountText: TextView

    // Firebase
    private lateinit var mAuth: FirebaseAuth

    private var passwordVisible = false

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sign_up_second)

        initialization()

        loginPageTv.setOnClickListener { intentToLogin() }

        createAccountButton.setOnClickListener {
            if (isConnected()) {
                handleSignUp()
            }
        }

        // Password Visibility Toggle Logic
        passwordEditText.setOnTouchListener { _, event ->
            val DRAWABLE_RIGHT = 2
            if (event.action == MotionEvent.ACTION_UP) {
                val drawable = passwordEditText.compoundDrawables[DRAWABLE_RIGHT]
                if (drawable != null && event.rawX >= (passwordEditText.right - drawable.bounds.width())) {
                    togglePasswordVisibility()
                    return@setOnTouchListener true
                }
            }
            false
        }
    }

    private fun handleSignUp() {
        val faceEmbeddings = intent.getStringExtra("Face_Embeddings")
        val sName = nameEditText.text.toString().trim()
        val sEmail = emailEditText.text.toString().trim()
        val sPhone = phoneEditText.text.toString().trim()
        val sVehicle = vehicleEditText.text.toString().trim()
        val sPurpose = purposeEditText.text.toString().trim()
        val sPass = passwordEditText.text.toString().trim()

        // Validation based on your Users data class needs
        when {
            sName.isEmpty() -> nameEditText.error = "Enter Name"
            sEmail.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(sEmail).matches() -> emailEditText.error = "Valid Email Required"
            sPhone.isEmpty() -> phoneEditText.error = "Enter Phone Number"
            sVehicle.isEmpty() -> vehicleEditText.error = "Enter Vehicle Number"
            sPurpose.isEmpty() -> purposeEditText.error = "Enter Purpose of Visit"
            sPass.length < 8 -> passwordEditText.error = "Min 8 characters"
            else -> {
                showProgress(true)
                mAuth.createUserWithEmailAndPassword(sEmail, sPass).addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        val uid = mAuth.currentUser?.uid ?: ""

                        // Mapping strictly to your Users(id, name, email, phone, embeddings, status, purpose, vehicleNumber)
                        val userObj = Users(
                            id = uid, // Using Firebase UID as the unique ID
                            name = sName,
                            email = sEmail,
                            phone = sPhone,
                            embeddings = faceEmbeddings,
                            status = "Pending", // Default status for new signups
                            purpose = sPurpose,
                            vehicleNumber = sVehicle
                        )

                        // Path: Users -> UID -> userObject
                        FirebaseDatabase.getInstance().getReference("Users")
                            .child(uid)
                            .setValue(userObj)
                            .addOnCompleteListener { dbTask ->
                                showProgress(false)
                                if (dbTask.isSuccessful) {
                                    DynamicToast.makeSuccess(this, "Registration Successful").show()
                                    mAuth.currentUser?.sendEmailVerification()
                                    intentToLogin()
                                } else {
                                    DynamicToast.makeError(this, "Database Error: ${dbTask.exception?.message}").show()
                                }
                            }
                    } else {
                        showProgress(false)
                        DynamicToast.makeError(this, task.exception?.message ?: "Auth Failed").show()
                    }
                }
            }
        }
    }

    private fun initialization() {
        // Firebase
        mAuth = FirebaseAuth.getInstance()

        // UI View Binding
        nameEditText = findViewById(R.id.name_box)
        emailEditText = findViewById(R.id.email_box)
        phoneEditText = findViewById(R.id.phoneNumber)
        vehicleEditText = findViewById(R.id.vehicle_number)
        purposeEditText = findViewById(R.id.purposeOfVisit)
        passwordEditText = findViewById(R.id.pass_box)
        loginPageTv = findViewById(R.id.SignIn_tv)
        createAccountButton = findViewById(R.id.login_button)
        buttonProgress = findViewById(R.id.buttonProgress)
        createAccountText = findViewById(R.id.buttonText)

        // Set Button Appearance
        createAccountText.text = "Create Account"
        findViewById<ConstraintLayout>(R.id.progress_button_bg).apply {
            background = ContextCompat.getDrawable(context, R.drawable.positive)
        }
    }

    private fun togglePasswordVisibility() {
        val selection = passwordEditText.selectionEnd
        if (passwordVisible) {
            passwordEditText.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, R.drawable.visibility_off, 0)
            passwordEditText.transformationMethod = PasswordTransformationMethod.getInstance()
        } else {
            passwordEditText.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, R.drawable.visibility, 0)
            passwordEditText.transformationMethod = HideReturnsTransformationMethod.getInstance()
        }
        passwordVisible = !passwordVisible
        passwordEditText.setSelection(selection)
    }

    private fun showProgress(show: Boolean) {
        buttonProgress.visibility = if (show) View.VISIBLE else View.GONE
        createAccountText.visibility = if (show) View.GONE else View.VISIBLE
    }

    private fun isConnected(): Boolean {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val activeNetwork = cm.activeNetworkInfo
        val connected = activeNetwork != null && activeNetwork.isConnectedOrConnecting
        if (!connected) DynamicToast.makeError(this, "No Internet Connection").show()
        return connected
    }

    private fun intentToLogin() {
        startActivity(Intent(this, SignIn_Activity::class.java))
        finish()
    }
}