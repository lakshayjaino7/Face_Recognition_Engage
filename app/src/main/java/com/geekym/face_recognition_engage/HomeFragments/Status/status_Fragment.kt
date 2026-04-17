package com.geekym.face_recognition_engage.HomeFragments.Status

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.cardview.widget.CardView
import androidx.fragment.app.Fragment
import com.geekym.face_recognition_engage.HomeFragments.Status.Attendees.Attendees
import com.geekym.face_recognition_engage.R

class status_Fragment : Fragment() {

    private lateinit var attendeesList: CardView
    private lateinit var userProgress: CardView

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_status_, container, false)

        initialization(view) // Function to initialize variables

        // Calling User Data from SharedPreference
        val userDataSP = requireContext().getSharedPreferences("userData", Context.MODE_PRIVATE)
        val adminStatus = userDataSP.getString("admin", "0")

        // Hide attendees list if user is not an admin
        if (adminStatus == "false") {
            attendeesList.visibility = View.GONE
        }

        // Set Click Listeners
        attendeesList.setOnClickListener { intentNow<Attendees>() }

        userProgress.setOnClickListener { intentNow<Progress_Activity>() }

        return view
    }

    /**
     * Using Kotlin Reified Generics to handle Intents cleanly.
     * This allows you to call intentNow<TargetActivity>()
     */
    private inline fun <reified T : Any> intentNow() {
        val intent = Intent(context, T::class.java)
        startActivity(intent)
    }

    private fun initialization(view: View) {
        attendeesList = view.findViewById(R.id.attendees_card)
        userProgress = view.findViewById(R.id.progress_card)
    }
}