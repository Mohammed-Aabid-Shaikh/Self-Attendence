package com.aabid.selfattendance

import android.app.Dialog
import android.content.Intent
import android.os.Bundle
import android.os.Environment
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.Button
import android.widget.EditText
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.aabid.selfattendance.adapter.CalendarAdapter
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

// ------------------------------------------------------------
// Attendance ENUM
// ------------------------------------------------------------
enum class AttendanceStatus(val dbValue: String) {
    PRESENT("present"),
    ABSENT("absent"),
    HALF_DAY("half_day"),
    OT("ot");

    companion object {
        fun fromDb(value: String): AttendanceStatus? = when (value) {
            "present" -> PRESENT
            "absent" -> ABSENT
            "half_day" -> HALF_DAY
            "ot" -> OT
            else -> null
        }
    }
}

class SubjectDetailActivity : AppCompatActivity() {

    private lateinit var tvMonthYear: TextView
    private lateinit var btnPrevMonth: Button
    private lateinit var btnNextMonth: Button
    private lateinit var rvCalendar: RecyclerView

    private lateinit var subjectName: String
    private lateinit var subjectId: String
    private lateinit var dbRef: DatabaseReference

    private val userId: String by lazy {
        FirebaseAuth.getInstance().currentUser?.uid ?: "demoUser"
    }

    // day -> status
    private val attendanceMap = mutableMapOf<Int, AttendanceStatus>()
    // day -> OT hours
    private val otHoursMap = mutableMapOf<Int, Int>()

    private var selectedDay = -1
    private val calendar = Calendar.getInstance()

    private lateinit var tvPresent: TextView
    private lateinit var tvAbsent: TextView
    private lateinit var tvHalfDay: TextView
    private lateinit var tvOT: TextView
    private lateinit var tvPercentage: TextView

    // ------------------------------------------------------------
    // onCreate
    // ------------------------------------------------------------
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_subject_detail)

        // Summary card TextViews
        tvPresent = findViewById(R.id.tv_present_count)
        tvAbsent = findViewById(R.id.tv_absent_count)
        tvHalfDay = findViewById(R.id.tv_halfday_count)
        tvOT = findViewById(R.id.tv_ot_count)
        tvPercentage = findViewById(R.id.tv_percentage)

        // Receive subject details
        subjectName = intent.getStringExtra("SUBJECT_NAME") ?: "Subject"
        subjectId = intent.getStringExtra("SUBJECT_ID") ?: ""

        if (subjectId.isEmpty()) {
            Toast.makeText(this, "ERROR: Subject ID missing!", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        // Toolbar
        val toolbar: Toolbar = findViewById(R.id.toolbar_subject_detail)
        toolbar.title = subjectName
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        dbRef = FirebaseDatabase.getInstance().reference

        // Views
        tvMonthYear = findViewById(R.id.tv_month_year)
        btnPrevMonth = findViewById(R.id.btn_prev_month)
        btnNextMonth = findViewById(R.id.btn_next_month)
        rvCalendar = findViewById(R.id.rv_calendar)

        rvCalendar.layoutManager = GridLayoutManager(this, 7)
        rvCalendar.setHasFixedSize(false)

        updateMonthYearDisplay()
        loadCalendarDays()

        // Month navigation
        btnPrevMonth.setOnClickListener {
            calendar.add(Calendar.MONTH, -1)
            updateMonthYearDisplay()
            loadCalendarDays()
        }

        btnNextMonth.setOnClickListener {
            calendar.add(Calendar.MONTH, 1)
            updateMonthYearDisplay()
            loadCalendarDays()
        }

        findViewById<Button>(R.id.btn_more_info_subject).setOnClickListener {
            showMoreInfoDialog()
        }

    }

    private fun showMoreInfoDialog() {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_more_info)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        // 90% width
        val width = (resources.displayMetrics.widthPixels * 0.90).toInt()
        dialog.window?.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT)

//        val presentInfo = dialog.findViewById<TextView>(R.id.tv_present_info)
//        val absentInfo = dialog.findViewById<TextView>(R.id.tv_absent_info)
//        val halfdayInfo = dialog.findViewById<TextView>(R.id.tv_halfday_info)
//        val otInfo = dialog.findViewById<TextView>(R.id.tv_ot_info)

        val present = tvPresent.text.toString().replace("Present : ", "")
        val absent = tvAbsent.text.toString().replace("Absent : ", "")
        val halfday = tvHalfDay.text.toString().replace("Half Days : ", "")
        val ot = tvOT.text.toString().replace("OT : ", "")

