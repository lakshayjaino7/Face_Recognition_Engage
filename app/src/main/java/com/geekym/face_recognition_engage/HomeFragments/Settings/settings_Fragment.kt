package com.geekym.face_recognition_engage.HomeFragments.Settings

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.geekym.face_recognition_engage.Authentication.SignIn_Activity
import com.geekym.face_recognition_engage.R
import com.google.firebase.auth.FirebaseAuth

class settings_Fragment : Fragment() {

    private lateinit var logout: ImageButton
    private lateinit var name: TextView
    private lateinit var privacyPolicy: CardView
    private lateinit var profile: CardView
    private lateinit var accountSettings: CardView
    private lateinit var accountIncompleteIndicator: ImageView

    @SuppressLint("SimpleDateFormat", "SetTextI18n", "UseCompatLoadingForDrawables", "ObsoleteSdkInt")
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_settings, container, false)

        initialization(view) // Function to initialize variables

        profile.setOnClickListener {
            startActivity(Intent(context, Profile::class.java))
        }

        accountSettings.setOnClickListener {
            startActivity(Intent(context, AccountSettings::class.java))
        }

        privacyPolicy.setOnClickListener {
            val url = "https://pages.flycricket.io/presin/privacy.html"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            startActivity(intent)
        }

        // Calling User Data from SharedPreference
        val userDataSP = requireContext().getSharedPreferences("userData", Context.MODE_PRIVATE)
        val spName = userDataSP.getString("name", "0") ?: "0"
        val spPhone = userDataSP.getString("phone", "0") ?: "0"
        val spYear = userDataSP.getString("year", "0") ?: "0"

        // Check if account details are missing
        accountIncompleteIndicator.visibility = if (spPhone == "0" && spYear == "0") {
            View.VISIBLE
        } else {
            View.GONE
        }

        if (spName != "0") {
            name.text = "Hi, $spName"
        }

        logout.setOnClickListener {
            showLogoutDialog()
        }

        return view
    }

    private fun showLogoutDialog() {
        val dialog = Dialog(requireContext())
        dialog.setContentView(R.layout.custom_dialog)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            dialog.window?.setBackgroundDrawable(
                ContextCompat.getDrawable(requireContext(), R.drawable.custom_dialog_background)
            )
        }

        dialog.window?.apply {
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            attributes.windowAnimations = R.style.animation
        }

        dialog.setCancelable(false)

        val proceed = dialog.findViewById<Button>(R.id.proceed)
        val cancel = dialog.findViewById<Button>(R.id.cancel)
        val title = dialog.findViewById<TextView>(R.id.dialog_title)
        val description = dialog.findViewById<TextView>(R.id.dialog_description)

        proceed.text = "Logout"
        proceed.background = ContextCompat.getDrawable(requireContext(), R.drawable.negative)
        title.text = "Confirm logout"
        description.text = "Do you really want to logout?"

        proceed.setOnClickListener {
            dialog.dismiss()
            logoutFun()
        }

        cancel.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    private fun logoutFun() {
        val userDataSP = requireContext().getSharedPreferences("userData", Context.MODE_PRIVATE)
        userDataSP.edit().clear().apply()

        FirebaseAuth.getInstance().signOut()

        val intent = Intent(context, SignIn_Activity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        startActivity(intent)
        requireActivity().finish()
    }

    private fun initialization(view: View) {
        logout = view.findViewById(R.id.logout_button)
        name = view.findViewById(R.id.usernameDisplay)
        privacyPolicy = view.findViewById(R.id.privacyPolicy_Card)
        accountSettings = view.findViewById(R.id.account_Card)
        profile = view.findViewById(R.id.profile_Card)
        accountIncompleteIndicator = view.findViewById(R.id.accountIncompleteIndicator)
    }
}