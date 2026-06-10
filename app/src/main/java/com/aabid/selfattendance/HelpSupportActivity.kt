package com.aabid.selfattendance

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.cardview.widget.CardView

class HelpSupportActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_help_support)

        val toolbar: Toolbar = findViewById(R.id.toolbar_help)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        val cardFaq = findViewById<CardView>(R.id.card_faq)
        val cardContact = findViewById<CardView>(R.id.card_contact)
        val cardRateUs = findViewById<CardView>(R.id.card_rate_us)

        // FAQ card par click listener
        cardFaq.setOnClickListener {
            Toast.makeText(this, "FAQ Page Coming Soon!", Toast.LENGTH_SHORT).show()
        }

        // Contact Us card par click listener
        cardContact.setOnClickListener {
            sendEmail()
        }

        // Rate Us card par click listener
        cardRateUs.setOnClickListener {
            openPlayStore()
        }
    }

    private fun sendEmail() {
        val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:xyza9793@gmail.com")
            putExtra(Intent.EXTRA_SUBJECT, "Support Request for Self Attendance App")
            putExtra(Intent.EXTRA_TEXT, "Hello, I need help with...")
        }
        try {
            startActivity(Intent.createChooser(emailIntent, "Send email using..."))
        } catch (ex: ActivityNotFoundException) {
            Toast.makeText(this, "No email clients installed.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openPlayStore() {
        val appPackageName = "saurabhrao.selfattendance"
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$appPackageName")))
        } catch (ex: ActivityNotFoundException) {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$appPackageName")))
        }
    }
}
