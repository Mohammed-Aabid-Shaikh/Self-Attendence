package com.aabid.selfattendance

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.app.DatePickerDialog
import android.view.View
import android.widget.TextView
import androidx.appcompat.widget.Toolbar
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class QuickAttendanceActivity : AppCompatActivity() {

    private lateinit var tvDateSelector: TextView
    private lateinit var rvAttendanceList: RecyclerView
    private lateinit var attendanceAdapter: AttendanceAdapter


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_quick_attendance)

        val toolbar: Toolbar = findViewById(R.id.toolbar_quick_attendance)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        tvDateSelector = findViewById(R.id.tv_date_selector)
        rvAttendanceList = findViewById(R.id.rv_attendance_list)

        setupRecyclerView()

        tvDateSelector.setOnClickListener {
            showDatePickerDialog()
        }
    }

    private fun setupRecyclerView() {
        attendanceAdapter = AttendanceAdapter(emptyList()) // Initially empty list
        rvAttendanceList.layoutManager = LinearLayoutManager(this)
        rvAttendanceList.adapter = attendanceAdapter
    }

    private fun showDatePickerDialog() {
        val calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        val datePickerDialog = DatePickerDialog(this, { _, selectedYear, selectedMonth, selectedDay ->
            val selectedDate = Calendar.getInstance()
            selectedDate.set(selectedYear, selectedMonth, selectedDay)

            val dateFormat = SimpleDateFormat("d MMM yyyy", Locale.getDefault())
            val formattedDate = dateFormat.format(selectedDate.time)

            tvDateSelector.text = formattedDate
            tvDateSelector.setTextColor(resources.getColor(android.R.color.black, theme))

            // ✅ Firebase se data load karo
            loadSubjectsFromFirebase()

        }, year, month, day)

        datePickerDialog.show()
    }

    private fun loadSubjectsFromFirebase() {
        val user = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser ?: return
        val dbRef = com.google.firebase.database.FirebaseDatabase.getInstance()
            .reference.child("users").child(user.uid).child("subjects")

        dbRef.get().addOnSuccessListener { snapshot ->
            val subjectList = mutableListOf<AttendanceItem>()
            for (child in snapshot.children) {
                val name = child.child("subjectName").getValue(String::class.java) ?: ""
                val percentage = child.child("percentage").getValue(Int::class.java) ?: 0
                subjectList.add(AttendanceItem(name, percentage))
            }

            rvAttendanceList.visibility = View.VISIBLE
            attendanceAdapter.updateData(subjectList)
        }
    }
}