package com.example.queueless

import android.graphics.Color
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.view.View
import android.widget.CheckBox
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class RegisterActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var cbTerms: CheckBox

    // Holds the course selected from the bottom sheet
    private var selectedCourse: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val btnRegister: MaterialButton = findViewById(R.id.btnRegister)
        val tvLogin: TextView = findViewById(R.id.tvLogin)
        cbTerms = findViewById(R.id.cbTerms)

        // ── Course / Program bottom sheet picker ──────────────────────────────
        val etCourse = findViewById<TextInputEditText>(R.id.etCourse)

        etCourse.setOnClickListener {
            val sheet = CoursePickerBottomSheet(selectedCourse) { course ->
                selectedCourse = course
                etCourse.setText(course)
            }
            sheet.show(supportFragmentManager, "CoursePicker")
        }
        // ─────────────────────────────────────────────────────────────────────

        setupClickableTerms()

        btnRegister.setOnClickListener {
            val firstName  = findViewById<TextInputEditText>(R.id.etFirstName).text.toString().trim()
            val lastName   = findViewById<TextInputEditText>(R.id.etLastName).text.toString().trim()
            val middleName = findViewById<TextInputEditText>(R.id.etMiddleName).text.toString().trim()
            val schoolEmail= findViewById<TextInputEditText>(R.id.etSchoolEmail).text.toString().trim()
            val phone      = findViewById<TextInputEditText>(R.id.etPhone).text.toString().trim()
            val studentId  = findViewById<TextInputEditText>(R.id.etStudentId).text.toString().trim()
            val password   = findViewById<TextInputEditText>(R.id.etPassword).text.toString().trim()
            val gradeLevel = findViewById<TextInputEditText>(R.id.etGradeLevel).text.toString().trim()

            // 1. Validations (unchanged — just uses selectedCourse now)
            if (firstName.isEmpty() || lastName.isEmpty() || schoolEmail.isEmpty() ||
                password.isEmpty() || studentId.isEmpty() || selectedCourse.isEmpty() || gradeLevel.isEmpty()) {
                Toast.makeText(this, "Please fill all required fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (!cbTerms.isChecked) {
                Toast.makeText(this, "You must agree to the Terms and Conditions", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (!schoolEmail.lowercase().endsWith("@phinmaed.com")) {
                Toast.makeText(this, "Only @phinmaed.com emails allowed", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            if (password.length < 6) {
                Toast.makeText(this, "Password too short", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            Toast.makeText(this, "Registering...", Toast.LENGTH_SHORT).show()

            // 2. Firebase logic (unchanged)
            auth.createUserWithEmailAndPassword(schoolEmail, password)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        val userId = auth.currentUser?.uid ?: return@addOnCompleteListener
                        val user = hashMapOf(
                            "firstName"  to firstName,
                            "lastName"   to lastName,
                            "middleName" to middleName,
                            "email"      to schoolEmail,
                            "phone"      to phone,
                            "studentId"  to studentId,
                            "course"     to selectedCourse,
                            "gradeLevel" to gradeLevel,
                            "userId"     to userId
                        )

                        db.collection("users").document(userId).set(user)
                            .addOnSuccessListener {
                                Toast.makeText(this, "Success!", Toast.LENGTH_SHORT).show()
                                finish()
                            }
                    } else {
                        Toast.makeText(this, "Error: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                    }
                }
        }

        tvLogin.setOnClickListener { finish() }
    }

    private fun setupClickableTerms() {
        val fullText = "I agree to the Terms and Conditions"
        val spannableString = SpannableString(fullText)
        val clickableSpan = object : ClickableSpan() {
            override fun onClick(widget: View) {
                showTermsDialog()
            }
            override fun updateDrawState(ds: TextPaint) {
                super.updateDrawState(ds)
                ds.color = Color.parseColor("#800000")
                ds.isUnderlineText = true
            }
        }
        spannableString.setSpan(clickableSpan, 15, fullText.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        cbTerms.text = spannableString
        cbTerms.movementMethod = LinkMovementMethod.getInstance()
    }

    private fun showTermsDialog() {
        AlertDialog.Builder(this)
            .setTitle("Terms and Conditions")
            .setMessage("By using Queueless, you agree to: \n1. Provide accurate school info.\n2. Respect the queuing order.\n3. Use Phinma email only.")
            .setPositiveButton("Accept") { _, _ -> cbTerms.isChecked = true }
            .setNegativeButton("Decline", null)
            .show()
    }
}