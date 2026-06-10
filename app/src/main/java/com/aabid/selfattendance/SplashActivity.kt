package com.aabid.selfattendance

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class SplashActivity : AppCompatActivity() {

    private lateinit var firebaseAuth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        firebaseAuth = FirebaseAuth.getInstance()

        // 2 second ka delay taaki splash screen dikhe
        Handler(Looper.getMainLooper()).postDelayed({
            checkUserSession()
        }, 2000)
    }

    private fun checkUserSession() {
        val currentUser = firebaseAuth.currentUser

        if (currentUser == null) {
            // User logged in nahi hai, LoginActivity par bhejein
            redirectToLogin()
            return
        }

        // SharedPreferences se last login time check karein
        val sharedPreferences = getSharedPreferences("AppSession", Context.MODE_PRIVATE)
        val lastLoginTime = sharedPreferences.getLong("lastLoginTimestamp", 0)
        val currentTime = System.currentTimeMillis()

        // 7 din in milliseconds (7 * 24 * 60 * 60 * 1000)
        val sevenDaysInMillis = 604800000L

        if (currentTime - lastLoginTime > sevenDaysInMillis) {
            // 7 din se zyada ho gaye, user ko logout karein
            firebaseAuth.signOut()
            redirectToLogin()
        } else {
            // User logged in hai aur session active hai, MainActivity par bhejein
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }
    }

    private fun redirectToLogin() {
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }
}
