package com.geekym.face_recognition_engage.HomeFragments.Tools.StudyMode

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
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

class StudyProgress_Activity : AppCompatActivity() {

    private lateinit var reference: DatabaseReference
    private lateinit var mCubicValueLineChart: ValueLineChart
    private val series = ValueLineSeries()
    private lateinit var gotoTimer: Button
    private lateinit var maxPastWeek: TextView

    @SuppressLint("SimpleDateFormat", "DefaultLocale")
    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_study_progress)

        initialization()

        // Calling User Data from SharedPreference
        val userDataSP = getSharedPreferences("userData", 0)
        val userID = userDataSP.getString("userID", "0") ?: "0"

        val cal = Calendar.getInstance()
        val year = SimpleDateFormat("yyyy").format(cal.time)
        val month = SimpleDateFormat("MMM").format(cal.time)
        val dateStr = SimpleDateFormat("dd").format(cal.time)
        val monthForNoOfDays = SimpleDateFormat("MM").format(cal.time)

        val yearMonthObject = YearMonth.of(year.toInt(), monthForNoOfDays.toInt())
        val daysInMonth = yearMonthObject.lengthOfMonth()
        val todayDate = dateStr.toFloat()

        // To start the Study timer activity
        gotoTimer.setOnClickListener {
            startActivity(Intent(applicationContext, StudyTimer_Activity::class.java))
            finish()
        }

        // Setting up the graph data
        reference.child("Users").child(userID).child("StudyData").child(year).child(month)
            .addValueEventListener(object : ValueEventListener {

                @SuppressLint("SetTextI18n")
                override fun onDataChange(snapshot: DataSnapshot) {
                    val daysTotal = FloatArray(daysInMonth)
                    val lastSeven = FloatArray(9)

                    for (ds in snapshot.children) {
                        val atThatDate = ds.key?.toInt() ?: continue
                        val time1 = ds.child("MaxStudyTime").value?.toString() ?: "00:00:00"

                        val split = time1.split(":")
                        if (split.size == 3) {
                            val hour = split[0].toFloat()
                            val min = split[1].toFloat()
                            val sec = split[2].toFloat()
                            val totalMinF = (hour * 60) + min + (sec / 60)
                            daysTotal[atThatDate - 1] = totalMinF
                        }
                    }

                    var todayDateInteger = todayDate.toInt()
                    var difference = Math.abs(todayDateInteger - 7)
                    var temp = 0
                    var maxVal = 0.0f

                    lastSeven[8] = 0.0f
                    lastSeven[0] = 0.0f

                    if (difference < 8) {
                        for (i in 7 downTo difference + 1) {
                            lastSeven[i] = daysTotal[todayDateInteger - 1]
                            todayDateInteger--
                        }

                        // Adding zero points for leading days
                        for (i in 0..difference) {
                            series.addPoint(ValueLinePoint("0", 0f))
                        }

                        // Adding valid dates
                        for (i in difference + 1 until 9) {
                            series.addPoint(ValueLinePoint(temp.toString(), lastSeven[i]))
                            maxVal = maxOf(maxVal, lastSeven[i])
                            temp++
                        }
                    } else {
                        for (i in 7 downTo 1) {
                            lastSeven[i] = daysTotal[todayDateInteger - 1]
                            todayDateInteger--
                        }

                        for (i in 0 until 9) {
                            series.addPoint(ValueLinePoint(difference.toString(), lastSeven[i]))
                            maxVal = maxOf(maxVal, lastSeven[i])
                            difference++
                        }
                    }

                    maxPastWeek.text = "Max in last 7 days ${String.format("%.2f", maxVal)} minutes"

                    mCubicValueLineChart.apply {
                        setShowDecimal(true)
                        series.color = -0xa9480f // Equivalent to 0xFF56B7F1
                        visibility = View.VISIBLE
                        addSeries(series)
                        startAnimation()
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    private fun initialization() {
        reference = FirebaseDatabase.getInstance().reference
        mCubicValueLineChart = findViewById(R.id.lineChart_study)
        gotoTimer = findViewById(R.id.gotoTimer)
        maxPastWeek = findViewById(R.id.maxPastWeek)
    }
}