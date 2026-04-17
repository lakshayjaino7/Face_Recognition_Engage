package com.geekym.face_recognition_engage.Admin.ui.notifications

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.geekym.face_recognition_engage.R
import com.geekym.face_recognition_engage.Users

class UserAdapter(
    private var userList: List<Users>,
    private val onStatusUpdate: (user: Users, newStatus: String) -> Unit
) : RecyclerView.Adapter<UserAdapter.UserViewHolder>() {

    private var displayList: List<Users> = userList

    class UserViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val name: TextView = view.findViewById(R.id.user_name_item)
        val email: TextView = view.findViewById(R.id.user_email_item)
        val phone: TextView = view.findViewById(R.id.user_phone_item)
        val vehicle: TextView = view.findViewById(R.id.user_vehicle_item)
        val status: TextView = view.findViewById(R.id.user_status_item)

        // New Buttons
        val verifyBtn: Button = view.findViewById(R.id.btn_verify_user)
        val blockBtn: Button = view.findViewById(R.id.btn_block_user)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_user_admin, parent, false)
        return UserViewHolder(view)
    }

    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
        val user = displayList[position]
        holder.name.text = user.name ?: "Unknown"
        holder.email.text = user.email ?: "N/A"
        holder.phone.text = user.phone ?: "No Phone"
        holder.vehicle.text = user.vehicleNumber ?: "No Vehicle"

        val status = user.status ?: "Unverified"
        holder.status.text = status

        // Dynamic UI Logic
        when (status) {
            "Verified" -> {
                holder.status.setTextColor(Color.parseColor("#10B981"))
                holder.verifyBtn.visibility = View.GONE // Already verified
                holder.blockBtn.visibility = View.VISIBLE
            }
            "Blocked" -> {
                holder.status.setTextColor(Color.parseColor("#EF4444"))
                holder.verifyBtn.visibility = View.VISIBLE
                holder.blockBtn.visibility = View.GONE // Already blocked
            }
            else -> { // Pending / Unverified
                holder.status.setTextColor(Color.parseColor("#F59E0B"))
                holder.verifyBtn.visibility = View.VISIBLE
                holder.blockBtn.visibility = View.VISIBLE
            }
        }

        holder.verifyBtn.setOnClickListener { onStatusUpdate(user, "Verified") }
        holder.blockBtn.setOnClickListener { onStatusUpdate(user, "Blocked") }
    }

    override fun getItemCount() = displayList.size

    fun updateList(newList: List<Users>) {
        displayList = newList
        notifyDataSetChanged()
    }
}