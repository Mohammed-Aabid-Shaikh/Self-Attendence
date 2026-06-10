package com.aabid.selfattendance

import android.app.DatePickerDialog
import android.app.Dialog
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class SearchAttendanceActivity : AppCompatActivity() {

    private lateinit var tvDateSelector: TextView
    private lateinit var btnMoreInfo: Button
    private lateinit var rvSearchAttendance: RecyclerView
    private lateinit var summaryCard: View
    private lateinit var searchAttendanceAdapter: SearchAttendanceAdapter

    private var isDateSelected = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_search_attendance)

        val toolbar: Toolbar = findViewById(R.id.toolbar_search_attendance)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        tvDateSelector = findViewById(R.id.tv_date_selector)
        btnMoreInfo = findViewById(R.id.btn_more_info)
        rvSearchAttendance = findViewById(R.id.rv_search_attendance_list)
        summaryCard = findViewById(R.id.summary_card)

        setupRecyclerView()
        updateMoreInfoButtonState()

        tvDateSelector.setOnClickListener {
            showDatePickerDialog()
        }

        btnMoreInfo.setOnClickListener {
            if (isDateSelected) {
                showMoreInfoDialog()
            }
        }
    }

    private fun setupRecyclerView() {
        searchAttendanceAdapter = SearchAttendanceAdapter(emptyList())
        rvSearchAttendance.layoutManager = LinearLayoutManager(this)
        rvSearchAttendance.adapter = searchAttendanceAdapter
    }

    private fun updateMoreInfoButtonState() {
        btnMoreInfo.isEnabled = isDateSelected
        if (isDateSelected) {
            btnMoreInfo.background = ContextCompat.getDrawable(this, R.drawable.more_info_button_background)
        } else {
            btnMoreInfo.background = ContextCompat.getDrawable(this, R.drawable.more_info_button_disabled_background)
        }
    }

    private fun showDatePickerDialog() {
        val calendar = Calendar.getInstance()
        val datePickerDialog = DatePickerDialog(this, { _, year, month, dayOfMonth ->
            val selectedDate = Calendar.getInstance()
            selectedDate.set(year, month, dayOfMonth)
            val dateFormat = SimpleDateFormat("d MMM yyyy", Locale.getDefault())
            val formattedDate = dateFormat.format(selectedDate.time)

            tvDateSelector.text = formattedDate
            tvDateSelector.setTextColor(ContextCompat.getColor(this, android.R.color.black))
            findViewById<TextView>(R.id.tv_summary_title).text = "Attendance for $formattedDate"
            isDateSelected = true
            updateMoreInfoButtonState()

            // ✅ Firebase se data load karo
            loadSubjectsFromFirebase()

        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH))

        datePickerDialog.show()
    }

    private fun loadSubjectsFromFirebase() {
        val user = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser ?: return
        val dbRef = com.google.firebase.database.FirebaseDatabase.getInstance()
            .reference.child("users").child(user.uid).child("subjects")

        dbRef.get().addOnSuccessListener { snapshot ->
            val subjectList = mutableListOf<SearchAttendanceItem>()
            var present = 0
            var absent = 0
            var halfDays = 0

            for (child in snapshot.children) {
                val name = child.child("subjectName").getValue(String::class.java) ?: ""
                val percentage = child.child("percentage").getValue(Int::class.java) ?: 0

                // status logic
                val status = when {
                    percentage == 100 -> "present"
                    percentage == 0 -> "absent"
                    else -> "half-day"
                }

                when (status) {
                    "present" -> present++
                    "absent" -> absent++
                    "half-day" -> halfDays++
                }

                subjectList.add(SearchAttendanceItem(name, percentage, status))
            }

            // ✅ RecyclerView update karo
            rvSearchAttendance.visibility = View.VISIBLE
            searchAttendanceAdapter.updateData(subjectList)

            // ✅ Summary Card update karo
            findViewById<TextView>(R.id.tv_present).text = "Present : $present"
            findViewById<TextView>(R.id.tv_absent).text = "Absent : $absent"
            findViewById<TextView>(R.id.tv_half_days).text = "Half Days : $halfDays"

            val total = subjectList.size
            val percentageSummary = if (total > 0) (present * 100 / total) else 0
            findViewById<TextView>(R.id.tv_percentage_summary).text = "Percentage : $percentageSummary%"
        }
    }

    private fun showMoreInfoDialog() {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_more_info)

        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.90).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        dialog.show()
    }
}

