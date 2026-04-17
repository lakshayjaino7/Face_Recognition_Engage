package com.geekym.face_recognition_engage.Authentication

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkInfo
import android.os.Bundle
import android.util.Log
import android.util.Patterns
import android.view.View
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.geekym.face_recognition_engage.R
import com.google.firebase.auth.FirebaseAuth
import com.pranavpandey.android.dynamic.toasts.DynamicToast

class Forgot_Password_Activity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var emailEditText: EditText
    private lateinit var buttonView: View
    private lateinit var buttonProgress: ProgressBar
    private lateinit var buttonText: TextView

    private val TAG = "Forgot_Password_Activity"

    @SuppressLint("SetTextI18n")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_forgot_password)

        initialization()

        buttonText.text = "Send password reset Email"

        buttonView.setOnClickListener {
            if (isConnected) {
                forgotPassword()
            }
        }
    }

    private fun forgotPassword() {
        val emailInput = emailEditText.text.toString().trim()

        when {
            emailInput.isEmpty() -> {
                emailEditText.error = "Field can't be empty"
                emailEditText.requestFocus()
            }
            !Patterns.EMAIL_ADDRESS.matcher(emailInput).matches() -> {
                emailEditText.error = "Please enter a valid Email id"
                emailEditText.requestFocus()
            }
            else -> {
                // Show progress, hide text
                buttonProgress.visibility = View.VISIBLE
                buttonText.visibility = View.GONE

                auth.sendPasswordResetEmail(emailInput).addOnCompleteListener { task ->
                    buttonProgress.visibility = View.GONE
                    buttonText.visibility = View.VISIBLE

                    if (task.isSuccessful) {
                        DynamicToast.make(
                            this, "Password reset email sent!",
                            getColor(R.color.white), getColor(R.color.green_desat)
                        ).show()

                        startActivity(Intent(this, SignIn_Activity::class.java))
                        finish() // Optional: closes this activity so user can't back into it
                    } else {
                        DynamicToast.makeError(this, "Something went wrong").show()
                    }
                }
            }
        }
    }

    // Kotlin Property syntax for connectivity check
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
        auth = FirebaseAuth.getInstance()
        emailEditText = findViewById(R.id.reset_email)
        buttonView = findViewById(R.id.login_button)
        buttonProgress = findViewById(R.id.buttonProgress)
        buttonText = findViewById(R.id.buttonText)
    }
}