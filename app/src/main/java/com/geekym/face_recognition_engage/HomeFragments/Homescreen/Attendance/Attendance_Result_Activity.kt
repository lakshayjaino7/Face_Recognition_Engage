package com.geekym.face_recognition_engage.HomeFragments.Homescreen.Attendance

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.geekym.face_recognition_engage.HomeScreen
import com.geekym.face_recognition_engage.R
import com.geekym.face_recognition_engage.UserActivity
import com.google.firebase.database.*
import java.text.SimpleDateFormat
import java.util.*

class Attendance_Result_Activity : AppCompatActivity() {

    private lateinit var homeButton: Button
    private lateinit var nameTextView: TextView
    private lateinit var dbRef: DatabaseReference
    private var attendanceListener: ValueEventListener? = null
    private var attendanceQuery: DatabaseReference? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_attendance_result)

        initialize()

        val attendance = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getSerializableExtra("attendance_data", Attendance::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getSerializableExtra("attendance_data") as? Attendance
        }

        if (attendance != null && attendance.userId != null) {
            checkUserStatusAndStartListener(attendance)
        } else {
            Toast.makeText(this, "Error: Data not received", Toast.LENGTH_SHORT).show()
            finish()
        }

        homeButton.setOnClickListener {
            startActivity(Intent(this, UserActivity::class.java))
            finishAffinity()
        }
    }

    private fun checkUserStatusAndStartListener(attendance: Attendance) {
        val uid = attendance.userId!!


        // First, verify the user is still active/verified in the system

        dbRef.child("Users").child(uid).child("status")
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val userStatus = snapshot.getValue(String::class.java)

                    if (userStatus == "Verified") {
                        // User verified, now listen to the specific attendance record for approvals
                        startRealTimeAttendanceListener(attendance)
                    } else {
                        nameTextView.text = "Access Denied"
                        Toast.makeText(this@Attendance_Result_Activity, "Account not verified", Toast.LENGTH_LONG).show()
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    Toast.makeText(this@Attendance_Result_Activity, "Database Error", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun startRealTimeAttendanceListener(attendance: Attendance) {
        val uid = attendance.userId!!
        val todayDate = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(Date())

        // CORRECTED PATH: Attendance -> Date -> UID
        attendanceQuery = dbRef.child("Attendance").child(todayDate).child(uid)

        attendanceListener = attendanceQuery?.addValueEventListener(object : ValueEventListener {
            @SuppressLint("SetTextI18n")
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) return
                val currentAtt = snapshot.getValue(Attendance::class.java) ?: return

                val isIn = currentAtt.isCheckedIn ?: false
                val isInAppr = currentAtt.isCheckInApproved ?: false
                val isOut = currentAtt.isCheckedOut ?: false
                val isOutAppr = currentAtt.isCheckOutApproved ?: false

                nameTextView.text = currentAtt.name

                when {
                    isOutAppr -> {
                        nameTextView.append("\nAlready Checked Out")
                        Toast.makeText(this@Attendance_Result_Activity, "Check-out Approved!", Toast.LENGTH_SHORT).show()
                    }
                    isOut && !isOutAppr -> {
                        nameTextView.append("\nCheck-out Requested")
                    }
                    isInAppr -> {
                        nameTextView.append("\nCheck-in Approved")
                        Toast.makeText(this@Attendance_Result_Activity, "Check-in Approved!", Toast.LENGTH_SHORT).show()
                    }
                    isIn && !isInAppr -> {
                        nameTextView.append("\nRequested for Check-in")
                    }
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }
    private fun saveMarkTime() {
        val time = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
        getSharedPreferences("userData", MODE_PRIVATE).edit()
            .putString("markTime", time)
            .apply()
    }

    private fun initialize() {
        homeButton = findViewById(R.id.back_home)
        nameTextView = findViewById(R.id.name_display)
        dbRef = FirebaseDatabase.getInstance().reference
    }

    override fun onDestroy() {
        super.onDestroy()
        // Important: Remove listener to prevent memory leaks and redundant Toast calls
        attendanceQuery?.let { query ->
            attendanceListener?.let { listener ->
                query.removeEventListener(listener)
            }
        }
    }
}