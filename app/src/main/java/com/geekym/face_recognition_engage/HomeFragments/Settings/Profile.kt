package com.geekym.face_recognition_engage.HomeFragments.Settings

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.geekym.face_recognition_engage.R

class Profile : AppCompatActivity() {

    private lateinit var name: TextView
    private lateinit var email: TextView
    private lateinit var collegeID: TextView
    private lateinit var collegeName: TextView
    private lateinit var collegeYear: TextView
    private lateinit var phone: TextView
    private lateinit var profileToEditProfile: Button

    @SuppressLint("SetTextI18n")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        initialization() // Function to initialize the variables

        // Calling User Data from SharedPreference
        val userDataSP = getSharedPreferences("userData", Context.MODE_PRIVATE)
        val spName = userDataSP.getString("name", "0") ?: "0"
        val spEmail = userDataSP.getString("email", "0") ?: "0"
        val spCollegeID = userDataSP.getString("collegeID", "0") ?: "0"
        val spCollegeName = userDataSP.getString("collegeName", "0") ?: "0"
        val spCollegeYear = userDataSP.getString("year", "0") ?: "0"
        val spPhone = userDataSP.getString("phone", "0") ?: "0"

        // Using Kotlin String Templates for cleaner concatenation
        if (spEmail != "0" && spCollegeID != "0" && spName != "0" && spCollegeName != "0") {
            name.text = "Name: $spName"
            email.text = "Email: $spEmail"
            collegeID.text = "College ID: $spCollegeID"
            collegeName.text = "College name: $spCollegeName"
        }

        // Check for Phone/Contact Number
        phone.text = if (spPhone == "0") "Phone: not added" else "Phone: $spPhone"

        // Check for Study Year
        collegeYear.text = if (spCollegeYear == "0") "Year of study: Not Added" else "Year: $spCollegeYear"

        profileToEditProfile.setOnClickListener {
            val intent = Intent(applicationContext, AccountSettings::class.java)
            startActivity(intent)
            finish()
        }
    }

    // Function to initialize the variables
    private fun initialization() {
        name = findViewById(R.id.name)
        email = findViewById(R.id.email)
        collegeID = findViewById(R.id.college_id)
        phone = findViewById(R.id.phone)
        collegeYear = findViewById(R.id.college_year)
        collegeName = findViewById(R.id.college_name)
        profileToEditProfile = findViewById(R.id.ProfileToEdit)
    }
}