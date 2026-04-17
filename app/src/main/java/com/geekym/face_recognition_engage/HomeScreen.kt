package com.geekym.face_recognition_engage

import android.annotation.SuppressLint
import android.app.Dialog
import android.os.Build
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.fragment.app.Fragment
//import com.geekym.face_recognition_engage.HomeFragments.Homescreen.home_Fragment
import com.geekym.face_recognition_engage.HomeFragments.Settings.settings_Fragment
import com.geekym.face_recognition_engage.HomeFragments.Status.status_Fragment
import com.geekym.face_recognition_engage.HomeFragments.Tools.ToolsFragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.navigation.NavigationView
import com.google.firebase.database.*

class HomeScreen : AppCompatActivity() {

    private lateinit var bottomBar: BottomNavigationView
    private lateinit var drawerLayout: DrawerLayout
    private lateinit var navView: NavigationView
    private lateinit var reference: DatabaseReference
    private var dialog: Dialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_homescreen)

        val toolbar: Toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)

        initialization()

        // Sidebar Toggle setup
        val toggle = ActionBarDrawerToggle(
            this, drawerLayout, toolbar,
            R.string.navigation_drawer_open, R.string.navigation_drawer_close
        )
        drawerLayout.addDrawerListener(toggle)
        toggle.syncState()

        val userDataSP = getSharedPreferences("userData", MODE_PRIVATE)
        val userID = userDataSP.getString("userID", "0") ?: "0"

        // Syncing Firebase data with SharedPreferences and Sidebar Header
        reference.child("Users").child(userID).addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val userProfile = snapshot.getValue(Users::class.java)
                userProfile?.let { user ->
                    // Update Sidebar Header UI
                    val headerView = navView.getHeaderView(0)
//                    headerView.findViewById<TextView>(R.id.nav_name).text = user.name
//                    headerView.findViewById<TextView>(R.id.nav_email).text = user.id

                    userDataSP.edit().apply {
                        putString("name", user.name)
                        putString("phone", user.phone)
//                        putString("year", user.year)
                        putString("collegeID", user.id)
//                        putString("collegeName", user.college)
                        apply()
                    }
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        })

        // Set default fragment
        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.main, status_Fragment())
                .commit()
        }

        // Drawer Item Clicks (Syncing with BottomBar logic)
        navView.setNavigationItemSelectedListener { item ->
            val fragment: Fragment? = when (item.itemId) {
//                R.id.home -> { bottomBar.selectedItemId = R.id.home; home_Fragment() }
                R.id.scan -> { bottomBar.selectedItemId = R.id.scan; status_Fragment() }
                R.id.tools -> { bottomBar.selectedItemId = R.id.tools; ToolsFragment() }
                R.id.settings -> { bottomBar.selectedItemId = R.id.settings; settings_Fragment() }
                else -> null
            }

            fragment?.let {
                supportFragmentManager.beginTransaction().replace(R.id.main, it).commit()
            }
            drawerLayout.closeDrawer(GravityCompat.START)
            true
        }

        // Bottom Bar Clicks
        bottomBar.selectedItemId = R.id.home
        bottomBar.setOnItemSelectedListener { item ->
            val fragment: Fragment = when (item.itemId) {
//                R.id.home -> home_Fragment()
                R.id.scan -> status_Fragment()
                R.id.tools -> ToolsFragment()
                R.id.settings -> settings_Fragment()
                else -> return@setOnItemSelectedListener false
            }
            supportFragmentManager.beginTransaction().replace(R.id.main, fragment).commit()
            true
        }
    }

    private fun initialization() {
        bottomBar = findViewById(R.id.bottomBar)
        drawerLayout = findViewById(R.id.drawer_layout)
        navView = findViewById(R.id.nav_view)
        reference = FirebaseDatabase.getInstance().reference
    }

    override fun onBackPressed() {
        super.onBackPressed()
        if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START)
        } else {
            showExitDialog()
        }
    }

    @SuppressLint("UseCompatLoadingForDrawables", "SetTextI18n")
    private fun showExitDialog() {
        dialog = Dialog(this).apply {
            setContentView(R.layout.custom_dialog)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                window?.setBackgroundDrawable(getDrawable(R.drawable.custom_dialog_background))
            }
            window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            setCancelable(false)

            findViewById<Button>(R.id.proceed).apply {
                text = "Exit"
                background = getDrawable(R.drawable.negative)
                setOnClickListener { finishAffinity() }
            }
            findViewById<Button>(R.id.cancel).setOnClickListener { dismiss() }
            findViewById<TextView>(R.id.dialog_title).text = "Confirm exit"
            findViewById<TextView>(R.id.dialog_description).text = "Do you really want to exit?"
            show()
        }
    }
}