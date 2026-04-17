package com.geekym.face_recognition_engage.Admin.ui.notifications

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
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.geekym.face_recognition_engage.Users
import com.geekym.face_recognition_engage.databinding.FragmentNotificationsBinding
import com.google.firebase.database.*
import java.text.SimpleDateFormat
import java.util.*

class NotificationsFragment : Fragment() {

    private var _binding: FragmentNotificationsBinding? = null
    private val binding get() = _binding!!

    private lateinit var dbRef: DatabaseReference
    private lateinit var adapter: UserAdapter
    private var fullUserList = mutableListOf<Users>()
    private var firebaseListener: ValueEventListener? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentNotificationsBinding.inflate(inflater, container, false)
        return binding.root
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dbRef = FirebaseDatabase.getInstance().getReference("Users")

        setupRecyclerView()
        setupStatusSpinner()
        setupSearch()
        fetchUsers()

        // 1. Floating Action Button Logic for Export
        binding.fabExportUsers.setOnClickListener {
            exportUsersToCSV()
        }
    }

    private fun fetchUsers() {
        firebaseListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (_binding == null || !isAdded) return

                fullUserList.clear()
                for (snap in snapshot.children) {
                    val user = snap.getValue(Users::class.java)
                    user?.let { fullUserList.add(it) }
                }
                applyFilters()
            }

            override fun onCancelled(error: DatabaseError) {
                context?.let { Toast.makeText(it, error.message, Toast.LENGTH_SHORT).show() }
            }
        }
        dbRef.addValueEventListener(firebaseListener!!)
    }

    private fun applyFilters() {
        val query = binding.etSearchUser.text.toString().lowercase().trim()
        val status = binding.spinnerStatusFilter.selectedItem?.toString() ?: "All Users"

        val filtered = fullUserList.filter { user ->
            val matchesSearch = user.name?.lowercase()?.contains(query) == true ||
                    user.phone?.contains(query) == true ||
                    user.vehicleNumber?.lowercase()?.contains(query) == true

            val matchesStatus = when (status) {
                "All Users" -> true
                "Unverified" -> user.status == "Unverified" || user.status.isNullOrEmpty()
                else -> user.status == status
            }
            matchesSearch && matchesStatus
        }
        adapter.updateList(filtered)
    }

    private fun setupStatusSpinner() {
        val items = arrayOf("All Users", "Verified", "Unverified", "Blocked")
        val spinnerAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, items)

        binding.spinnerStatusFilter.apply {
            adapter = spinnerAdapter
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(p0: AdapterView<*>?, p1: View?, p2: Int, p3: Long) {
                    applyFilters()
                }
                override fun onNothingSelected(p0: AdapterView<*>?) {}
            }
        }
    }

    private fun setupSearch() {
        binding.etSearchUser.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { applyFilters() }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    private fun setupRecyclerView() {
        // The adapter now receives both the user object and the explicit new status
        adapter = UserAdapter(mutableListOf()) { user, newStatus ->

            val uid = user.id // Ensure 'id' or 'uid' matches your Users data class

            if (uid != null) {
                dbRef.child(uid).child("status").setValue(newStatus)
                    .addOnSuccessListener {
                        // Check if fragment is still attached before showing Toast
                        if (isAdded) {
                            Toast.makeText(context, "User is now $newStatus", Toast.LENGTH_SHORT).show()
                        }
                    }
                    .addOnFailureListener {
                        if (isAdded) {
                            Toast.makeText(context, "Failed to update status", Toast.LENGTH_SHORT).show()
                        }
                    }
            } else {
                Toast.makeText(context, "Error: User ID not found", Toast.LENGTH_SHORT).show()
            }
        }

        binding.rvUserList.apply {
            layoutManager = LinearLayoutManager(context)
            this.adapter = this@NotificationsFragment.adapter
        }
    }
    /**
     * CSV Generation Logic
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun exportUsersToCSV() {
        if (fullUserList.isEmpty()) {
            Toast.makeText(context, "No users to export", Toast.LENGTH_SHORT).show()
            return
        }

        val timestamp = SimpleDateFormat("dd-MM-yyyy_HHmm", Locale.getDefault()).format(Date())
        val fileName = "UserList_$timestamp.csv"

        // CSV Header
        val csvHeader = "ID,Name,Email,Phone,Vehicle,Status\n"
        val csvData = StringBuilder(csvHeader)

        for (user in fullUserList) {
            // Quotes handle data containing commas
            csvData.append("\"${user.id ?: ""}\",")
            csvData.append("\"${user.name ?: ""}\",")
            csvData.append("\"${user.email ?: ""}\",")
            csvData.append("\"${user.phone ?: ""}\",")
            csvData.append("\"${user.vehicleNumber ?: ""}\",")
            csvData.append("\"${user.status ?: "Unverified"}\"\n")
        }

        saveFileToDownloads(fileName, csvData.toString())
    }

    /**
     * Modern Scoped Storage implementation (API 29+)
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun saveFileToDownloads(fileName: String, content: String) {
        val resolver = requireContext().contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "text/csv")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
        }

        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)

        if (uri != null) {
            try {
                resolver.openOutputStream(uri)?.use { outputStream ->
                    outputStream.write(content.toByteArray())
                }
                Toast.makeText(context, "File saved to Downloads folder", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Save failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        firebaseListener?.let { dbRef.removeEventListener(it) }
        super.onDestroyView()
        _binding = null
    }
}