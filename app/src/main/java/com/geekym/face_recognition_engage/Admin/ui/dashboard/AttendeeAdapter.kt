package com.geekym.face_recognition_engage.Admin.ui.dashboard

import android.view.*
import androidx.recyclerview.widget.RecyclerView
import com.geekym.face_recognition_engage.HomeFragments.Homescreen.Attendance.Attendance
import com.geekym.face_recognition_engage.databinding.ItemAttendeeBinding

class AttendeeAdapter(private val onApprove: (Attendance) -> Unit) : RecyclerView.Adapter<AttendeeAdapter.VH>() {

    private var list = mutableListOf<Attendance>()

    class VH(val binding: ItemAttendeeBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val b = ItemAttendeeBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(b)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = list[position]
        holder.binding.apply {
            tvName.text = item.name
            tvTimeInfo.text = "In: ${item.checkInTime} | Out: ${item.checkOutTime}"
            tvPurpose.text = "Purpose: ${item.purpose ?: "General"}"
            tvVehicle.text = "Vehicle: ${item.vehicleNumber ?: "N/A"}"

            // Show button only if user is checked out but not approved
            btnApproveOut.visibility = if (item.isCheckedOut == false ||item.isCheckOutApproved == false)
                View.VISIBLE else View.GONE

            btnApproveOut.setOnClickListener { onApprove(item) }
        }
    }

    override fun getItemCount() = list.size

    fun updateList(newList: List<Attendance>) {
        list = newList.toMutableList()
        notifyDataSetChanged()
    }
}