package com.geekym.face_recognition_engage.Introduction

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.animation.Animation
import android.view.animation.AnimationUtils
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.viewpager.widget.ViewPager
import com.geekym.face_recognition_engage.Authentication.SignIn_Activity
import com.geekym.face_recognition_engage.R
import com.google.android.material.tabs.TabLayout

class OnboardingActivity : AppCompatActivity() {

    private lateinit var screenPager: ViewPager
    private lateinit var introViewPagerAdapter: IntroViewPagerAdapter
    private lateinit var tabIndicator: TabLayout
    private lateinit var btnNext: Button
    private lateinit var btnGetStarted: Button
    private lateinit var btnAnim: Animation
    private lateinit var tvSkip: TextView
    private var position = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Check if intro was already opened before launching layout
        if (restorePrefData()) {
            intentNow(SignIn_Activity::class.java)
        }

        setContentView(R.layout.activity_onboarding)

        initialization()

        // Fill list screen using Kotlin's concise listOf
        val mList = listOf(
            ScreenItem("Let's Get Started", "Minimal and Clean UI", R.drawable.s1),
            ScreenItem("Lead-in", "We are involved in the manufacturing, supplying, and servicing of a premium range of IT solutions...", R.drawable.ncpl),
            ScreenItem("Lead-in", "It is a multinational IT-based company that offers tailored services to both IT and production industries based on customer needs. It was established in 2004.", R.drawable.introduction)
        )

        // Setup viewpager
        introViewPagerAdapter = IntroViewPagerAdapter(this, mList)
        screenPager.adapter = introViewPagerAdapter

        // Setup tab layout with viewpager
        tabIndicator.setupWithViewPager(screenPager)

        // Next button click Listener
        btnNext.setOnClickListener {
            position = screenPager.currentItem
            if (position < mList.size) {
                position++
                screenPager.currentItem = position
            }
            if (position == mList.size - 1) { // reached the last screen
                loadLastScreen()
            }
        }

        // Tab layout change listener
        tabIndicator.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                if (tab.position == mList.size - 1) {
                    loadLastScreen()
                }
            }
            override fun onTabUnselected(tab: TabLayout.Tab) {}
            override fun onTabReselected(tab: TabLayout.Tab) {}
        })

        // Get Started button click listener
        btnGetStarted.setOnClickListener {
            savePrefsData()
            intentNow(SignIn_Activity::class.java)
        }

        // Skip button click listener
        tvSkip.setOnClickListener {
            screenPager.currentItem = mList.size - 1
        }
    }

    private fun intentNow(targetActivity: Class<*>) {
        val intent = Intent(applicationContext, targetActivity)
        startActivity(intent)
        finish()
    }

    private fun initialization() {
        btnNext = findViewById(R.id.btn_next)
        btnGetStarted = findViewById(R.id.btn_get_started)
        tabIndicator = findViewById(R.id.tab_indicator)
        btnAnim = AnimationUtils.loadAnimation(applicationContext, R.anim.button_animation)
        tvSkip = findViewById(R.id.tv_skip)
        screenPager = findViewById(R.id.screen_viewpager)
    }

    private fun restorePrefData(): Boolean {
        val pref = getSharedPreferences("myPrefs", Context.MODE_PRIVATE)
        return pref.getBoolean("isIntroOpened", false)
    }

    private fun savePrefsData() {
        val pref = getSharedPreferences("myPrefs", Context.MODE_PRIVATE)
        pref.edit().apply {
            putBoolean("isIntroOpened", true)
            apply()
        }
    }

    private fun loadLastScreen() {
        btnNext.visibility = View.INVISIBLE
        btnGetStarted.visibility = View.VISIBLE
        tvSkip.visibility = View.INVISIBLE
        tabIndicator.visibility = View.INVISIBLE
        btnGetStarted.startAnimation(btnAnim)
    }
}