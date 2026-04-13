package com.example.queueless

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ProfileActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        setupNav()
        setupMenuClicks()
        loadUserProfile()
    }

    // ─── Bottom Navigation ────────────────────────────────────────────────────

    private fun setupNav() {
        findViewById<LinearLayout>(R.id.llNavHome).setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java))
            overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right)
            finish()
        }

        findViewById<LinearLayout>(R.id.llNavMyQueue).setOnClickListener {
            val userId = auth.currentUser?.uid ?: return@setOnClickListener
            db.collection("users").document(userId).get()
                .addOnSuccessListener { userDoc ->
                    val studentId = userDoc.getString("studentId") ?: ""
                    db.collection("queues")
                        .whereEqualTo("studentId", studentId)
                        .whereIn("status", listOf("waiting", "called", "serving"))
                        .get()
                        .addOnSuccessListener { snapshot ->
                            val active = snapshot.documents.firstOrNull()
                            if (active != null) {
                                val intent = Intent(this, QueueStatusActivity::class.java)
                                intent.putExtra("queueId", active.id)
                                intent.putExtra("queueNumber", active.getLong("queueNumber")?.toInt() ?: 0)
                                intent.putExtra("office", active.getString("office") ?: "")
                                startActivity(intent)
                                overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right)
                            } else {
                                Toast.makeText(this, "You have no active queue", Toast.LENGTH_SHORT).show()
                            }
                        }
                }
        }

        findViewById<LinearLayout>(R.id.llNavAlerts).setOnClickListener {
            startActivity(Intent(this, AlertsActivity::class.java))
            overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right)
        }

        findViewById<LinearLayout>(R.id.llNavProfile).setOnClickListener {
            // Already here — do nothing
        }
    }

    // ─── Menu Item Clicks ─────────────────────────────────────────────────────

    private fun setupMenuClicks() {
        findViewById<LinearLayout>(R.id.llEditProfile).setOnClickListener {
            showEditProfileDialog()
        }

        findViewById<LinearLayout>(R.id.llSchoolInfo).setOnClickListener {
            showSchoolInfoDialog()
        }

        findViewById<LinearLayout>(R.id.llPushNotifications).setOnClickListener {
            showPushNotificationsDialog()
        }

        findViewById<LinearLayout>(R.id.llAppSettings).setOnClickListener {
            // Open Android's built-in App Settings page for this app
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = android.net.Uri.fromParts("package", packageName, null)
            }
            startActivity(intent)
        }

        findViewById<LinearLayout>(R.id.llHelpCenter).setOnClickListener {
            showHelpCenterDialog()
        }

        findViewById<LinearLayout>(R.id.llPrivacyPolicy).setOnClickListener {
            showPrivacyPolicyDialog()
        }

        findViewById<TextView>(R.id.tvLogout).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Log Out")
                .setMessage("Are you sure you want to log out?")
                .setPositiveButton("Log Out") { _, _ ->
                    auth.signOut()
                    val intent = Intent(this, MainActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right)
                    finish()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    // ─── Load Profile + Avatar Initials ──────────────────────────────────────

    private fun loadUserProfile() {
        val user = auth.currentUser ?: return
        val tvName     = findViewById<TextView>(R.id.tvName)
        val tvEmail    = findViewById<TextView>(R.id.tvEmail)
        val tvRole     = findViewById<TextView>(R.id.tvRole)
        val tvCourse   = findViewById<TextView>(R.id.tvCourse)
        val tvInitials = findViewById<TextView>(R.id.tvInitials)

        db.collection("users").document(user.uid).get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val firstName  = document.getString("firstName")  ?: ""
                    val middleName = document.getString("middleName") ?: ""
                    val lastName   = document.getString("lastName")   ?: ""

                    tvName.text   = "$firstName $middleName $lastName".trim()
                    tvEmail.text  = document.getString("email")     ?: ""
                    tvRole.text   = "ID: ${document.getString("studentId") ?: ""}"
                    tvCourse.text = document.getString("course")    ?: ""

                    // Avatar: first letter of firstName + first letter of lastName
                    val firstInitial = firstName.firstOrNull()?.uppercaseChar() ?: ""
                    val lastInitial  = lastName.firstOrNull()?.uppercaseChar()  ?: ""
                    tvInitials.text  = "$firstInitial$lastInitial"
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to load profile", Toast.LENGTH_SHORT).show()
            }
    }

    // ─── Edit Profile Dialog ──────────────────────────────────────────────────

    private fun showEditProfileDialog() {
        val user = auth.currentUser ?: return

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val p = (24 * resources.displayMetrics.density).toInt()
            setPadding(p, p, p, p)
        }

        fun makeInput(hint: String): TextInputEditText {
            val til = TextInputLayout(this).apply { this.hint = hint }
            val et  = TextInputEditText(this)
            til.addView(et)
            layout.addView(til)
            (til.layoutParams as LinearLayout.LayoutParams).bottomMargin =
                (12 * resources.displayMetrics.density).toInt()
            return et
        }

        val etFirst  = makeInput("First Name")
        val etMiddle = makeInput("Middle Name")
        val etLast   = makeInput("Last Name")
        val etPhone  = makeInput("Phone Number")
        val etCourse = makeInput("Course / Program")
        val etGrade  = makeInput("Grade / Year Level")

        db.collection("users").document(user.uid).get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    etFirst.setText(doc.getString("firstName")  ?: "")
                    etMiddle.setText(doc.getString("middleName") ?: "")
                    etLast.setText(doc.getString("lastName")   ?: "")
                    etPhone.setText(doc.getString("phone")     ?: "")
                    etCourse.setText(doc.getString("course")    ?: "")
                    etGrade.setText(doc.getString("gradeLevel") ?: "")
                }
            }

        AlertDialog.Builder(this)
            .setTitle("Edit Profile")
            .setView(layout)
            .setPositiveButton("Save") { _, _ ->
                val firstName = etFirst.text.toString().trim()
                val lastName  = etLast.text.toString().trim()
                if (firstName.isEmpty() || lastName.isEmpty()) {
                    Toast.makeText(this, "First and Last name are required", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                db.collection("users").document(user.uid).update(
                    hashMapOf<String, Any>(
                        "firstName"  to firstName,
                        "middleName" to etMiddle.text.toString().trim(),
                        "lastName"   to lastName,
                        "phone"      to etPhone.text.toString().trim(),
                        "course"     to etCourse.text.toString().trim(),
                        "gradeLevel" to etGrade.text.toString().trim()
                    )
                ).addOnSuccessListener {
                    Toast.makeText(this, "Profile updated!", Toast.LENGTH_SHORT).show()
                    loadUserProfile()
                }.addOnFailureListener {
                    Toast.makeText(this, "Update failed: ${it.message}", Toast.LENGTH_LONG).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // ─── School Information Dialog ────────────────────────────────────────────

    private fun showSchoolInfoDialog() {
        AlertDialog.Builder(this)
            .setTitle("🏫  School Information")
            .setMessage(
                "Southwestern University PHINMA\n" +
                        "(SWU PHINMA)\n\n" +
                        "SWU PHINMA is located in the heart of Cebu City, Philippines, " +
                        "specifically on Urgello Street, with an additional complex on Aznar Road.\n\n" +
                        "It is a premier institution committed to providing quality and accessible " +
                        "education, producing graduates who are competent, principled, and " +
                        "socially responsible."
            )
            .setPositiveButton("Close", null)
            .show()
    }

    // ─── Push Notifications Dialog (Toggle saved to Firestore) ────────────────

    private fun showPushNotificationsDialog() {
        val user = auth.currentUser ?: return

        // Build a layout with a Switch
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val p = (24 * resources.displayMetrics.density).toInt()
            setPadding(p, p, p, p)
        }

        val descText = TextView(this).apply {
            text = "Enable or disable push notifications for queue updates, alerts, and announcements."
            textSize = 14f
            setTextColor(0xFF555555.toInt())
        }
        layout.addView(descText)

        val switchLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            val topMargin = (20 * resources.displayMetrics.density).toInt()
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = topMargin
            layoutParams = lp
        }

        val switchLabel = TextView(this).apply {
            text = "Push Notifications"
            textSize = 15f
            setTextColor(0xFF030213.toInt())
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val toggle = Switch(this)

        switchLayout.addView(switchLabel)
        switchLayout.addView(toggle)
        layout.addView(switchLayout)

        // Load current preference from Firestore
        db.collection("users").document(user.uid).get()
            .addOnSuccessListener { doc ->
                toggle.isChecked = doc.getBoolean("pushNotificationsEnabled") ?: true
            }

        AlertDialog.Builder(this)
            .setTitle("🔔  Push Notifications")
            .setView(layout)
            .setPositiveButton("Save") { _, _ ->
                val enabled = toggle.isChecked
                db.collection("users").document(user.uid)
                    .update("pushNotificationsEnabled", enabled)
                    .addOnSuccessListener {
                        val msg = if (enabled) "Push notifications enabled" else "Push notifications disabled"
                        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "Failed to save preference", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // ─── Help Center Dialog ───────────────────────────────────────────────────

    private fun showHelpCenterDialog() {
        AlertDialog.Builder(this)
            .setTitle("❓  Help Center")
            .setMessage(
                "How to Use Queueless\n\n" +
                        "1. JOIN A QUEUE\n" +
                        "   Tap any office on the Home screen to get a queue number.\n\n" +
                        "2. TRACK YOUR QUEUE\n" +
                        "   Go to 'My Queue' in the bottom navigation to see your current position and status.\n\n" +
                        "3. ALERTS\n" +
                        "   You will receive a notification when your turn is approaching. Make sure push notifications are enabled.\n\n" +
                        "4. EDIT PROFILE\n" +
                        "   Go to Profile → Edit Profile to update your personal information.\n\n" +
                        "5. LOG OUT\n" +
                        "   Scroll down on the Profile page and tap 'Log Out'.\n\n" +
                        "For further assistance, please visit the Registrar's Office or contact your school administrator."
            )
            .setPositiveButton("Got it!", null)
            .show()
    }

    // ─── Privacy Policy Dialog ────────────────────────────────────────────────

    private fun showPrivacyPolicyDialog() {
        AlertDialog.Builder(this)
            .setTitle("🔒  Privacy Policy")
            .setMessage(
                "Privacy Policy — Queueless App\n" +
                        "Southwestern University PHINMA\n\n" +
                        "DATA WE COLLECT\n" +
                        "We collect your name, student ID, email address, course, year level, and phone number solely for the purpose of managing your queue sessions within the university.\n\n" +
                        "HOW WE USE YOUR DATA\n" +
                        "Your information is used to identify you in the queueing system, send queue status notifications, and display your profile within the app.\n\n" +
                        "DATA SHARING\n" +
                        "We do not sell or share your personal data with third parties. Your data is only accessible to authorized university personnel managing the queue system.\n\n" +
                        "DATA STORAGE\n" +
                        "Your data is securely stored using Google Firebase Firestore and is protected by industry-standard encryption.\n\n" +
                        "YOUR RIGHTS\n" +
                        "You may update or request deletion of your personal data by contacting the university's IT department.\n\n" +
                        "CONTACT\n" +
                        "For privacy concerns, please contact the SWU PHINMA IT Office at Urgello Street, Cebu City, Philippines."
            )
            .setPositiveButton("I Understand", null)
            .show()
    }
}