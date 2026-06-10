package com.aabid.selfattendance

import android.app.Dialog
import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.ViewGroup
import android.view.Window
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.navigation.findNavController
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.NavigationUI
import androidx.navigation.ui.navigateUp
import androidx.navigation.ui.setupActionBarWithNavController
import com.aabid.selfattendance.databinding.ActivityMainBinding
import com.airbnb.lottie.LottieAnimationView
import com.google.android.material.navigation.NavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions

class MainActivity : AppCompatActivity() {

    private lateinit var appBarConfiguration: AppBarConfiguration
    private lateinit var binding: ActivityMainBinding

    private lateinit var firebaseAuth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var databse: FirebaseDatabase
    private lateinit var functions: FirebaseFunctions



    private var loadingDialog: Dialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.appBarMain.toolbar)

        firebaseAuth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
        functions = FirebaseFunctions.getInstance()
        databse = FirebaseDatabase.getInstance()

        // *** YAHAN SE CODE UPDATE/ADD KAREIN ***
        // FAB par click listener add karein
        binding.appBarMain.fab.setOnClickListener {
            val intent = Intent(this, ProfileActivity::class.java)
            startActivity(intent)
        }

        val drawerLayout: DrawerLayout = binding.drawerLayout
        val navView: NavigationView = binding.navView
        val navController = findNavController(R.id.nav_host_fragment_content_main)

        appBarConfiguration = AppBarConfiguration(
            setOf(
                R.id.nav_home, R.id.nav_gallery, R.id.nav_slideshow,
                // Nav drawer ke sabhi top-level destinations yahan add karein
                R.id.nav_quick_attendance, R.id.nav_search_attendance, R.id.nav_backup_restore, R.id.nav_reports, R.id.nav_settings, R.id.nav_feedback
            ), drawerLayout
        )
        setupActionBarWithNavController(navController, appBarConfiguration)

        navView.setNavigationItemSelectedListener { menuItem ->
            drawerLayout.closeDrawer(GravityCompat.START)

            when (menuItem.itemId) {
                R.id.nav_settings -> {
                    startActivity(Intent(this, SettingActivity::class.java))
                    true
                }
                R.id.nav_backup_restore -> {
                    startActivity(Intent(this, BackupRestoreActivity::class.java))
                    true
                }
                R.id.nav_reports -> {
                    startActivity(Intent(this, ReportsActivity::class.java))
                    true
                }
                R.id.nav_quick_attendance -> {
                    startActivity(Intent(this, QuickAttendanceActivity::class.java))
                    true
                }
                R.id.nav_search_attendance -> {
                    startActivity(Intent(this, SearchAttendanceActivity::class.java))
                    true
                }
                R.id.nav_feedback -> {
                    showFeedbackDialog()
                    true
                }
                else -> {
                    NavigationUI.onNavDestinationSelected(menuItem, navController)
                }
            }
        }
    }

    private fun showFeedbackDialog() {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_send_feedback)

        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.90).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val etFeedback = dialog.findViewById<EditText>(R.id.et_feedback)
        val btnCancel = dialog.findViewById<Button>(R.id.btn_cancel_feedback)
        val btnSend = dialog.findViewById<Button>(R.id.btn_send_feedback)

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        btnSend.setOnClickListener {
            val feedbackText = etFeedback.text.toString().trim()
            if (feedbackText.isNotEmpty()) {
                sendFeedbackToRealtimeDB(feedbackText, dialog)  // ✅ Realtime DB me store karna
            } else {
                Toast.makeText(this, "Please enter your feedback", Toast.LENGTH_SHORT).show()
            }
        }


        dialog.show()
    }

    private fun sendFeedbackToRealtimeDB(feedbackText: String, dialog: Dialog) {
        val currentUser = firebaseAuth.currentUser
        if (currentUser == null) {
            Toast.makeText(this, "You must be logged in to send feedback", Toast.LENGTH_SHORT).show()
            return
        }

        showLoadingDialog()

        // Current Date-Time
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
        val createdAt = sdf.format(java.util.Date())

        val feedbackMap = hashMapOf(
            "userId" to currentUser.uid,
            "feedback" to feedbackText,
            "createdAt" to createdAt
        )

        val dbRef = databse.reference.child("users").child(currentUser.uid).child("feedback")   
        val feedbackId = dbRef.push().key

        if (feedbackId != null) {
            dbRef.child(feedbackId).setValue(feedbackMap)
                .addOnSuccessListener {
                    hideLoadingDialog()
                    dialog.dismiss()
                    showResultDialog("Success", "Thank you for your feedback!", R.raw.success, true)
                }
                .addOnFailureListener { e ->
                    hideLoadingDialog()
                    showResultDialog("Error", "Failed to send feedback: ${e.message}", R.raw.error, false)
                }
        }
    }



    // Loading aur Result dialogs ke liye functions


    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        // Toolbar ke menu items ke click ko handle karein
        return when (item.itemId) {
            R.id.action_add -> {
                showAddSubjectDialog()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun showAddSubjectDialog() {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_add_subject)

        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.90).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val etSubjectName = dialog.findViewById<EditText>(R.id.et_subject_name)
        val btnCancel = dialog.findViewById<Button>(R.id.btn_cancel_add)
        val btnAdd = dialog.findViewById<Button>(R.id.btn_add_subject)

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        btnAdd.setOnClickListener {
            val subjectName = etSubjectName.text.toString().trim()
            if (subjectName.isNotEmpty()) {
                addSubjectToRealtimeDB(subjectName, dialog)  // Realtime DB me store hoga
            } else {
                Toast.makeText(this, "Please enter a subject name", Toast.LENGTH_SHORT).show()
            }
        }


        dialog.show()
    }

    private fun addSubjectToRealtimeDB(subjectName: String, dialog: Dialog) {
        val currentUser = firebaseAuth.currentUser
        if (currentUser == null) {
            Toast.makeText(this, "You must be logged in to add a subject", Toast.LENGTH_SHORT).show()
            return
        }

        showLoadingDialog()

        // Current Date-Time
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
        val createdAt = sdf.format(java.util.Date())

        val dbRef = databse.reference.child("users").child(currentUser.uid).child("subjects")
        val subjectId = dbRef.push().key  // 🔹 auto ID generate

        if (subjectId != null) {
            val subjectMap = hashMapOf(
                "id" to subjectId,          //  ID bhi store karna hai
                "subjectName" to subjectName,
                "createdAt" to createdAt
            )

            dbRef.child(subjectId).setValue(subjectMap)
                .addOnSuccessListener {
                    hideLoadingDialog()
                    dialog.dismiss()
                    showResultDialog("Success", "'$subjectName' has been added.", R.raw.success, true)
                }
                .addOnFailureListener { e ->
                    hideLoadingDialog()
                    showResultDialog("Error", "Failed to add subject: ${e.message}", R.raw.error, false)
                }
        }
    }



    private fun showLoadingDialog() {
        loadingDialog = Dialog(this)
        loadingDialog?.requestWindowFeature(Window.FEATURE_NO_TITLE)
        loadingDialog?.setContentView(R.layout.dialog_loading)
        loadingDialog?.window?.setBackgroundDrawableResource(android.R.color.transparent)
        loadingDialog?.setCancelable(false)
        loadingDialog?.show()
    }

    private fun hideLoadingDialog() {
        loadingDialog?.dismiss()
    }

    private fun showResultDialog(title: String, message: String, animationRawResId: Int, isSuccess: Boolean) {
        val resultDialog = Dialog(this)
        resultDialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        resultDialog.setContentView(R.layout.dialog_result)

        val animationView = resultDialog.findViewById<LottieAnimationView>(R.id.lottie_result)
        val titleText = resultDialog.findViewById<TextView>(R.id.tv_result_title)
        val messageText = resultDialog.findViewById<TextView>(R.id.tv_result_message)
        val okButton = resultDialog.findViewById<Button>(R.id.btn_result_ok)

        animationView.setAnimation(animationRawResId)
        animationView.playAnimation()

        titleText.text = title
        messageText.text = message

        okButton.setOnClickListener {
            resultDialog.dismiss()
        }

        resultDialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        resultDialog.show()
    }

    override fun onSupportNavigateUp(): Boolean {
        val navController = findNavController(R.id.nav_host_fragment_content_main)
        return navController.navigateUp(appBarConfiguration) || super.onSupportNavigateUp()
    }
}

