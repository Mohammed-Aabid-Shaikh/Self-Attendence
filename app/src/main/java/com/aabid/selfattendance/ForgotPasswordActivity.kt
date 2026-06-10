package com.aabid.selfattendance

import android.app.Dialog
import android.os.Bundle
import android.util.Patterns
import android.view.Window
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.airbnb.lottie.LottieAnimationView
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidUserException

class ForgotPasswordActivity : AppCompatActivity() {

    private lateinit var firebaseAuth: FirebaseAuth
    private var loadingDialog: Dialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_forgot_password)

        firebaseAuth = FirebaseAuth.getInstance()

        val etEmail = findViewById<TextInputEditText>(R.id.et_email_forgot)
        val btnSendResetLink = findViewById<Button>(R.id.btn_send_reset_link)
        val tvBackToLogin = findViewById<TextView>(R.id.tv_back_to_login)

        tvBackToLogin.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        btnSendResetLink.setOnClickListener {
            val email = etEmail.text.toString().trim()

            // Input validation
            if (email.isEmpty()) {
                etEmail.error = "Email is required"
                etEmail.requestFocus()
                return@setOnClickListener
            }

            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                etEmail.error = "Please enter a valid email"
                etEmail.requestFocus()
                return@setOnClickListener
            }

            sendPasswordResetEmail(email)
        }
    }

    private fun sendPasswordResetEmail(email: String) {
        showLoadingDialog()
        firebaseAuth.sendPasswordResetEmail(email)
            .addOnCompleteListener { task ->
                hideLoadingDialog()
                if (task.isSuccessful) {
                    showResultDialog("Success", "A password reset link has been sent to your email address.", R.raw.success, true)
                } else {
                    val message = if (task.exception is FirebaseAuthInvalidUserException) {
                        "No account found with this email address."
                    } else {
                        task.exception?.message ?: "Failed to send reset email. Please try again."
                    }
                    showResultDialog("Error", message, R.raw.error, false)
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
            if (isSuccess) {
                // Agar successful ho to user ko Login page par wapas bhejein
                finish()
            }
        }

        resultDialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        resultDialog.setCancelable(!isSuccess) // Success par dialog cancel nahi kar sakte
        resultDialog.show()
    }
}

