package com.geekym.face_recognition_engage.Authentication

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkInfo
import android.os.Bundle
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.util.Patterns
import android.view.MotionEvent
import android.view.View
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.geekym.face_recognition_engage.Admin.AdminActivity
import com.geekym.face_recognition_engage.HomeScreen
import com.geekym.face_recognition_engage.R
import com.geekym.face_recognition_engage.UserActivity
import com.google.firebase.auth.FirebaseAuth
import com.pranavpandey.android.dynamic.toasts.DynamicToast

class SignIn_Activity : AppCompatActivity() {

    private lateinit var emailEditText: EditText
    private lateinit var passwordEditText: EditText
    private lateinit var signUpTv: TextView
    private lateinit var forgotPassTv: TextView
    private lateinit var buttonText: TextView
    private lateinit var mAuth: FirebaseAuth
    private lateinit var progressBar: ProgressBar
    private lateinit var loginButton: View

    private var passwordVisible = false

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sign_in)

        initialization()

        // Modern Kotlin Navigation
        forgotPassTv.setOnClickListener { navigateTo<Forgot_Password_Activity>() }
        signUpTv.setOnClickListener { navigateTo<SignUp_First_Activity>() }

        loginButton.setOnClickListener {
            if (isConnected) login()
        }

        // Fix: event.rawX is a property in Kotlin, not a function call
        passwordEditText.setOnTouchListener { _, event ->
            val right = 2
            if (event.action == MotionEvent.ACTION_UP) {
                val drawableRight = passwordEditText.compoundDrawables[right]
                if (drawableRight != null && event.rawX >= (passwordEditText.right - drawableRight.bounds.width())) {
                    togglePasswordVisibility()
                    return@setOnTouchListener true
                }
            }
            false
        }
    }

    private fun togglePasswordVisibility() {
        val selection = passwordEditText.selectionEnd
        if (passwordVisible) {
            passwordEditText.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, R.drawable.visibility_off, 0)
            passwordEditText.transformationMethod = PasswordTransformationMethod.getInstance()
            passwordVisible = false
        } else {
            passwordEditText.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, R.drawable.visibility, 0)
            passwordEditText.transformationMethod = HideReturnsTransformationMethod.getInstance()
            passwordVisible = true
        }
        passwordEditText.isLongClickable = false
        passwordEditText.setSelection(selection)
    }

    // Reified inline function for clean Activity switching
    private inline fun <reified T : android.app.Activity> navigateTo() {
        startActivity(Intent(this, T::class.java))
    }

    private fun login() {
        val email = emailEditText.text.toString().trim()
        val pass = passwordEditText.text.toString().trim()

        when {
            email.isEmpty() -> {
                emailEditText.error = "Field can't be empty"
                emailEditText.requestFocus()
            }
            pass.isEmpty() -> {
                passwordEditText.error = "Field can't be empty"
                passwordEditText.requestFocus()
            }
            !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                emailEditText.error = "Please enter a valid email address"
                emailEditText.requestFocus()
            }
            pass.length < 8 -> {
                passwordEditText.error = "Password must be at least 8 characters"
                passwordEditText.requestFocus()
            }
            else -> {
                progressBar.visibility = View.VISIBLE
                buttonText.visibility = View.GONE

                mAuth.signInWithEmailAndPassword(email, pass).addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        val user = mAuth.currentUser
//                        if (user != null && !user.isEmailVerified) {
//                            progressBar.visibility = View.GONE
//                            buttonText.visibility = View.VISIBLE
//                            user.sendEmailVerification()
//
//                            // Fix: ContextCompat ensures compatibility for API 21+
//                            DynamicToast.make(this, "Check your email to verify account",
//                                ContextCompat.getColor(this, R.color.white),
//                                ContextCompat.getColor(this, R.color.lightblue)).show()
//                        } else {
                            progressBar.visibility = View.GONE
                            buttonText.visibility = View.VISIBLE

                        if(FirebaseAuth.getInstance().currentUser?.email == "admin@gmail.com") {
                            startActivity(Intent(this, AdminActivity::class.java))

                        } else {
                            startActivity(Intent(this, UserActivity::class.java))

                        }
                            finishAffinity()

                    } else {
                        progressBar.visibility = View.GONE
                        buttonText.visibility = View.VISIBLE
                        DynamicToast.makeError(this, "Failed to Login! Check credentials").show()
                    }
                }
            }
        }
    }

    private val isConnected: Boolean
        get() {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val activeNetwork: NetworkInfo? = cm.activeNetworkInfo
            val connected = activeNetwork?.isConnectedOrConnecting == true
            if (!connected) {
                DynamicToast.makeError(this, "You're not connected to Internet!").show()
            }
            return connected
        }

    private fun initialization() {
        mAuth = FirebaseAuth.getInstance()
        emailEditText = findViewById(R.id.email_box)
        passwordEditText = findViewById(R.id.pass_box)
        signUpTv = findViewById(R.id.SignUp_tv)
        forgotPassTv = findViewById(R.id.forgotpass_tv)
        loginButton = findViewById(R.id.login_button)
        progressBar = findViewById(R.id.buttonProgress)
        buttonText = findViewById(R.id.buttonText)
    }
}