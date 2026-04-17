package com.geekym.face_recognition_engage.HomeFragments.Status.Attendees

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.firebase.ui.database.FirebaseRecyclerAdapter
import com.firebase.ui.database.FirebaseRecyclerOptions
import com.geekym.face_recognition_engage.R

class MyAdapter(options: FirebaseRecyclerOptions<ModelClass>) :
    FirebaseRecyclerAdapter<ModelClass, MyAdapter.MyViewHolder>(options) {

    @SuppressLint("SetTextI18n")
    override fun onBindViewHolder(holder: MyViewHolder, position: Int, model: ModelClass) {
        // Using Kotlin String Templates for cleaner concatenation
        holder.name.text = "Name: ${model.name}"
        holder.id.text = "ID: ${model.id}"
        holder.time.text = "Time: ${model.time}"
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MyViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.list_layout, parent, false)
        return MyViewHolder(view)
    }

    // In Kotlin, nested classes are 'static' by default
    class MyViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val name: TextView = itemView.findViewById(R.id.nameDisplay)
        val id: TextView = itemView.findViewById(R.id.collegeIdDisplay)
        val time: TextView = itemView.findViewById(R.id.timeDisplay)
    }
}