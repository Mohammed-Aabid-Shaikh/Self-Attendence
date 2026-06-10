package com.aabid.selfattendance

import android.app.Dialog
import android.content.Intent
import android.os.Bundle
import android.view.Window
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import com.airbnb.lottie.LottieAnimationView
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class EditProfileActivity : AppCompatActivity() {

    private lateinit var firebaseAuth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    private lateinit var etFullName: TextInputEditText
    private lateinit var etEmail: TextInputEditText

    private var loadingDialog: Dialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_profile)

        val toolbar: Toolbar = findViewById(R.id.toolbar_edit_profile)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        firebaseAuth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        etFullName = findViewById(R.id.et_full_name_edit)
        etEmail = findViewById(R.id.et_email_edit)

        findViewById<Button>(R.id.btn_save_changes).setOnClickListener {
            saveUserData()
        }

        loadUserData()
    }

    private fun loadUserData() {
        val currentUser = firebaseAuth.currentUser
        if (currentUser != null) {
            etEmail.setText(currentUser.email)
            firestore.collection("users").document(currentUser.uid).get()
                .addOnSuccessListener { document ->
                    if (document != null && document.exists()) {
                        etFullName.setText(document.getString("fullName"))
                    }
                }
        }
    }

    private fun saveUserData() {
        val newName = etFullName.text.toString().trim()
        if (newName.isEmpty()) {
            etFullName.error = "Full Name cannot be empty"
            etFullName.requestFocus()
            return
        }

        showLoadingDialog()
        updateFirestore(newName)
    }

    private fun updateFirestore(name: String) {
        val userId = firebaseAuth.currentUser?.uid ?: return
        val updates = mapOf("fullName" to name)

        firestore.collection("users").document(userId).update(updates)
            .addOnSuccessListener {

                // Also update Realtime Database here
                val realtimeDB = com.google.firebase.database.FirebaseDatabase.getInstance()
                    .getReference("users")
                    .child(userId)

                realtimeDB.child("fullName").setValue(name)

                hideLoadingDialog()
                setResult(RESULT_OK)
                showResultDialog("Success", "Profile updated successfully!", R.raw.success, true)
            }
            .addOnFailureListener { e ->
                hideLoadingDialog()
                showResultDialog("Error", "Failed to update profile: ${e.message}", R.raw.error, false)
            }
    }


    // Yahan par loading aur result dialogs ke functions daalein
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
            if (isSuccess) {
                // Agar successful ho to Profile page par wapas jayein
                finish()
            }
        }

        resultDialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        resultDialog.show()
    }
}

