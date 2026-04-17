package com.geekym.face_recognition_engage.HomeFragments.Settings

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import com.geekym.face_recognition_engage.HomeScreen
import com.geekym.face_recognition_engage.R
import com.google.firebase.database.*
import com.pranavpandey.android.dynamic.toasts.DynamicToast
import java.text.SimpleDateFormat
import java.util.*

class AccountSettings : AppCompatActivity() {

    private lateinit var confirm: Button
    private lateinit var reference: DatabaseReference
    private lateinit var nameEdit: EditText
    private lateinit var phoneEdit: EditText
    private lateinit var yearEdit: EditText
    private var dataChanged = false

    @SuppressLint("SetTextI18n", "SimpleDateFormat", "UseCompatLoadingForDrawables")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_account_settings)

        initialization()

        // Calling User Data from SharedPreference
        val userDataSP = getSharedPreferences("userData", MODE_PRIVATE)
        val spName = userDataSP.getString("name", "0") ?: "0"
        val spCollegeYear = userDataSP.getString("year", "0") ?: "0"
        val spPhone = userDataSP.getString("phone", "0") ?: "0"
        val userID = userDataSP.getString("userID", "0") ?: "0"

        // Setting Hints
        if (spName != "0") nameEdit.hint = spName

        yearEdit.hint = if (spCollegeYear != "0") spCollegeYear else "Add Study Year"

        phoneEdit.hint = if (spPhone != "0") spPhone else "Add Phone No."

        confirm.setOnClickListener {
            val cal = Calendar.getInstance()

            val year = SimpleDateFormat("yyyy", Locale.getDefault()).format(cal.time)
            val month = SimpleDateFormat("MMM", Locale.getDefault()).format(cal.time)
            val date = SimpleDateFormat("dd", Locale.getDefault()).format(cal.time)

            val inputName = nameEdit.text.toString().trim()
            val inputPhone = phoneEdit.text.toString().trim()
            val inputYear = yearEdit.text.toString().trim()

            // Update Year
            if (inputYear.isNotEmpty() && inputYear != spCollegeYear) {
                reference.child("Users").child(userID).child("year").setValue(inputYear)
                yearEdit.hint = inputYear
                userDataSP.edit().putString("year", inputYear).apply()
                dataChanged = true
            } else if (inputYear.isNotEmpty() && inputYear == spCollegeYear) {
                DynamicToast.makeError(this, "Same year entered").show()
                return@setOnClickListener
            }

            // Update Phone
            if (inputPhone.length == 10 && inputPhone != spPhone) {
                reference.child("Users").child(userID).child("phone").setValue(inputPhone)
                phoneEdit.hint = inputPhone
                userDataSP.edit().putString("phone", inputPhone).apply()
                dataChanged = true
            } else if (inputPhone.isNotEmpty() && inputPhone == spPhone) {
                DynamicToast.makeError(this, "Same phone no. entered").show()
                return@setOnClickListener
            } else if (inputPhone.isNotEmpty() && inputPhone.length != 10) {
                DynamicToast.makeError(this, "Number should be 10 digits").show()
                return@setOnClickListener
            }

            // Update Name
            if (inputName.isNotEmpty() && inputName != spName) {
                reference.child("Users").child(userID).child("name").setValue(inputName)
                nameEdit.hint = inputName

                val collegeName = userDataSP.getString("collegeName", "") ?: ""

                userDataSP.edit().apply {
                    putString("name", inputName)
                    apply()
                }
                dataChanged = true

                // Update Attendance Log if user exists in today's list
                reference.child("Attendees").child(collegeName).child(year).child(month).child(date)
                    .addListenerForSingleValueEvent(object : ValueEventListener {
                        override fun onDataChange(snapshot: DataSnapshot) {
                            if (snapshot.hasChild(userID)) {
                                reference.child("Attendees").child(collegeName).child(year)
                                    .child(month).child(date).child(userID).child("name").setValue(inputName)
                            }
                        }
                        override fun onCancelled(error: DatabaseError) {}
                    })
            } else if (inputName.isNotEmpty() && inputName == spName) {
                DynamicToast.makeError(this, "Same name entered").show()
                return@setOnClickListener
            }

            // Finalizing
            if (dataChanged) {
                DynamicToast.makeSuccess(this, "Profile updated successfully").show()
            } else {
                DynamicToast.make(this, "No changes found").show()
            }

            startActivity(Intent(applicationContext, HomeScreen::class.java))
            finish()
        }
    }

    private fun initialization() {
        reference = FirebaseDatabase.getInstance().reference
        nameEdit = findViewById(R.id.editName)
        phoneEdit = findViewById(R.id.editPhone)
        yearEdit = findViewById(R.id.editCollegeYear)
        confirm = findViewById(R.id.confirm)
    }
}