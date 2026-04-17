package com.geekym.face_recognition_engage.HomeFragments.Tools.PDFs

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.facebook.shimmer.ShimmerFrameLayout
import com.firebase.ui.database.FirebaseRecyclerOptions
import com.geekym.face_recognition_engage.R
import com.google.firebase.database.FirebaseDatabase

class PDFs_Activity : AppCompatActivity() {

    private lateinit var addNote: ImageView
    private lateinit var notesList: RecyclerView
    private lateinit var notesAdapter: PDFAdapter
    private lateinit var shimmerViewContainer: ShimmerFrameLayout

    @SuppressLint("SetTextI18n")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pdfs)

        initialization() // Initialize variables

        // Calling User Data from SharedPreference
        val userDataSP = getSharedPreferences("userData", Context.MODE_PRIVATE)
        val collegeName = userDataSP.getString("collegeName", "0") ?: "0"
        val isAdmin = userDataSP.getString("admin", "0")

        if (isAdmin == "false") {
            addNote.visibility = View.GONE
        }

        addNote.setOnClickListener {
            startActivity(Intent(this, Add_PDF_Activity::class.java))
        }

        shimmerViewContainer.startShimmer()
        shimmerViewContainer.visibility = View.VISIBLE

        notesList.layoutManager = LinearLayoutManager(this)

        val layout = findViewById<LinearLayout>(R.id.emptyState)
        val errorText = layout.findViewById<TextView>(R.id.error)

        val query = FirebaseDatabase.getInstance().reference.child("PDFs").child(collegeName)
        val options = FirebaseRecyclerOptions.Builder<PDFsModel>()
            .setQuery(query, PDFsModel::class.java)
            .build()

        notesAdapter = PDFAdapter(options)

        // Handle initial state
        if (notesAdapter.itemCount == 0) {
            notesList.visibility = View.GONE
            shimmerViewContainer.startShimmer()
            layout.visibility = View.INVISIBLE
            shimmerViewContainer.visibility = View.VISIBLE

            Handler(Looper.getMainLooper()).postDelayed({
                shimmerViewContainer.visibility = View.INVISIBLE

                if (isNetworkAvailable()) {
                    if (notesAdapter.itemCount == 0) {
                        layout.visibility = View.VISIBLE
                        errorText.text = "No PDFs Found!"
                    }
                } else {
                    notesList.visibility = View.INVISIBLE
                    errorText.text = "Please check Internet!"
                    layout.visibility = View.VISIBLE
                }
            }, 2000)

        } else {
            showList(layout)
        }

        // Observer for changes in the Firebase Adapter
        notesAdapter.registerAdapterDataObserver(object : RecyclerView.AdapterDataObserver() {
            override fun onChanged() = checkEmpty()
            override fun onItemRangeInserted(positionStart: Int, itemCount: Int) = checkEmpty()
            override fun onItemRangeRemoved(positionStart: Int, itemCount: Int) = checkEmpty()

            private fun checkEmpty() {
                if (notesAdapter.itemCount == 0) {
                    notesList.visibility = View.GONE
                    layout.visibility = View.INVISIBLE
                    shimmerViewContainer.visibility = View.VISIBLE
                    shimmerViewContainer.startShimmer()

                    Handler(Looper.getMainLooper()).postDelayed({
                        shimmerViewContainer.visibility = View.INVISIBLE
                        errorText.text = "No PDFs Found!"
                        layout.visibility = View.VISIBLE
                    }, 2000)
                } else {
                    showList(layout)
                }
            }
        })
    }

    private fun showList(layout: LinearLayout) {
        notesList.visibility = View.VISIBLE
        layout.visibility = View.INVISIBLE
        shimmerViewContainer.visibility = View.GONE
        if (notesList.adapter == null) notesList.adapter = notesAdapter
    }

    private fun isNetworkAvailable(): Boolean {
        val connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
    }

    override fun onStart() {
        super.onStart()
        notesList.visibility = View.VISIBLE
        notesAdapter.startListening()
    }

    override fun onStop() {
        super.onStop()
        notesAdapter.stopListening()
        notesList.visibility = View.GONE
    }

    private fun initialization() {
        addNote = findViewById(R.id.notes_fab)
        shimmerViewContainer = findViewById(R.id.shimmerFrameLayout)
        notesList = findViewById(R.id.notes_list)
    }
}