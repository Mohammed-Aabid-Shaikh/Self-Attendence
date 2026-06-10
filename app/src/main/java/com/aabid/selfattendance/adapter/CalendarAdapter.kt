package com.aabid.selfattendance.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.aabid.selfattendance.AttendanceStatus
import com.aabid.selfattendance.R
import java.util.Calendar

class CalendarAdapter(
    private val days: List<Int>,
    private var selectedDay: Int,
    private val currentMonth: Int,
    private val currentYear: Int,
    private val attendanceMap: Map<Int, AttendanceStatus>,
    private val onDayClick: (Int, View) -> Unit
) : RecyclerView.Adapter<CalendarAdapter.DayViewHolder>() {

    inner class DayViewHolder(val view: View) : RecyclerView.ViewHolder(view) {
        val tvDay: TextView = view.findViewById(R.id.tv_day)

        init {
            view.setOnClickListener {
                val day = days[adapterPosition]
                if (day != 0) {
                    selectedDay = day
                    notifyDataSetChanged()
                    onDayClick(day, view)
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DayViewHolder {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_calendar_day, parent, false)
        return DayViewHolder(v)
    }

    override fun onBindViewHolder(holder: DayViewHolder, position: Int) {
        val day = days[position]

        if (day == 0) {
            holder.tvDay.text = ""
            holder.view.setBackgroundResource(android.R.color.transparent)
            return
        }

        holder.tvDay.text = day.toString()

        val todayCal = Calendar.getInstance()
        val isToday = (
                day == todayCal.get(Calendar.DAY_OF_MONTH) &&
                        currentMonth == todayCal.get(Calendar.MONTH) &&
                        currentYear == todayCal.get(Calendar.YEAR)
                )

        val status = attendanceMap[day]

        // -------------------------------
        // Correct Color Priority
        // -------------------------------
        val backgroundRes = when {
            status == AttendanceStatus.PRESENT -> R.drawable.day_box_present
            status == AttendanceStatus.ABSENT -> R.drawable.day_box_absent
            status == AttendanceStatus.HALF_DAY -> R.drawable.day_box_halfday
            status == AttendanceStatus.OT -> R.drawable.day_box_ot
            day == selectedDay -> R.drawable.day_box_selected
            isToday -> R.drawable.day_box_today     // optional separate today style
            else -> R.drawable.day_box_default
        }

        holder.view.setBackgroundResource(backgroundRes)
    }

    override fun getItemCount(): Int = days.size
}





//package com.aabid.selfattendance.adapter
//
//import android.graphics.Color
//import android.view.LayoutInflater
//import android.view.View
//import android.view.ViewGroup
//import android.widget.TextView
//import androidx.recyclerview.widget.RecyclerView
//import com.aabid.selfattendance.AttendanceStatus
//import com.aabid.selfattendance.R
//import java.util.Calendar
//
//class CalendarAdapter(
//    private val days: List<Int>,          // 1,2,3.. or 0 for blank cells
//    private var selectedDay: Int,         // Selected date
//    private val currentMonth: Int,        // Month from Activity
//    private val currentYear: Int,         // Year from Activity
//    private val attendanceMap: Map<Int, AttendanceStatus>,
//    private val onDayClick: (Int, View) -> Unit // Callback
//) : RecyclerView.Adapter<CalendarAdapter.DayViewHolder>() {
//
//    inner class DayViewHolder(val view: View) : RecyclerView.ViewHolder(view) {
//        val tvDay: TextView = view.findViewById(R.id.tv_day)
//
//        init {
//            view.setOnClickListener {
//                val day = days[adapterPosition]
//                if (day != 0) {
//                    selectedDay = day
//                    notifyDataSetChanged()
//                    onDayClick(day, view)
//                }
//            }
//        }
//    }
//
//    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DayViewHolder {
//        val v = LayoutInflater.from(parent.context)
//            .inflate(R.layout.item_calendar_day, parent, false)
//        return DayViewHolder(v)
//    }
//
//    override fun onBindViewHolder(holder: DayViewHolder, position: Int) {
//        val day = days[position]
//
//        if (day == 0) {
//            holder.tvDay.text = ""
//            holder.view.setBackgroundColor(Color.TRANSPARENT)
//            return
//        }
//
//        holder.tvDay.text = day.toString()
//
//        // TODAY highlight
//        val today = Calendar.getInstance()
//        val todayDay = today.get(Calendar.DAY_OF_MONTH)
//        val todayMonth = today.get(Calendar.MONTH)
//        val todayYear = today.get(Calendar.YEAR)
//
//        if (day == todayDay &&
//            currentMonth == todayMonth &&
//            currentYear == todayYear) {
//
//            // Today = blue border
//            holder.view.setBackgroundResource(R.drawable.day_box_selected)
//
//        } else if (day == selectedDay) {
//
//            // Selected date = blue border
//            holder.view.setBackgroundResource(R.drawable.day_box_selected)
//
//        } else {
//
//            // Normal dates
//            holder.view.setBackgroundResource(R.drawable.day_box_default)
//        }
//    }
//
//    override fun getItemCount(): Int = days.size
//}
