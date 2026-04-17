package com.geekym.face_recognition_engage.HomeFragments.Status

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.widget.TextView
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import com.geekym.face_recognition_engage.R
import com.google.firebase.database.*
import org.eazegraph.lib.charts.ValueLineChart
import org.eazegraph.lib.models.ValueLinePoint
import org.eazegraph.lib.models.ValueLineSeries
import java.text.SimpleDateFormat
import java.time.YearMonth
import java.util.*

class Progress_Activity : AppCompatActivity() {

    private lateinit var totalDays: TextView
    private lateinit var presentDays: TextView
    private lateinit var absentDays: TextView
    private lateinit var requireDays: TextView
    private lateinit var reference: DatabaseReference
    private lateinit var mCubicValueLineChart: ValueLineChart

    private var c: Long = 0
    private val series = ValueLineSeries()

    @RequiresApi(Build.VERSION_CODES.O)
    @SuppressLint("SimpleDateFormat")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_progress)

        initialization()

        val userDataSP = applicationContext.getSharedPreferences("userData", Context.MODE_PRIVATE)
        val userID = userDataSP.getString("userID", "0") ?: "0"

        val cal = Calendar.getInstance()
        val year = SimpleDateFormat("yyyy", Locale.getDefault()).format(cal.time)
        val monthName = SimpleDateFormat("MMM", Locale.getDefault()).format(cal.time)
        val month = SimpleDateFormat("MM", Locale.getDefault()).format(cal.time)
        val date = SimpleDateFormat("dd", Locale.getDefault()).format(cal.time)

        val yearMonthObject = YearMonth.of(year.toInt(), month.toInt())
        val daysInMonth = yearMonthObject.lengthOfMonth()
        val todayDate = date.toFloat()

        reference.child("Users").child(userID).child("Attendance").child(year).child(monthName)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                @SuppressLint("SetTextI18n", "DefaultLocale")
                override fun onDataChange(snapshot: DataSnapshot) {
                    c = snapshot.childrenCount

                    val count = c.toFloat()
                    val absent = todayDate - count
                    val percent = (count / todayDate) * 100
                    val expected = ((c + (daysInMonth - todayDate)) / daysInMonth) * 100

                    // Set calculated data in TextView
                    totalDays.text = "Total days in this month: $daysInMonth days"
                    presentDays.text = "Present: ${count.toInt()} days"
                    absentDays.text = "Absent: ${absent.toInt()} days"
                    requireDays.text = "Attendance if daily attended: ${String.format("%.2f", expected)}%"

                    // Set color of the Graph Series based on percentage
                    series.color = when {
                        percent < 30 -> 0xFFFF3F3F.toInt()    // Red
                        percent < 50 -> 0xFFFF5100.toInt()    // Orange
                        percent < 65 -> 0xFFFF9900.toInt()    // Orange-Yellow
                        percent < 75 -> 0xFFFFDD00.toInt()    // Yellow
                        else -> 0xFF4CA456.toInt()            // Green
                    }

                    val graphArray = FloatArray(daysInMonth + 1) // Using FloatArray for performance

                    for (ds in snapshot.children) {
                        val i = ds.key?.toInt() ?: 0
                        if (i < graphArray.size) {
                            graphArray[i] = 1.4f
                        }
                    }

                    for (i in 0 until graphArray.size) {
                        series.addPoint(ValueLinePoint(i.toString(), graphArray[i]))
                    }

                    mCubicValueLineChart.addSeries(series)
                    mCubicValueLineChart.startAnimation()
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun initialization() {
        reference = FirebaseDatabase.getInstance().reference
        totalDays = findViewById(R.id.totalDays)
        presentDays = findViewById(R.id.presentDays)
        absentDays = findViewById(R.id.absentDays)
        requireDays = findViewById(R.id.requireDays)
        mCubicValueLineChart = findViewById(R.id.lineChart)
    }
}