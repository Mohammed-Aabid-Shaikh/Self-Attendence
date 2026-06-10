package com.aabid.selfattendance

import android.app.Dialog
import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.appcompat.widget.Toolbar
import com.aabid.selfattendance.R
import android.view.Menu
import android.view.MenuItem
import android.view.Window
import android.widget.Button
import android.widget.Toast

class BackupRestoreActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_backup_restore)

        val toolbar: Toolbar = findViewById(R.id.toolbar_backup)

        setSupportActionBar(toolbar)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        //supportActionBar?.setDisplayShowHomeEnabled(true)

        toolbar.setNavigationOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        val btnBackup = findViewById<Button>(R.id.btn_backup)
        val btnRestore = findViewById<Button>(R.id.btn_restore)
        val btnTerms = findViewById<Button>(R.id.btn_terms_of_use)

        // Backup button par click listener
        btnBackup.setOnClickListener {
            // Yahan aap backup ka logic likhenge
            Toast.makeText(this, "Backup process started...", Toast.LENGTH_SHORT).show()
        }

        // Restore button par click listener
        btnRestore.setOnClickListener {
            // Yahan aap restore ka logic likhenge
            Toast.makeText(this, "Restore process started...", Toast.LENGTH_SHORT).show()
        }

        // Terms of Use button par click listener
        btnTerms.setOnClickListener {
            showTermsDialog()
        }
    }

    private fun showTermsDialog() {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_terms_of_use)

        // Dialog ki height aur width set karein taaki woh proper dikhe
        val window = dialog.window
        window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.90).toInt(),
            (resources.displayMetrics.heightPixels * 0.80).toInt()
        )
        window?.setBackgroundDrawableResource(android.R.color.transparent)

        val btnOk = dialog.findViewById<Button>(R.id.btn_ok)
        btnOk.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.backup_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_premium -> {
                // SubscriptionActivity ko start karne ke liye Intent
                val intent = Intent(this, SubscriptionActivity::class.java)
                startActivity(intent)
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}