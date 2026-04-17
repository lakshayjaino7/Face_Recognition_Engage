package com.geekym.face_recognition_engage.Admin.ui.dashboard

import android.app.DatePickerDialog
import android.content.ContentValues
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.geekym.face_recognition_engage.HomeFragments.Homescreen.Attendance.Attendance
import com.geekym.face_recognition_engage.databinding.FragmentDashboardBinding
import com.google.firebase.database.*
import java.text.SimpleDateFormat
import java.util.*

class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!
    private lateinit var dbRef: DatabaseReference
    private lateinit var adapter: AttendeeAdapter

    private var fullList = mutableListOf<Attendance>()

    // Date Management
    private val sdf = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
    private var fromCalendar = Calendar.getInstance()
    private var toCalendar = Calendar.getInstance()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        dbRef = FirebaseDatabase.getInstance().reference

        setupUI()

        // Default to showing only today initially
        updateDateLabels()
        loadRangeIntoRecyclerView()

        return binding.root
    }

    private fun setupUI() {
        // 1. From Date Picker
        binding.btnFromDate.setOnClickListener {
            showDatePicker(fromCalendar) {
                updateDateLabels()
                loadRangeIntoRecyclerView()
            }
        }

        // 2. To Date Picker
        binding.btnToDate.setOnClickListener {
            showDatePicker(toCalendar) {
                updateDateLabels()
                loadRangeIntoRecyclerView()
            }
        }

        // 3. Recycler View Setup
        adapter = AttendeeAdapter { attendance -> approveCheckOut(attendance) }
        binding.rvAttendees.layoutManager = LinearLayoutManager(context)
        binding.rvAttendees.adapter = adapter

        // 4. Search Logic
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { filter(s.toString()) }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        // 5. Export Logic
        binding.btnExportExcel.setOnClickListener {
            if (isInvalidRange()) {
                Toast.makeText(context, "End date cannot be before start date", Toast.LENGTH_SHORT).show()
            } else {
                generateCSVFromCurrentList()
            }
        }
    }

    private fun updateDateLabels() {
        binding.tvFromDate.text = sdf.format(fromCalendar.time)
        binding.tvToDate.text = sdf.format(toCalendar.time)
    }

    private fun showDatePicker(calendar: Calendar, onDateSelected: () -> Unit) {
        val dateSetListener = DatePickerDialog.OnDateSetListener { _, year, month, dayOfMonth ->
            calendar.set(year, month, dayOfMonth)
            // Reset time to midnight for accurate comparisons
            calendar.set(Calendar.HOUR_OF_DAY, 0)
            calendar.set(Calendar.MINUTE, 0)
            calendar.set(Calendar.SECOND, 0)
            calendar.set(Calendar.MILLISECOND, 0)
            onDateSelected()
        }
        DatePickerDialog(requireContext(), dateSetListener,
            calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
    }

    private fun loadRangeIntoRecyclerView() {
        if (isInvalidRange()) {
            adapter.updateList(emptyList())
            return
        }

        val tempList = mutableListOf<Attendance>()
        val dateStrings = getDatesInRange()
        var queriesCompleted = 0

        for (dateStr in dateStrings) {
            dbRef.child("Attendance").child(dateStr).addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    for (ds in snapshot.children) {
                        ds.getValue(Attendance::class.java)?.let { tempList.add(it) }
                    }
                    queriesCompleted++
                    if (queriesCompleted == dateStrings.size) {
                        fullList.clear()
                        fullList.addAll(tempList)
                        fullList.sortByDescending { it.time } // Sort by date string
                        adapter.updateList(fullList)
                    }
                }
                override fun onCancelled(error: DatabaseError) {
                    queriesCompleted++
                }
            })
        }
    }

    private fun getDatesInRange(): List<String> {
        val dates = mutableListOf<String>()
        val curr = fromCalendar.clone() as Calendar
        val end = toCalendar.clone() as Calendar

        while (!curr.after(end)) {
            dates.add(sdf.format(curr.time))
            curr.add(Calendar.DATE, 1)
        }
        return dates
    }

    private fun isInvalidRange(): Boolean {
        return toCalendar.before(fromCalendar) && sdf.format(toCalendar.time) != sdf.format(fromCalendar.time)
    }

    private fun generateCSVFromCurrentList() {
        if (fullList.isEmpty()) {
            Toast.makeText(context, "No records to export", Toast.LENGTH_SHORT).show()
            return
        }

        val fileName = "Attendance_${sdf.format(fromCalendar.time)}_to_${sdf.format(toCalendar.time)}.csv"
        val csvHeader = "Date,Name,Email,CheckIn,CheckOut,Status,Vehicle\n"
        val csvData = StringBuilder(csvHeader)

        for (a in fullList) {
            csvData.append("\"${a.time ?: ""}\",")
            csvData.append("\"${a.name ?: ""}\",")
            csvData.append("\"${a.email ?: ""}\",")
            csvData.append("\"${a.checkInTime ?: ""}\",")
            csvData.append("\"${a.checkOutTime ?: ""}\",")
            csvData.append("\"${a.status ?: ""}\",")
            csvData.append("\"${a.vehicleNumber ?: ""}\"\n")
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveFileToDownloads(fileName, csvData.toString())
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun saveFileToDownloads(fileName: String, content: String) {
        val resolver = requireContext().contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "text/csv")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        }

        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
        uri?.let {
            resolver.openOutputStream(it)?.use { stream ->
                stream.write(content.toByteArray())
                Toast.makeText(context, "Saved to Downloads", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun filter(text: String) {
        val filtered = fullList.filter {
            it.name?.contains(text, ignoreCase = true) == true ||
                    it.vehicleNumber?.contains(text, ignoreCase = true) == true
        }
        adapter.updateList(filtered)
    }

    private fun approveCheckOut(item: Attendance) {
        val uid = item.userId ?: return
        val dateKey = item.time ?: sdf.format(Date())
        val currentTime = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())

        val updates = mapOf(
            "checkOutTime" to currentTime,
            "isCheckedOut" to true,
            "isCheckOutApproved" to true
        )

        dbRef.child("Attendance").child(dateKey).child(uid).updateChildren(updates)
            .addOnSuccessListener {
                if (isAdded) {
                    Toast.makeText(context, "Approved", Toast.LENGTH_SHORT).show()
                    loadRangeIntoRecyclerView() // Refresh the list to show updated status
                }
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}