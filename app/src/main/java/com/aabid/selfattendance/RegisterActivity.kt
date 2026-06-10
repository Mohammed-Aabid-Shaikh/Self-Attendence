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
import com.google.android.gms.tasks.Tasks
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.firestore.FirebaseFirestore

import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.firebase.auth.GoogleAuthProvider


class RegisterActivity : AppCompatActivity() {

    private lateinit var firebaseAuth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore // Firestore ka reference

    private lateinit var realtimeDatabase: DatabaseReference
    private var loadingDialog: Dialog? = null

    private lateinit var googleSignInClient: GoogleSignInClient
    private val GOOGLE_SIGN_IN_REQUEST = 1001


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        // Initialize Firebase Auth and Firestore
        firebaseAuth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
        realtimeDatabase = FirebaseDatabase.getInstance().reference

        val etFullName = findViewById<TextInputEditText>(R.id.et_full_name)
        val etEmail = findViewById<TextInputEditText>(R.id.et_email)
        val etPassword = findViewById<TextInputEditText>(R.id.et_password)
        val btnCreateAccount = findViewById<Button>(R.id.btn_create_account)
        val tvLogin = findViewById<TextView>(R.id.tv_login)

        tvLogin.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        btnCreateAccount.setOnClickListener {
            val fullName = etFullName.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (validateInput(fullName, email, password, etFullName, etEmail, etPassword)) {
                registerUser(fullName, email, password) // fullName ko bhi pass karein
            }
        }
        // GOOGLE AUTHANTICATION HAI
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()

        googleSignInClient = GoogleSignIn.getClient(this, gso)

        findViewById<Button>(R.id.btn_google).setOnClickListener {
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

    private fun saveSessionTimestamp() {
        val sharedPreferences = getSharedPreferences("AppSession", Context.MODE_PRIVATE)
        with(sharedPreferences.edit()) {
            putLong("lastLoginTimestamp", System.currentTimeMillis())
            apply()
        }
    }

    private fun validateInput(fullName: String, email: String, password: String, etFullName: TextView, etEmail: TextView, etPassword: TextView): Boolean {
        // ... (validation logic waisa hi rahega)
        if (fullName.isEmpty()) {
            etFullName.error = "Full Name is required"
            etFullName.requestFocus()
            return false
        }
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
        if (password.length < 6) {
            etPassword.error = "Password must be at least 6 characters long"
            etPassword.requestFocus()
            return false
        }
        return true
    }

    private fun registerUser(fullName: String, email: String, password: String) {
        showLoadingDialog()
        // Step A: Pehle user ko Authentication mein create karein
        firebaseAuth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    // Step B: Agar Authentication successful ho, to data ko Firestore mein save karein
                    saveUserDataToFirestore(fullName, email)
                } else {
                    hideLoadingDialog()
                    val message = if (task.exception is FirebaseAuthUserCollisionException) {
                        "An account already exists with this email address."
                    } else {
                        task.exception?.message ?: "Registration failed. Please try again."
                    }
                    showResultDialog("Error", message, R.raw.error, false)
                }
            }
    }

    private fun saveUserDataToFirestore(fullName: String, email: String) {
        val userId = firebaseAuth.currentUser?.uid
        if (userId == null) {
            hideLoadingDialog()
            showResultDialog("Error", "Could not get user ID. Please try again.", R.raw.error, false)
            return
        }

        //  User ka data (id bhi include karenge)
        val userData = hashMapOf(
            "id" to userId,
            "fullName" to fullName,
            "email" to email
        )

        // Task 1: Firestore mein data save karein
        val firestoreTask = firestore.collection("users").document(userId).set(userData)

        // Task 2: Realtime Database mein data save karein
        val realtimeDbTask = realtimeDatabase.child("users").child(userId).setValue(userData)

        // Dono tasks ko combine karein aur result ka intezar karein
        Tasks.whenAllComplete(firestoreTask, realtimeDbTask)
            .addOnCompleteListener {
                hideLoadingDialog()
                val allSuccessful = it.result.all { task -> task.isSuccessful }

                if (allSuccessful) {
                    showResultDialog("Success", "Account created successfully!", R.raw.success, true)
                } else {
                    showResultDialog("Error", "Failed to save user data. Please try again.", R.raw.error, false)
                }
            }
    }


    // ... (showLoadingDialog, hideLoadingDialog, showResultDialog functions waisa hi rahega)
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
                val intent = Intent(this, LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            }
        }

        resultDialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        resultDialog.show()
    }
}

