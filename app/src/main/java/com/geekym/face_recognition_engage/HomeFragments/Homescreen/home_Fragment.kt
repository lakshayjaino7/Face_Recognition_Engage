//package com.geekym.face_recognition_engage.HomeFragments.Homescreen
//
//import android.annotation.SuppressLint
//import android.content.Context
//import android.content.Intent
//import android.net.ConnectivityManager
//import android.net.NetworkInfo
//import android.os.Bundle
//import android.view.LayoutInflater
//import android.view.View
//import android.view.ViewGroup
//import android.widget.TextView
//import android.widget.Toast
//import androidx.fragment.app.Fragment
//import com.geekym.face_recognition_engage.HomeFragments.Homescreen.Attendance.Attendance_Scanner_Activity
//import com.geekym.face_recognition_engage.R
//import com.geekym.face_recognition_engage.Users
//import com.google.android.material.floatingactionbutton.FloatingActionButton
//import com.google.firebase.auth.FirebaseAuth
//import com.google.firebase.database.*
//import com.pranavpandey.android.dynamic.toasts.DynamicToast
//import java.text.SimpleDateFormat
//import java.util.*
//
//class home_Fragment : Fragment() {
//
//    private lateinit var reference: DatabaseReference
//    private lateinit var userID: String
//
//    // UI Elements
//    private lateinit var tvUserName: TextView
//    private lateinit var tvUserDesignation: TextView
//    private lateinit var attendanceText: TextView
//    private lateinit var attendanceCard: View
//    private lateinit var fabAttendance: FloatingActionButton // Added FAB
//
//    @SuppressLint("SimpleDateFormat", "SetTextI18n")
//    override fun onCreateView(
//        inflater: LayoutInflater, container: ViewGroup?,
//        savedInstanceState: Bundle?
//    ): View? {
//        // Inflate the layout
//        val view = inflater.inflate(R.layout.fragment_home_, container, false)
//
//        initialization(view)
//
//        val userData = requireContext().getSharedPreferences("userData", Context.MODE_PRIVATE)
//
//        // Date Setup
//        val calendar = Calendar.getInstance()
//        val year = SimpleDateFormat("yyyy").format(calendar.time)
//        val month = SimpleDateFormat("MMM").format(calendar.time)
//        val date = SimpleDateFormat("dd").format(calendar.time)
//
//        if (userID.isNotEmpty()) {
//            reference.child("Users").child(userID).addValueEventListener(object : ValueEventListener {
//                override fun onDataChange(snapshot: DataSnapshot) {
//                    val userProfile = snapshot.getValue(Users::class.java)
//                    if (userProfile != null) {
//
//                        tvUserName.text = "Welcome, ${userProfile.name}"
//
//                        if (userData.getString("name", "0") == "0") {
//                            userData.edit().apply {
//                                putString("name", userProfile.name)
////                                putString("collegeName", userProfile.college)
//                                putString("email", userProfile.email)
//                                putString("userID", userID)
//                                apply()
//                            }
//                        }
//
////                         Check Today's Attendance
////                        reference.child("Attendees").child(college).child(year).child(month).child(date)
////                            .addValueEventListener(object : ValueEventListener {
////                                override fun onDataChange(snap: DataSnapshot) {
////                                    if (snap.hasChild(userID)) {
////                                        val time = snap.child(userID).child("time").value.toString()
////                                        attendanceText.text = "Marked: $time"
////
////                                        // Show the FAB when attendance is marked
////                                    } else {
////                                        attendanceText.text = "Attendance\nUpdate"
////
////                                        // Hide the FAB if attendance isn't marked yet
////                                    }
////                                }
////                                override fun onCancelled(error: DatabaseError) {}
////                            })
//                    }
//                }
//                override fun onCancelled(error: DatabaseError) {}
//            })
//        }
//
//        // Click listener for the Card
//        attendanceCard.setOnClickListener {
//            handleAttendanceNavigation()
//        }
//
//        // Click listener for the Floating Action Button
//        fabAttendance.setOnClickListener {
//            handleAttendanceNavigation()
//        }
//
//        return view
//    }
//
//    // Extracted navigation logic to keep code clean
//    private fun handleAttendanceNavigation() {
//        if (isConnected()) {
//            startActivity(Intent(requireActivity(), Attendance_Scanner_Activity::class.java))
//        } else {
//            Toast.makeText(requireContext(), "Please turn on internet", Toast.LENGTH_SHORT).show()
//        }
//    }
//
//    private fun isConnected(): Boolean {
//        val cm = requireContext().getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
//        val activeNetwork: NetworkInfo? = cm.activeNetworkInfo
//        val connected = activeNetwork?.isConnectedOrConnecting == true
//        if (!connected) {
//            DynamicToast.makeError(requireContext(), "You're not connected to Internet!").show()
//        }
//        return connected
//    }
//
//    private fun initialization(view: View) {
//        tvUserName = view.findViewById(R.id.tv_user_name)
//        tvUserDesignation = view.findViewById(R.id.tv_user_designation)
//        attendanceText = view.findViewById(R.id.Attendance_update)
//        attendanceCard = view.findViewById(R.id.card_attendance)
//        fabAttendance = view.findViewById(R.id.fab_attendance_status) // Initialize FAB
//
//        val user = FirebaseAuth.getInstance().currentUser
//        reference = FirebaseDatabase.getInstance().reference
//        userID = user?.uid ?: ""
//    }
//}