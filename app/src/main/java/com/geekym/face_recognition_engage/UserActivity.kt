package com.geekym.face_recognition_engage

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.geekym.face_recognition_engage.Admin.AdminActivity
import com.geekym.face_recognition_engage.Authentication.SignIn_Activity
import com.geekym.face_recognition_engage.HomeFragments.Homescreen.Attendance.Attendance_Scanner_Activity
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import java.text.SimpleDateFormat
import java.util.*

class UserActivity : AppCompatActivity() {

    // UI Elements
    private lateinit var userNameDisplay: TextView
    private lateinit var userEmailTv: TextView
    private lateinit var userPhoneTv: TextView
    private lateinit var checkInTimeTv: TextView
    private lateinit var checkOutTimeTv: TextView
    private lateinit var btnUpdateDetails: Button
    private lateinit var btnLogout: Button
    private lateinit var fabScanner: FloatingActionButton

    // Firebase
    private lateinit var mAuth: FirebaseAuth
    private lateinit var dbRef: DatabaseReference

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_user)

        // Handle System Bars / Edge-to-Edge Padding
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        initialization()

        // Fetch User Profile and Today's Attendance
        fetchUserProfile()
        fetchTodayAttendance()

        // FAB to open Scanner
        fabScanner.setOnClickListener {
            startActivity(Intent(this, Attendance_Scanner_Activity::class.java))
        }

        // Logout Logic
        btnLogout.setOnClickListener {
            mAuth.signOut()
            val intent = Intent(this, SignIn_Activity::class.java)
            startActivity(intent)
            finishAffinity() // Clear activity stack
        }

        findViewById<Button>(R.id.navigate).setOnClickListener {
            startActivity(Intent(this, AdminActivity::class.java))
        }

        // Update Details Logic
        btnUpdateDetails.setOnClickListener {
            // TODO: Create and navigate to UpdateProfileActivity
            // startActivity(Intent(this, UpdateProfileActivity::class.java))
        }
    }

    private fun fetchUserProfile() {
        val uid = mAuth.currentUser?.uid ?: return

        dbRef.child("Users").child(uid).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (snapshot.exists()) {
                    val user = snapshot.getValue(Users::class.java)
                    user?.let {
                        userNameDisplay.text = it.name ?: "User"
                        userEmailTv.text = "Email: ${it.email ?: "N/A"}"
                        userPhoneTv.text = "Phone: ${it.phone ?: "N/A"}"
                    }
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun fetchTodayAttendance() {
        val uid = mAuth.currentUser?.uid ?: return
        val todayDate = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(Date())
        val attendanceId = "${uid}_$todayDate"

        // Listen for real-time updates so the status changes instantly when Admin approves
        dbRef.child("Attendance").child(todayDate).child(uid).addValueEventListener(object : ValueEventListener {
            @SuppressLint("SetTextI18n")
            override fun onDataChange(snapshot: DataSnapshot) {
                if (snapshot.exists()) {
                    // Get times
                    val checkIn = snapshot.child("checkInTime").value?.toString() ?: "--:--"
                    val checkOut = snapshot.child("checkOutTime").value?.toString() ?: "--:--"

                    // Get Approval Booleans
                    val isCheckInApproved = snapshot.child("isCheckInApproved").getValue(Boolean::class.java) ?: false
                    val isCheckOutApproved = snapshot.child("isCheckOutApproved").getValue(Boolean::class.java) ?: false
                    val isCheckedOut = snapshot.child("checkedOut").getValue(Boolean::class.java) ?: false

                    // Handle Check-In Display
                    if (checkIn != "--:--") {
                        if (isCheckInApproved) {
                            checkInTimeTv.text = "$checkIn (Approved)"
//                            checkInTimeTv.setTextColor(resources.getColor(android.R.color.holo_green_dark))
                        } else {
                            checkInTimeTv.text = "$checkIn (Requested)"
//                            checkInTimeTv.setTextColor(resources.getColor(android.R.color.holo_orange_dark))
                        }
                    }

                    // Handle Check-Out Display
                    if (isCheckedOut) {
                        if (isCheckOutApproved) {
                            checkOutTimeTv.text = "$checkOut (Approved)"
//                            checkOutTimeTv.setTextColor(resources.getColor(android.R.color.holo_green_dark))
                        } else {
                            checkOutTimeTv.text = "$checkOut (Requested)"
//                            checkOutTimeTv.setTextColor(resources.getColor(android.R.color.holo_orange_dark))
                        }
                    } else {
                        checkOutTimeTv.text = "--:--"
//                        checkOutTimeTv.setTextColor(resources.getColor(android.R.color.darker_gray))
                    }

                } else {
                    // Default state if no entry exists for today
                    resetAttendanceUI()
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun resetAttendanceUI() {
        checkInTimeTv.text = "--:--"
        checkOutTimeTv.text = "--:--"
//        checkInTimeTv.setTextColor(resources.getColor(android.R.color.darker_gray))
//        checkOutTimeTv.setTextColor(resources.getColor(android.R.color.darker_gray))
    }
    private fun initialization() {
        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance()
        dbRef = FirebaseDatabase.getInstance().reference

        // Bind Views
        userNameDisplay = findViewById(R.id.user_name_display)
        userEmailTv = findViewById(R.id.user_email_tv)
        userPhoneTv = findViewById(R.id.user_phone_tv)
        checkInTimeTv = findViewById(R.id.check_in_time_tv)
        checkOutTimeTv = findViewById(R.id.check_out_time_tv)
        btnUpdateDetails = findViewById(R.id.btn_update_details)
        btnLogout = findViewById(R.id.btn_logout)
        fabScanner = findViewById(R.id.fab_scanner)
    }
}