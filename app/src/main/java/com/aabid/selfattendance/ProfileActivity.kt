package com.aabid.selfattendance

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ProfileActivity : AppCompatActivity() {

    private lateinit var firebaseAuth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var database: FirebaseDatabase
    private lateinit var ivProfilePicture: ImageView
    private val realtimeDatabase: DatabaseReference by lazy { FirebaseDatabase.getInstance().reference }

    // Activity Result Launcher, EditProfileActivity se result receive karne ke liye
    private val editProfileLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            loadUserData()
            setResult(RESULT_OK)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        val toolbar: Toolbar = findViewById(R.id.toolbar_profile)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        // Firebase instances
        firebaseAuth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance()

        ivProfilePicture = findViewById(R.id.iv_profile_picture)

        // Profile picture par click listener -> Avatar dialog direct open
        ivProfilePicture.setOnClickListener {
            showAvatarDialog()
        }

        setupProfileOptions()
        loadUserData()

        // Logout button logic
        findViewById<Button>(R.id.btn_logout).setOnClickListener {
            logUserEvent("logout")

            firebaseAuth.signOut()

            val sessionPrefs = getSharedPreferences("AppSession", Context.MODE_PRIVATE)
            sessionPrefs.edit().clear().apply()

            val profilePrefs = getSharedPreferences("ProfilePrefs", Context.MODE_PRIVATE)
            profilePrefs.edit().clear().apply()

            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }

    private fun loadUserData() {
        val tvUserName = findViewById<TextView>(R.id.tv_user_name)
        val tvUserEmail = findViewById<TextView>(R.id.tv_user_email)
        val currentUser = firebaseAuth.currentUser

        if (currentUser != null) {
            val profilePrefs = getSharedPreferences("ProfilePrefs", Context.MODE_PRIVATE)
            val savedAvatarResId = profilePrefs.getInt("avatar_res_id_${currentUser.uid}", 0)

            if (savedAvatarResId != 0) {
                try {
                    ivProfilePicture.setImageResource(savedAvatarResId)
                } catch (e: Resources.NotFoundException) {
                    ivProfilePicture.setImageResource(R.drawable.profile_pic)
                }
            } else {
                ivProfilePicture.setImageResource(R.drawable.profile_pic)
            }

            tvUserEmail.text = currentUser.email

            // Realtime DB se naam fetch
            val userRef = database.reference.child("users").child(currentUser.uid)
            userRef.child("fullName").get().addOnSuccessListener { snapshot ->
                val userName = snapshot.getValue(String::class.java)
                tvUserName.text = userName ?: "User Name"
            }.addOnFailureListener {
                tvUserName.text = "User Name"
            }
        }
    }

    private fun showAvatarDialog() {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_choose_avatar)

        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.90).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val avatarRecyclerView = dialog.findViewById<RecyclerView>(R.id.avatar_recycler_view)
        avatarRecyclerView.layoutManager = GridLayoutManager(this, 3) // 3 columns

        val avatars = listOf(
            R.drawable.profile_pic, R.drawable.avatar_2, R.drawable.avatar_3,
            R.drawable.avatar_4, R.drawable.avatar_5, R.drawable.avatar_6,
            R.drawable.avatar_7, R.drawable.avatar_8, R.drawable.avatar_9
        )

        val adapter = AvatarAdapter(avatars) { selectedAvatarResId ->
            ivProfilePicture.setImageResource(selectedAvatarResId)

            val currentUser = firebaseAuth.currentUser
            if (currentUser != null) {
                val profilePrefs = getSharedPreferences("ProfilePrefs", Context.MODE_PRIVATE)
                with(profilePrefs.edit()) {
                    putInt("avatar_res_id_${currentUser.uid}", selectedAvatarResId)
                    apply()
                }
            }
            dialog.dismiss()
        }

        avatarRecyclerView.adapter = adapter
        dialog.show()
    }

    private fun setupProfileOptions() {
        val optionEditProfile = findViewById<View>(R.id.option_edit_profile)
        setupOptionItem(optionEditProfile, R.drawable.ic_edit, "Edit Profile")
        optionEditProfile.setOnClickListener {
            val intent = Intent(this, EditProfileActivity::class.java)
            editProfileLauncher.launch(intent)
        }

        val optionChangePassword = findViewById<View>(R.id.option_change_password)
        setupOptionItem(optionChangePassword, R.drawable.ic_key, "Change Password")
        optionChangePassword.setOnClickListener {
            startActivity(Intent(this, ForgotPasswordActivity::class.java))
        }

        val optionAppSettings = findViewById<View>(R.id.option_app_settings)
        setupOptionItem(optionAppSettings, R.drawable.setting, "App Settings")
        optionAppSettings.setOnClickListener {
            startActivity(Intent(this, SettingActivity::class.java))
        }

        val optionHelp = findViewById<View>(R.id.option_help)
        setupOptionItem(optionHelp, R.drawable.ic_help_support, "Help & Support")
        optionHelp.setOnClickListener {
            startActivity(Intent(this, HelpSupportActivity::class.java))
        }

        val optionPrivacy = findViewById<View>(R.id.option_privacy)
        setupOptionItem(optionPrivacy, R.drawable.ic_privacy, "Privacy Policy")
        optionPrivacy.setOnClickListener {
            startActivity(Intent(this, PrivacyPolicyActivity::class.java))
        }
    }

    private fun setupOptionItem(view: View, iconResId: Int, title: String) {
        val icon = view.findViewById<ImageView>(R.id.option_icon)
        val titleView = view.findViewById<TextView>(R.id.option_title)
        icon.setImageResource(iconResId)
        titleView.text = title
    }

    private fun logUserEvent(type: String) {
        val userId = firebaseAuth.currentUser?.uid ?: return
        val logId = realtimeDatabase.child("logs").child(userId).push().key ?: return
        val currentDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val currentTime = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
        val logData = hashMapOf(
            "uid" to userId,   // ✅ yeh line add karo
            "type" to type,
            "date" to currentDate,
            "time" to currentTime
        )
        realtimeDatabase.child("logs").child(userId).child(logId).setValue(logData)
    }

}
