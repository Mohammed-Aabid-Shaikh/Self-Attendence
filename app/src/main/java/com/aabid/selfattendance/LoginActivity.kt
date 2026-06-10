package com.aabid.selfattendance

import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.Window
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.airbnb.lottie.LottieAnimationView
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LoginActivity : AppCompatActivity() {

    private lateinit var firebaseAuth: FirebaseAuth
    private val realtimeDatabase: DatabaseReference by lazy { FirebaseDatabase.getInstance().reference }
    private var loadingDialog: Dialog? = null

    private lateinit var googleSignInClient: GoogleSignInClient
    private val GOOGLE_SIGN_IN_REQUEST = 1001


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        firebaseAuth = FirebaseAuth.getInstance()

        //  Already Logged In Check
        if (firebaseAuth.currentUser != null) {
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }


        val etEmail = findViewById<TextInputEditText>(R.id.et_email_login)
        val etPassword = findViewById<TextInputEditText>(R.id.et_password_login)
        val btnLogin = findViewById<Button>(R.id.btn_login)
        val tvSignUp = findViewById<TextView>(R.id.tv_signup)
        val tvForgotPassword = findViewById<TextView>(R.id.tv_forgot_password)

        tvSignUp.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
            finish()
        }

        tvForgotPassword.setOnClickListener {
            startActivity(Intent(this, ForgotPasswordActivity::class.java))
        }

        btnLogin.setOnClickListener {
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (validateInput(email, password, etEmail, etPassword)) {
                loginUser(email, password)
            }
        }

        // GOOGLE AUTHANTICATION HAI
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()

        googleSignInClient = GoogleSignIn.getClient(this, gso)

        findViewById<Button>(R.id.btn_google_login).setOnClickListener {
            googleSignInClient.signOut().addOnCompleteListener {
                val intent = googleSignInClient.signInIntent
                startActivityForResult(intent, GOOGLE_SIGN_IN_REQUEST)
            }
        }

    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == GOOGLE_SIGN_IN_REQUEST) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(data)
            try {
                val account = task.getResult(Exception::class.java)
                val credential = GoogleAuthProvider.getCredential(account.idToken, null)

                showLoadingDialog()

                firebaseAuth.signInWithCredential(credential).addOnCompleteListener { authTask ->
                    hideLoadingDialog()
                    if (authTask.isSuccessful) {

                        val user = firebaseAuth.currentUser
                        val userData = mapOf(
                            "id" to user?.uid,
                            "fullName" to (user?.displayName ?: ""),
                            "email" to (user?.email ?: "")
                        )

                        realtimeDatabase.child("users").child(user?.uid!!).setValue(userData)

                        saveSessionTimestamp()

                        val intent = Intent(this, MainActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                        finish()

                    } else {
                        showResultDialog("Error", "Google Sign In Failed", R.raw.error, false)
                    }
                }
            } catch (e: Exception) {
                showResultDialog("Error", "${e.message}", R.raw.error, false)
            }
        }
    }



    private fun validateInput(email: String, password: String, etEmail: TextView, etPassword: TextView): Boolean {
        if (email.isEmpty()) {
            etEmail.error = "Email is required"
            etEmail.requestFocus()
            return false
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.error = "Please enter a valid email"
            etEmail.requestFocus()
            return false
        }
        if (password.isEmpty()) {
            etPassword.error = "Password is required"
            etPassword.requestFocus()
            return false
        }
        return true
    }

    private fun loginUser(email: String, password: String) {
        showLoadingDialog()
        firebaseAuth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                hideLoadingDialog()
                if (task.isSuccessful) {
                    // Login successful, last login time save karein
                    logUserEvent("login")
                    saveSessionTimestamp()
                    showResultDialog("Success", "Logged in successfully!", R.raw.success, true)
                } else {
                    val message = when (task.exception) {
                        is FirebaseAuthInvalidUserException -> "No account found with this email."
                        is FirebaseAuthInvalidCredentialsException -> "Incorrect password. Please try again."
                        else -> task.exception?.message ?: "Login failed. Please try again."
                    }
                    showResultDialog("Error", message, R.raw.error, false)
                }
            }
    }
    // YEH NAYA FUNCTION ADD KIYA HAI
    private fun logUserEvent(type: String) {
        val userId = firebaseAuth.currentUser?.uid ?: return
        val logId = realtimeDatabase.child("logs").child(userId).push().key ?: return
        val currentDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val currentTime = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
        val logData = hashMapOf(
            "uid" to userId,
            "type" to type,
            "date" to currentDate,
            "time" to currentTime
        )
        realtimeDatabase.child("logs").child(userId).child(logId).setValue(logData)
    }



    private fun saveSessionTimestamp() {
        val sharedPreferences = getSharedPreferences("AppSession", Context.MODE_PRIVATE)
        with(sharedPreferences.edit()) {
            putLong("lastLoginTimestamp", System.currentTimeMillis())
            apply()
        }
    }

    // ... (showLoadingDialog aur showResultDialog functions yahan paste karein, bilkul RegisterActivity jaise)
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
                val intent = Intent(this, MainActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            }
        }

        resultDialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        resultDialog.show()
    }
}