//        presentInfo.text = "Present : $present"
//        absentInfo.text = "Absent : $absent"
//        halfdayInfo.text = "Half Day : $halfday"
//        otInfo.text = "OT : $ot"

//        dialog.findViewById<Button>(R.id.btn_close).setOnClickListener {
//            dialog.dismiss()
//        }

        dialog.show()
    }


    // ------------------------------------------------------------
    // Load calendar + Firebase Attendance
    // ------------------------------------------------------------
    private fun loadCalendarDays() {
        val daysList = ArrayList<Int>()

        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)

        val temp = Calendar.getInstance()
        temp.set(year, month, 1)

        val firstDayOfWeek = temp.get(Calendar.DAY_OF_WEEK) - 1
        val maxDays = temp.getActualMaximum(Calendar.DAY_OF_MONTH)

        for (i in 0 until firstDayOfWeek) daysList.add(0)
        for (i in 1..maxDays) daysList.add(i)

        val monthRef = dbRef.child("users")
            .child(userId)
            .child("subjects")
            .child(subjectId)
            .child("attendance")
            .child(year.toString())
            .child((month + 1).toString())

        monthRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {

                attendanceMap.clear()
                otHoursMap.clear()

                for (child in snapshot.children) {
                    val dayKey = child.key?.toIntOrNull() ?: continue
                    val value = child.value

                    when (value) {
                        is String -> {
                            val status = AttendanceStatus.fromDb(value) ?: continue
                            attendanceMap[dayKey] = status
                        }
                        is Map<*, *> -> {
                            val statusStr = value["status"]?.toString() ?: continue
                            val status = AttendanceStatus.fromDb(statusStr) ?: continue
                            attendanceMap[dayKey] = status

                            if (status == AttendanceStatus.OT) {
                                val hoursAny = value["otHours"]
                                val hours = when (hoursAny) {
                                    is Number -> hoursAny.toInt()
                                    is String -> hoursAny.toIntOrNull() ?: 0
                                    else -> 0
                                }
                                otHoursMap[dayKey] = hours
                            }
                        }
                        else -> {}
                    }
                }

                calculateSummary()
                setupCalendarAdapter(daysList, year, month)
            }

            override fun onCancelled(error: DatabaseError) {
                setupCalendarAdapter(daysList, year, month)
            }
        })
    }

    // ------------------------------------------------------------
    // Summary card calculation
    // ------------------------------------------------------------
    private fun calculateSummary() {
        var present = 0
        var absent = 0
        var halfday = 0
        var otDays = 0
        var otHours = 0

        attendanceMap.forEach { (day, status) ->
            when (status) {
                AttendanceStatus.PRESENT -> present++
                AttendanceStatus.ABSENT -> absent++
                AttendanceStatus.HALF_DAY -> halfday++
                AttendanceStatus.OT -> {
                    otDays++
                    otHours += otHoursMap[day] ?: 0
                }
            }
        }

        val total = present + absent + halfday + otDays
        val percent = if (total == 0) 0 else (present * 100 / total)

        tvPresent.text = "Present : $present"
        tvAbsent.text = "Absent : $absent"
        tvHalfDay.text = "Half Days : $halfday"
        tvOT.text = "OT : $otHours hrs - $otDays days"
        tvPercentage.text = "Percentage : $percent%"
    }

    // ------------------------------------------------------------
    // Setup calendar adapter
    // ------------------------------------------------------------
    private fun setupCalendarAdapter(daysList: List<Int>, year: Int, month: Int) {
        rvCalendar.adapter = CalendarAdapter(
            daysList,
            selectedDay,
            month,
            year,
            attendanceMap
        ) { day, clickedView ->
            selectedDay = day
            rvCalendar.adapter?.notifyDataSetChanged()
            openDayDropdown(day, clickedView)
        }
    }

    // ------------------------------------------------------------
    // Popup Menu for date
    // ------------------------------------------------------------
    private fun openDayDropdown(day: Int, anchor: View) {
        val popupMenu = PopupMenu(this, anchor)
        popupMenu.menuInflater.inflate(R.menu.date_select_item_menu, popupMenu.menu)

        // Force icons
        try {
            val fields = popupMenu.javaClass.declaredFields
            for (field in fields) {
                if (field.name == "mPopup") {
                    field.isAccessible = true
                    val menuPopupHelper = field.get(popupMenu)
                    val classPopupHelper = Class.forName(menuPopupHelper.javaClass.name)
                    val setForceIcons =
                        classPopupHelper.getMethod("setForceShowIcon", Boolean::class.java)
                    setForceIcons.invoke(menuPopupHelper, true)
                    break
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        popupMenu.setOnMenuItemClickListener { item ->
            when (item.itemId) {

                R.id.date_present -> {
                    saveAttendance(day, AttendanceStatus.PRESENT)
                    true
                }

                R.id.date_absent -> {
                    saveAttendance(day, AttendanceStatus.ABSENT)
                    true
                }

                R.id.date_half -> {
                    saveAttendance(day, AttendanceStatus.HALF_DAY)
                    true
                }

                R.id.date_ot -> {
                    openOTDialog(day)
                    true
                }

                R.id.date_clear -> {
                    saveAttendance(day, null)
                    true
                }

                else -> false
            }
        }

        popupMenu.show()
    }

    // ------------------------------------------------------------
    // Save attendance to Firebase (Present / Absent / Half Day)
    // ------------------------------------------------------------
    private fun saveAttendance(day: Int, status: AttendanceStatus?) {
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH) + 1

        val dayRef = dbRef.child("users")
            .child(userId)
            .child("subjects")
            .child(subjectId)
            .child("attendance")
            .child(year.toString())
            .child(month.toString())
            .child(day.toString())

        if (status == null) {
            dayRef.removeValue()
            attendanceMap.remove(day)
            otHoursMap.remove(day)
        } else if (status == AttendanceStatus.OT) {
            // OT is handled only via dialogs (openOTDialog)
            val hours = otHoursMap[day] ?: 0
            dayRef.child("status").setValue("ot")
            dayRef.child("otHours").setValue(hours)
            attendanceMap[day] = AttendanceStatus.OT
        } else {
            // Normal day (present / absent / half)
            dayRef.child("status").setValue(status.dbValue)
            dayRef.child("otHours").removeValue()
            attendanceMap[day] = status
            otHoursMap.remove(day)
        }

        rvCalendar.adapter?.notifyDataSetChanged()
        calculateSummary()
    }

    // ------------------------------------------------------------
    private fun updateMonthYearDisplay() {
        val sdf = SimpleDateFormat("MMM yyyy", Locale.getDefault())
        tvMonthYear.text = sdf.format(calendar.time).uppercase()
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.subject_detail_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {

            android.R.id.home -> {
                onBackPressedDispatcher.onBackPressed()
                true
            }

            R.id.action_search_attendance -> {
                exportAttendancePDF()
                true
            }

            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun exportAttendancePDF() {

        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH) + 1
        val monthName = SimpleDateFormat("MMMM", Locale.getDefault()).format(calendar.time)
        val fileName = "${subjectName}_Attendance_${monthName}_$year.pdf"

        val pdf = android.graphics.pdf.PdfDocument()

        // PAGE SIZE (A4)
        val pageWidth = 595
        val pageHeight = 842

        var pageNumber = 1

        var pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = pdf.startPage(pageInfo)
        var canvas = page.canvas

        val paint = android.graphics.Paint()
        val linePaint = android.graphics.Paint()

        // ---------------------------- SUMMARY COUNTS ----------------------------
        var present = 0
        var absent = 0
        var halfday = 0
        var otDays = 0
        var otHours = 0

        attendanceMap.forEach { (day, status) ->
            when (status) {
                AttendanceStatus.PRESENT -> present++
                AttendanceStatus.ABSENT -> absent++
                AttendanceStatus.HALF_DAY -> halfday++
                AttendanceStatus.OT -> {
                    otDays++
                    otHours += otHoursMap[day] ?: 0
                }
            }
        }

        val totalDays = present + absent + halfday + otDays
        val percent = if (totalDays == 0) 0 else (present * 100) / totalDays

        // ---------------------------- TITLE ----------------------------
        paint.textSize = 22f
        paint.isFakeBoldText = true
        canvas.drawText("Monthly Attendance Report", 150f, 50f, paint)

        paint.textSize = 16f
        canvas.drawText("Subject: $subjectName", 40f, 85f, paint)
        canvas.drawText("Month: $monthName $year", 40f, 110f, paint)

        // ---------------------------- PIE CHART ----------------------------
        val chartLeft = 350f
        val chartTop = 80f
        val chartSize = 170f
        val rect = android.graphics.RectF(chartLeft, chartTop, chartLeft + chartSize, chartTop + chartSize)

        val colors = listOf(
            android.graphics.Color.parseColor("#4CAF50"), // Present
            android.graphics.Color.parseColor("#F44336"), // Absent
            android.graphics.Color.parseColor("#FF9800"), // Half day
            android.graphics.Color.parseColor("#2196F3")  // OT
        )

        val values = listOf(present, absent, halfday, otDays)
        val total = values.sum().toFloat()
        var startAngle = -90f

        for (i in values.indices) {
            if (values[i] == 0) continue
            val sweep = (values[i] / total) * 360f
            paint.color = colors[i]
            canvas.drawArc(rect, startAngle, sweep, true, paint)
            startAngle += sweep
        }

        // ---------------------------- PIE LEGEND ----------------------------
        paint.textSize = 13f
        paint.isFakeBoldText = false

        var legendY = chartTop + chartSize + 30f
        fun drawLegend(label: String, color: Int) {
            paint.color = color
            canvas.drawRect(chartLeft, legendY - 10, chartLeft + 12, legendY + 2, paint)

            paint.color = android.graphics.Color.BLACK
            canvas.drawText(label, chartLeft + 18, legendY + 2, paint)

            legendY += 20f
        }

        drawLegend("Present ($present)", colors[0])
        drawLegend("Absent ($absent)", colors[1])
        drawLegend("Half Day ($halfday)", colors[2])
        drawLegend("OT Days ($otDays)", colors[3])

        // ---------------------------- SUMMARY BOX ----------------------------
        val boxLeft = 40f
        val boxTop = 130f
        val boxRight = 300f
        val boxBottom = 270f

        linePaint.style = android.graphics.Paint.Style.STROKE
        linePaint.strokeWidth = 2f
        canvas.drawRect(boxLeft, boxTop, boxRight, boxBottom, linePaint)

        paint.textSize = 14f
        var sy = boxTop + 25f
        fun summary(text: String) {
            canvas.drawText(text, boxLeft + 15, sy, paint)
            sy += 22f
        }

        summary("Total Days: $totalDays")
        summary("Present: $present")
        summary("Absent: $absent")
        summary("Half Days: $halfday")
        summary("OT Hours: $otHours")
        summary("Attendance %: $percent%")

        // ---------------------------- TABLE HEADER FUNCTION ----------------------------
        val startX = 40f
        val colDate = 60f
        val colDay = 80f
        val colStatus = 140f
        val colOT = 120f

        var y = legendY + 50f
        val rowHeight = 28f

        fun drawTableHeader() {
            paint.color = android.graphics.Color.rgb(33, 150, 243)
            canvas.drawRect(startX, y, startX + colDate + colDay + colStatus + colOT, y + 30f, paint)

            paint.color = android.graphics.Color.WHITE
            paint.textSize = 14f
            paint.isFakeBoldText = true
            canvas.drawText("DATE", startX + 10, y + 20, paint)
            canvas.drawText("DAY", startX + colDate + 10, y + 20, paint)
            canvas.drawText("STATUS", startX + colDate + colDay + 10, y + 20, paint)
            canvas.drawText("OT (HOURS)", startX + colDate + colDay + colStatus + 10, y + 20, paint)

            paint.color = android.graphics.Color.BLACK
            paint.isFakeBoldText = false
            y += 45f
        }

        drawTableHeader()

        // ---------------------------- MULTI-PAGE TABLE ----------------------------
        for (day in 1..31) {

            if (!attendanceMap.containsKey(day)) continue

            // If table reaches bottom → new page
            if (y + rowHeight > pageHeight - 40) {

                pdf.finishPage(page)
                pageNumber++

                pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                page = pdf.startPage(pageInfo)
                canvas = page.canvas

                y = 60f
                drawTableHeader()
            }

            if (day % 2 == 0) {
                paint.color = android.graphics.Color.rgb(245, 245, 245)
                canvas.drawRect(startX, y - 15, startX + colDate + colDay + colStatus + colOT, y + 10, paint)
            }

            paint.color = android.graphics.Color.BLACK
            canvas.drawText(day.toString(), startX + 10, y, paint)

            val cal = Calendar.getInstance()
            cal.set(year, month - 1, day)
            val dayName = SimpleDateFormat("EEE", Locale.getDefault()).format(cal.time)

            val status = attendanceMap[day]?.dbValue ?: "-"
            val ot = otHoursMap[day]?.toString() ?: "-"

            canvas.drawText(dayName, startX + colDate + 10, y, paint)
            canvas.drawText(status.uppercase(), startX + colDate + colDay + 10, y, paint)
            canvas.drawText(ot, startX + colDate + colDay + colStatus + 10, y, paint)

            y += rowHeight
        }

        pdf.finishPage(page)

        // ---------------------------- SAVE PDF ----------------------------
        val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val file = File(downloads, fileName)
        pdf.writeTo(FileOutputStream(file))
        pdf.close()

        Toast.makeText(this, "PDF Saved in Downloads: $fileName", Toast.LENGTH_LONG).show()

        // ---------------------------- AUTO OPEN PDF ----------------------------
        try {
            val uri = androidx.core.content.FileProvider.getUriForFile(
                this,
                "$packageName.provider",
                file
            )

            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW)
            intent.setDataAndType(uri, "application/pdf")
            intent.flags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
            startActivity(intent)

        } catch (e: Exception) {
            Toast.makeText(this, "PDF saved but cannot open automatically.", Toast.LENGTH_SHORT).show()
        }
    }






    // ------------------------------------------------------------
    // OT Dialog flow
    // ------------------------------------------------------------
    private fun openOTDialog(day: Int) {
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH) + 1

        val otRef = dbRef.child("users")
            .child(userId)
            .child("subjects")
            .child(subjectId)
            .child("attendance")
            .child(year.toString())
            .child(month.toString())
            .child(day.toString())

        otRef.child("otHours").get().addOnSuccessListener { snapshot ->
            if (!snapshot.exists()) {
                // No OT yet → Add OT
                showAddOTDialog(day, otRef)
            } else {
                val existingHours = snapshot.getValue(Int::class.java) ?: 0
                showEditOTDialog(day, existingHours, otRef)
            }
        }
    }

    private fun showAddOTDialog(day: Int, otRef: DatabaseReference) {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_add_ot)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val width = (resources.displayMetrics.widthPixels * 0.90).toInt()
        dialog.window?.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT)

        val etHours = dialog.findViewById<EditText>(R.id.edit_ot_hours)
        val btnAdd = dialog.findViewById<Button>(R.id.btn_add)
        val btnCancel = dialog.findViewById<Button>(R.id.btn_cancel)

        btnAdd.setOnClickListener {
            val hoursStr = etHours.text.toString().trim()
            if (hoursStr.isEmpty()) {
                Toast.makeText(this, "Enter hours", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val hours = hoursStr.toInt()

            // Save OT in Firebase (Option A)
            otRef.child("status").setValue("ot")
            otRef.child("otHours").setValue(hours)

            // Local maps update
            attendanceMap[day] = AttendanceStatus.OT
            otHoursMap[day] = hours

            rvCalendar.adapter?.notifyDataSetChanged()
            calculateSummary()

            Toast.makeText(this, "OT Added", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        btnCancel.setOnClickListener { dialog.dismiss() }

        dialog.show()
    }

    private fun showEditOTDialog(day: Int, hours: Int, otRef: DatabaseReference) {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_edit_ot)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val width = (resources.displayMetrics.widthPixels * 0.90).toInt()
        dialog.window?.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT)

        val tvHours = dialog.findViewById<TextView>(R.id.tv_ot_hours)
        val btnEdit = dialog.findViewById<Button>(R.id.btn_edit)
        val btnDelete = dialog.findViewById<Button>(R.id.btn_delete)
        val btnBack = dialog.findViewById<Button>(R.id.btn_back)

        tvHours.text = "$hours hrs"

        btnEdit.setOnClickListener {
            dialog.dismiss()
            showAddOTDialog(day, otRef)
        }

        btnDelete.setOnClickListener {
            // Remove OT from Firebase
            otRef.removeValue()

            // Local maps clear
            attendanceMap.remove(day)
            otHoursMap.remove(day)

            rvCalendar.adapter?.notifyDataSetChanged()
            calculateSummary()

            Toast.makeText(this, "OT Removed", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        btnBack.setOnClickListener { dialog.dismiss() }

        dialog.show()
    }
}
