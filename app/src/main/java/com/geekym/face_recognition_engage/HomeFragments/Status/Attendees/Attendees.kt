package com.geekym.face_recognition_engage.HomeFragments.Status.Attendees

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.facebook.shimmer.ShimmerFrameLayout
import com.firebase.ui.database.FirebaseRecyclerOptions
import com.geekym.face_recognition_engage.R
import com.google.firebase.database.FirebaseDatabase
import java.text.SimpleDateFormat
import java.util.*

class Attendees : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var myAdapter: MyAdapter // Ensure your adapter class name matches (usually PascalCase)
    private lateinit var shimmerViewContainer: ShimmerFrameLayout
    private lateinit var dateDisplay: TextView
    private lateinit var emptyStateLayout: LinearLayout

    @SuppressLint("SimpleDateFormat", "SetTextI18n")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_attendees)

        initialization()

        // Calling User Data from SharedPreference
        val userDataSP = getSharedPreferences("userData", Context.MODE_PRIVATE)
        val collegeName = userDataSP.getString("collegeName", "0") ?: "0"

        shimmerViewContainer.startShimmer()
        shimmerViewContainer.visibility = View.VISIBLE

        val cal = Calendar.getInstance()
        val year = SimpleDateFormat("yyyy", Locale.getDefault()).format(cal.time)
        val month = SimpleDateFormat("MMM", Locale.getDefault()).format(cal.time)
        val date = SimpleDateFormat("dd", Locale.getDefault()).format(cal.time)
        val fullDate = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(cal.time)

        dateDisplay.text = fullDate

        // Firebase data -> RecyclerView setup
        val query = FirebaseDatabase.getInstance().reference
            .child("Attendees")
            .child(collegeName)
            .child(year)
            .child(month)
            .child(date)

        val options = FirebaseRecyclerOptions.Builder<ModelClass>()
            .setQuery(query, ModelClass::class.java)
            .build()

        myAdapter = MyAdapter(options)

        // Logic for checking initial state
        if (myAdapter.itemCount == 0) {
            recyclerView.visibility = View.GONE
            shimmerViewContainer.startShimmer()
            emptyStateLayout.visibility = View.INVISIBLE
            shimmerViewContainer.visibility = View.VISIBLE

            Handler(Looper.getMainLooper()).postDelayed({
                shimmerViewContainer.visibility = View.INVISIBLE

                if (isNetworkAvailable()) {
                    if (myAdapter.itemCount == 0) {
                        emptyStateLayout.visibility = View.VISIBLE
                    }
                } else {
                    recyclerView.visibility = View.INVISIBLE
                    val errorText = emptyStateLayout.findViewById<TextView>(R.id.error)
                    errorText.text = "Please check Internet!"
                    emptyStateLayout.visibility = View.VISIBLE
                }
            }, 2000)
        } else {
            emptyStateLayout.visibility = View.INVISIBLE
            shimmerViewContainer.visibility = View.GONE
            recyclerView.adapter = myAdapter
        }

        // Register observer for real-time data changes
        myAdapter.registerAdapterDataObserver(object : RecyclerView.AdapterDataObserver() {
            override fun onChanged() = checkEmpty()
            override fun onItemRangeInserted(positionStart: Int, itemCount: Int) = checkEmpty()
            override fun onItemRangeRemoved(positionStart: Int, itemCount: Int) = checkEmpty()

            fun checkEmpty() {
                if (myAdapter.itemCount == 0) {
                    recyclerView.visibility = View.GONE
                    emptyStateLayout.visibility = View.INVISIBLE
                    shimmerViewContainer.visibility = View.VISIBLE
                    shimmerViewContainer.startShimmer()

                    Handler(Looper.getMainLooper()).postDelayed({
                        shimmerViewContainer.stopShimmer()
                        shimmerViewContainer.visibility = View.INVISIBLE
                        emptyStateLayout.visibility = View.VISIBLE
                    }, 2000)
                } else {
                    emptyStateLayout.visibility = View.INVISIBLE
                    shimmerViewContainer.stopShimmer()
                    shimmerViewContainer.visibility = View.GONE
                    recyclerView.visibility = View.VISIBLE
                    if (recyclerView.adapter == null) recyclerView.adapter = myAdapter
                }
            }
        })
    }

    private fun isNetworkAvailable(): Boolean {
        val connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val activeNetwork = connectivityManager.getNetworkCapabilities(network) ?: return false
        return when {
            activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> true
            activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> true
            else -> false
        }
    }

    override fun onStart() {
        super.onStart()
        recyclerView.visibility = View.VISIBLE
        myAdapter.startListening()
    }

    override fun onStop() {
        super.onStop()
        myAdapter.stopListening()
        recyclerView.visibility = View.GONE
    }

    private fun initialization() {
        recyclerView = findViewById(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)
        shimmerViewContainer = findViewById(R.id.shimmerFrameLayout)
        dateDisplay = findViewById(R.id.date)
        emptyStateLayout = findViewById(R.id.emptyState)
    }
}