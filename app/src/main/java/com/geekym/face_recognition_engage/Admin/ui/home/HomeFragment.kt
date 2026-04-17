package com.geekym.face_recognition_engage.Admin.ui.home

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.geekym.face_recognition_engage.HomeFragments.Homescreen.Attendance.Attendance
import com.geekym.face_recognition_engage.R
import com.geekym.face_recognition_engage.databinding.FragmentHomeBinding
import com.google.firebase.database.*
import java.text.SimpleDateFormat
import java.util.*

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding

    private lateinit var dbRef: DatabaseReference
    private lateinit var adapter: RequestAdapter
    private val todayDate = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(Date())

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return _binding?.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dbRef = FirebaseDatabase.getInstance().reference

        setupRecyclerView()
        startRealtimeListener()

        // FAB Listener for Manual Entry
        binding?.fab?.setOnClickListener {
            showManualEntryDialog()
        }
    }

    private fun setupRecyclerView() {
        adapter = RequestAdapter(mutableListOf()) { attendance, isAccepted ->
            updateStatus(attendance, isAccepted)
        }
        binding?.rvRequests?.apply {
            layoutManager = LinearLayoutManager(context)
            this.adapter = this@HomeFragment.adapter
        }
    }

    private fun startRealtimeListener() {
        dbRef.child("Attendance").child(todayDate).addValueEventListener(object : ValueEventListener {
            @SuppressLint("SetTextI18n")
            override fun onDataChange(snapshot: DataSnapshot) {
                val b = _binding ?: return

                val requests = mutableListOf<Attendance>()
                var checkIns = 0
                var checkOuts = 0

                for (data in snapshot.children) {
                    val attendance = data.getValue(Attendance::class.java)
                    attendance?.let {
                        // Increment counters based on approved status
                        if (it.isCheckInApproved == true) checkIns++
                        if (it.isCheckOutApproved == true) checkOuts++

                        // Filter list to show only those needing approval
                        val needsApproval = (it.isCheckedIn == true && it.isCheckInApproved == false) ||
                                (it.isCheckedOut == true && it.isCheckOutApproved == false)

                        if (needsApproval) requests.add(it)
                    }
                }

                // Update UI Counters and List
                b.tvCheckInCount.text = checkIns.toString()
                b.tvCheckOutCount.text = checkOuts.toString()
                adapter.updateList(requests)
                b.emptyView.visibility = if (requests.isEmpty()) View.VISIBLE else View.GONE
            }

            override fun onCancelled(error: DatabaseError) {
                if (isAdded) Toast.makeText(context, error.message, Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun updateStatus(item: Attendance, isAccepted: Boolean) {
        val uid = item.userId ?: return
        val logRef = dbRef.child("Attendance").child(todayDate).child(uid)

        if (isAccepted) {
            val updates = mutableMapOf<String, Any>()

            // Determine if we are approving a Check-In or a Check-Out
            if (item.isCheckedIn == true && item.isCheckInApproved == false) {
                updates["isCheckInApproved"] = true
            } else if (item.isCheckedOut == true && item.isCheckOutApproved == false) {
                updates["isCheckOutApproved"] = true
            }

            if (updates.isNotEmpty()) {
                logRef.updateChildren(updates).addOnSuccessListener {
                    if (isAdded) Toast.makeText(context, "Approved!", Toast.LENGTH_SHORT).show()
                }.addOnFailureListener { e ->
                    if (isAdded) Toast.makeText(context, "Update failed: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            logRef.removeValue().addOnSuccessListener {
                if (isAdded) Toast.makeText(context, "Request Rejected", Toast.LENGTH_SHORT).show()
            }
        }
    }
    private fun showManualEntryDialog() {
        val dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_manual_attendance, null)
        val builder = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .setTitle("Manual Entry / Visitor")

        val alertDialog = builder.show()

        val etName = dialogView.findViewById<EditText>(R.id.et_visitor_name)
        val etVehicle = dialogView.findViewById<EditText>(R.id.et_visitor_vehicle)
        val etPurpose = dialogView.findViewById<EditText>(R.id.et_visitor_purpose)
        val btnSave = dialogView.findViewById<Button>(R.id.btn_save_visitor)

        btnSave.setOnClickListener {
            val name = etName.text.toString().trim()
            val vehicle = etVehicle.text.toString().trim()
            val purpose = etPurpose.text.toString().trim()

            if (name.isEmpty()) {
                etName.error = "Name required"
                return@setOnClickListener
            }

            saveManualAttendance(name, vehicle, purpose)
            alertDialog.dismiss()
        }
    }

    private fun saveManualAttendance(name: String, vehicle: String, purpose: String) {
        val currentTimeMillis = System.currentTimeMillis().toString()
        val timeFormatted = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())

        val visitorAttendance = Attendance(
            userId = currentTimeMillis,
            name = name,
            vehicleNumber = vehicle,
            purpose = purpose,
            checkInTime = timeFormatted,
            isCheckedIn = true,
            isCheckInApproved = true, // Admin manual entries are pre-approved
            isCheckedOut = false,
            isCheckOutApproved = false,
            time = todayDate,
            status = "Visitor"
        )

        dbRef.child("Attendance").child(todayDate).child(currentTimeMillis)
            .setValue(visitorAttendance)
            .addOnSuccessListener {
                if (isAdded) Toast.makeText(context, "Visitor Logged Successfully", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                if (isAdded) Toast.makeText(context, "Failed to log visitor", Toast.LENGTH_SHORT).show()
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}