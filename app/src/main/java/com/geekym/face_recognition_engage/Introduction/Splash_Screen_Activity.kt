package com.geekym.face_recognition_engage.Introduction

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.geekym.face_recognition_engage.Admin.AdminActivity
import com.geekym.face_recognition_engage.Authentication.SignIn_Activity
import com.geekym.face_recognition_engage.HomeScreen
import com.geekym.face_recognition_engage.R
import com.geekym.face_recognition_engage.UserActivity
import com.google.firebase.auth.FirebaseAuth

@SuppressLint("CustomSplashScreen")
class Splash_Screen_Activity : AppCompatActivity() {

    private lateinit var mAuth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash_screen)

        mAuth = FirebaseAuth.getInstance()
        val currentUser = mAuth.currentUser

        if (currentUser == null) {
            sendUserToOnboarding()
        } else {
            // User was logged in previously
            Handler(Looper.getMainLooper()).postDelayed({
                val targetActivity = if (currentUser != null) {

                    if(currentUser.email == "admin@gmail.com") {
                        AdminActivity::class.java
                    } else {
                        UserActivity::class.java

                    }
                } else {
                    SignIn_Activity::class.java
                }

                val intent = Intent(this, targetActivity).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                }
                startActivity(intent)
                finish()
            }, 2000)
        }
    }

    private fun sendUserToOnboarding() {
        Handler(Looper.getMainLooper()).postDelayed({
            val intent = Intent(this, SignIn_Activity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
            startActivity(intent)
            finish()
        }, 2900)
    }
}