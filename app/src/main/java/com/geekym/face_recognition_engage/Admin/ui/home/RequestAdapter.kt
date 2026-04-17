package com.geekym.face_recognition_engage.Admin.ui.home

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.geekym.face_recognition_engage.HomeFragments.Homescreen.Attendance.Attendance
import com.geekym.face_recognition_engage.databinding.ItemAttendanceRequestBinding

class RequestAdapter(
    private var list: List<Attendance>,
    private val onAction: (Attendance, Boolean) -> Unit
) : RecyclerView.Adapter<RequestAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemAttendanceRequestBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAttendanceRequestBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = list[position]
        holder.binding.apply {
            tvUserName.text = item.name
            tvDetails.text = "Phone: ${item.phone} | Vehicle: ${item.vehicleNumber}"

            if (item.isCheckedIn == true && item.isCheckInApproved == false) {
                tvRequestType.text = "CHECK-IN REQUEST"
                tvTime.text = "Requested at: ${item.checkInTime}"
            } else {
                tvRequestType.text = "CHECK-OUT REQUEST"
                tvTime.text = "Requested at: ${item.checkOutTime}"
            }

            btnAccept.setOnClickListener { onAction(item, true) }
            btnReject.setOnClickListener { onAction(item, false) }
        }
    }

    override fun getItemCount() = list.size

    fun updateList(newList: List<Attendance>) {
        list = newList
        notifyDataSetChanged()
    }
}