package com.geekym.face_recognition_engage.HomeFragments.Tools

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.RequiresApi
import androidx.cardview.widget.CardView
import androidx.fragment.app.Fragment
import com.geekym.face_recognition_engage.HomeFragments.Tools.PDFs.PDFs_Activity
import com.geekym.face_recognition_engage.HomeFragments.Tools.StudyMode.StudyProgress_Activity
import com.geekym.face_recognition_engage.HomeFragments.Tools.StudyMode.StudyTimer_Activity
import com.geekym.face_recognition_engage.R

class ToolsFragment : Fragment() {

    private lateinit var userPDFs: CardView
    private lateinit var studyGraph: CardView
    private lateinit var studyTimer: CardView

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Inflate the layout for this fragment
        val view = inflater.inflate(R.layout.fragment_tools, container, false)

        initialization(view)

        userPDFs.setOnClickListener {
            startActivity(Intent(requireContext(), PDFs_Activity::class.java))
        }

        studyTimer.setOnClickListener {
            startActivity(Intent(requireContext(), StudyTimer_Activity::class.java))
        }

        studyGraph.setOnClickListener {
            startActivity(Intent(requireContext(), StudyProgress_Activity::class.java))
        }

        return view
    }

    private fun initialization(view: View) {
        userPDFs = view.findViewById(R.id.pdf_card)
        studyGraph = view.findViewById(R.id.studyGraph_card)
        studyTimer = view.findViewById(R.id.timer_card)
    }
}