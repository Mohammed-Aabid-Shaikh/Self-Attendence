package com.aabid.selfattendance

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView

// Data class to hold the information for each item in the list
data class SearchAttendanceItem(val name: String, val percentage: Int, val status: String)

class SearchAttendanceAdapter(private var itemList: List<SearchAttendanceItem>) : RecyclerView.Adapter<SearchAttendanceAdapter.ViewHolder>() {

    /**
     * ViewHolder class to hold the views for each item.
     * It caches the views to avoid expensive findViewById calls.
     */
    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val subjectName: TextView = view.findViewById(R.id.subject_name_text)
        val percentageText: TextView = view.findViewById(R.id.percentage_text)
        val cardView: CardView = view as CardView // We get the root CardView to change its color
    }

    /**
     * Called when RecyclerView needs a new ViewHolder.
     * It inflates the item layout (item_subject.xml) and creates the ViewHolder.
     */
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        // We are reusing the item_subject.xml layout here for consistency
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_subject, parent, false)
        return ViewHolder(view)
    }

    /**
     * Called by RecyclerView to display the data at the specified position.
     * This method updates the contents of the ViewHolder to reflect the item at the given position.
     */
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = itemList[position]

        // Set the subject name and percentage from the data item
        holder.subjectName.text = item.name
        holder.percentageText.text = "${item.percentage}%"

        // Change the background color of the entire card based on the attendance status
        val context = holder.itemView.context
        val backgroundColor = when (item.status.lowercase(java.util.Locale.ROOT)) {
            "present" -> ContextCompat.getColor(context, R.color.green_light)
            "absent" -> ContextCompat.getColor(context, R.color.red_light)
            "half-day" -> ContextCompat.getColor(context, R.color.orange_light)
            else -> Color.WHITE // Default color if status is unknown
        }
        holder.cardView.setCardBackgroundColor(backgroundColor)
    }

    /**
     * Returns the total number of items in the data set held by the adapter.
     */
    override fun getItemCount() = itemList.size

    /**
     * A helper function to update the data in the adapter and refresh the RecyclerView.
     */
    fun updateData(newItemList: List<SearchAttendanceItem>) {
        itemList = newItemList
        notifyDataSetChanged() // Refreshes the entire list
    }
}

