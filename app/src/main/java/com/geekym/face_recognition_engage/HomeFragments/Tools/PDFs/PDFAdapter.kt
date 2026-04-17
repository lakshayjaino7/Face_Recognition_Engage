package com.geekym.face_recognition_engage.HomeFragments.Tools.PDFs

import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.firebase.ui.database.FirebaseRecyclerAdapter
import com.firebase.ui.database.FirebaseRecyclerOptions
import com.geekym.face_recognition_engage.R

class PDFAdapter(options: FirebaseRecyclerOptions<PDFsModel>) :
    FirebaseRecyclerAdapter<PDFsModel, PDFAdapter.MyViewHolder>(options) {

    override fun onBindViewHolder(holder: MyViewHolder, position: Int, model: PDFsModel) {
        // Setting the file name using Kotlin property access
        holder.header.text = model.filename

        holder.itemView.setOnClickListener {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(model.fileurl)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            holder.itemView.context.startActivity(intent)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MyViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.pdf_layout_list, parent, false)
        return MyViewHolder(view)
    }

    class MyViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        // 'val' is preferred here as these references shouldn't change
        val header: TextView = itemView.findViewById(R.id.notes_title)
    }
}