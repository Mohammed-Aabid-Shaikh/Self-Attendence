package com.aabid.selfattendance

import android.os.Bundle
import android.webkit.WebView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar

class PrivacyPolicyActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_privacy_policy)

        val toolbar: Toolbar = findViewById(R.id.toolbar_privacy)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        val webView: WebView = findViewById(R.id.webview_privacy)
        loadPrivacyPolicyContent(webView)
    }

    private fun loadPrivacyPolicyContent(webView: WebView) {
        // Aap yahan apni actual privacy policy ka HTML content daal sakte hain.
        // Yeh ek sample content hai.
        val htmlContent = """
            <html>
            <head>
                <style>
                    body { font-family: sans-serif; line-height: 1.6; color: #333; }
                    h2 { color: #0056b3; }
                    ul { padding-left: 20px; }
                </style>
            </head>
            <body>
                <h2>Information We Collect</h2>
                <p>We may collect personal identification information from Users in a variety of ways, including, but not limited to, when Users visit our app, register on the app, and in connection with other activities, services, features or resources we make available on our App.</p>

                <h2>How We Use Collected Information</h2>
                <p>Self Attendance may collect and use Users personal information for the following purposes:</p>
                <ul>
                    <li>To improve customer service</li>
                    <li>To personalize user experience</li>
                    <li>To send periodic emails</li>
                </ul>

                <h2>Sharing Your Personal Information</h2>
                <p>We do not sell, trade, or rent Users personal identification information to others. We may share generic aggregated demographic information not linked to any personal identification information regarding visitors and users with our business partners, trusted affiliates and advertisers.</p>
                
                <h2>Contacting Us</h2>
                <p>If you have any questions about this Privacy Policy, the practices of this app, or your dealings with this app, please contact us at: support@selfattendance.com</p>
            </body>
            </html>
        """.trimIndent()

        // Load the HTML content into the WebView
        webView.loadDataWithBaseURL(null, htmlContent, "text/html", "UTF-8", null)
    }
}
