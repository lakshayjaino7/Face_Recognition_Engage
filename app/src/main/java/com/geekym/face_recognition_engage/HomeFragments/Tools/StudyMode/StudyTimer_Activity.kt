package com.geekym.face_recognition_engage.HomeFragments.Tools.StudyMode

import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import com.geekym.face_recognition_engage.R
import com.google.firebase.database.*
import com.pranavpandey.android.dynamic.toasts.DynamicToast
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.*

@RequiresApi(Build.VERSION_CODES.O)
class StudyTimer_Activity : AppCompatActivity() {

    private lateinit var textView: TextView
    private lateinit var maxStudiedTime: TextView
    private lateinit var start: Button
    private lateinit var pause: Button
    private lateinit var reset: Button
    private lateinit var gotoProgress: Button
    private lateinit var audioState: ImageView

    private var millisecondTime = 0L
    private var startTime = 0L
    private var timeBuff = 0L
    private var updateTime = 0L
    private var seconds = 0
    private var minutes = 0

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var reference: DatabaseReference
    private lateinit var audioManager: AudioManager

    private val runnable: Runnable = object : Runnable {
        @SuppressLint("DefaultLocale")
        override fun run() {
            millisecondTime = SystemClock.uptimeMillis() - startTime
            updateTime = timeBuff + millisecondTime
            seconds = (updateTime / 1000).toInt()
            minutes = seconds / 60
            val hours = minutes / 60
            seconds %= 60
            minutes %= 60 // Added to fix minutes rolling over 60

            val time = String.format("%02d:%02d:%02d", hours, minutes, seconds)
            textView.text = time
            handler.postDelayed(this, 0)
        }
    }

    @SuppressLint("SetTextI18n", "SimpleDateFormat", "UseCompatLoadingForDrawables")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_study_timer)

        initialization()

        pause.visibility = View.GONE
        reset.visibility = View.GONE

        gotoProgress.setOnClickListener {
            startActivity(Intent(applicationContext, StudyProgress_Activity::class.java))
            finish()
        }

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!notificationManager.isNotificationPolicyAccessGranted) {
            val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
            DynamicToast.make(this, "Please grant DND mode access").show()
            startActivity(intent)
        }

        val userDataSP = getSharedPreferences("userData", 0)
        val userID = userDataSP.getString("userID", "0") ?: "0"

        val calendar = Calendar.getInstance()
        val year = SimpleDateFormat("yyyy").format(calendar.time)
        val month = SimpleDateFormat("MMM").format(calendar.time)
        val date = SimpleDateFormat("dd").format(calendar.time)

        val studyRef = reference.child("Users").child(userID).child("StudyData").child(year).child(month).child(date).child("MaxStudyTime")

        studyRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val dbStringTime = snapshot.value?.toString() ?: "00:00:00"
                maxStudiedTime.text = dbStringTime
            }
            override fun onCancelled(error: DatabaseError) {}
        })

        start.setOnClickListener {
            pause.visibility = View.VISIBLE
            startTime = SystemClock.uptimeMillis()
            handler.postDelayed(runnable, 0)
            reset.isEnabled = false
            reset.visibility = View.INVISIBLE
            start.visibility = View.INVISIBLE
            audioManager.ringerMode = AudioManager.RINGER_MODE_VIBRATE
            audioState.background = getDrawable(R.drawable.vibrate)
        }

        pause.setOnClickListener {
            timeBuff += millisecondTime
            handler.removeCallbacks(runnable)
            reset.isEnabled = true
            reset.visibility = View.VISIBLE
            start.visibility = View.VISIBLE
            start.text = "Resume"
            pause.visibility = View.INVISIBLE
            audioManager.ringerMode = AudioManager.RINGER_MODE_NORMAL
            audioState.background = getDrawable(R.drawable.ringer)

            val currTime = textView.text.toString()
            val df = SimpleDateFormat("HH:mm:ss") // Use HH for 24hr parsing

            studyRef.addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val dbStringTime = snapshot.value?.toString() ?: "00:00:00"
                    try {
                        val currDate = df.parse(currTime)
                        val dbDate = df.parse(dbStringTime)

                        if (dbDate != null && currDate != null && dbDate.before(currDate)) {
                            studyRef.setValue(currTime)
                        }
                    } catch (e: ParseException) {
                        e.printStackTrace()
                    }
                }
                override fun onCancelled(error: DatabaseError) {}
            })
        }

        reset.setOnClickListener {
            pause.visibility = View.INVISIBLE
            reset.visibility = View.INVISIBLE
            start.text = "Start"
            millisecondTime = 0L
            startTime = 0L
            timeBuff = 0L
            updateTime = 0L
            seconds = 0
            minutes = 0
            textView.text = "00:00:00"
        }
    }

    private fun initialization() {
        reference = FirebaseDatabase.getInstance().reference
        textView = findViewById(R.id.TextView)
        start = findViewById(R.id.start)
        pause = findViewById(R.id.pause)
        reset = findViewById(R.id.reset)
        maxStudiedTime = findViewById(R.id.maxStudyTime)
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audioState = findViewById(R.id.audioState)
        gotoProgress = findViewById(R.id.gotoStudyProgress)
    }
}