package com.aabid.selfattendance

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView

// Data class to hold item information (percentage ko Int kar diya hai)
data class AttendanceItem(val subjectName: String, val percentage: Int)

class AttendanceAdapter(private var itemList: List<AttendanceItem>) : RecyclerView.Adapter<AttendanceAdapter.AttendanceViewHolder>() {

    class AttendanceViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val subjectName: TextView = view.findViewById(R.id.subject_name_text)
        val percentage: TextView = view.findViewById(R.id.percentage_text)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AttendanceViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_subject, parent, false)
        return AttendanceViewHolder(view)
    }

    override fun onBindViewHolder(holder: AttendanceViewHolder, position: Int) {
        val item = itemList[position]
        holder.subjectName.text = item.subjectName
        holder.percentage.text = "${item.percentage}%"

        // Percentage ke aadhar par Color logic
        val context = holder.itemView.context
        when {
            item.percentage == 0 -> {
                holder.percentage.background = ContextCompat.getDrawable(context, R.drawable.circle_background_red)
                holder.percentage.setTextColor(ContextCompat.getColor(context, R.color.red))
            }
            item.percentage >= 1 && item.percentage < 100 -> {
                holder.percentage.background = ContextCompat.getDrawable(context, R.drawable.circle_background_orange)
                holder.percentage.setTextColor(ContextCompat.getColor(context, R.color.orange))
            }
            item.percentage == 100 -> {
                holder.percentage.background = ContextCompat.getDrawable(context, R.drawable.circle_background_green)
                holder.percentage.setTextColor(ContextCompat.getColor(context, R.color.green))
            }
            else -> { // Default case
                holder.percentage.background = ContextCompat.getDrawable(context, R.drawable.circle_background_red)
                holder.percentage.setTextColor(ContextCompat.getColor(context, R.color.red))
            }
        }
    }

    override fun getItemCount() = itemList.size

    fun updateData(newItemList: List<AttendanceItem>) {
        itemList = newItemList
        notifyDataSetChanged()
    }
}

