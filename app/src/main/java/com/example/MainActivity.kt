package com.example.queueless

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.CheckBox
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging

class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private var isLoggingIn = false  // Anti-spam flag

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val etEmail    = findViewById<TextInputEditText>(R.id.etSchoolEmail)
        val etPassword = findViewById<TextInputEditText>(R.id.etPassword)
        val btnLogin   = findViewById<MaterialButton>(R.id.btnLogin)
        val tvSignUp   = findViewById<TextView>(R.id.tvSignUp)
        val cbRememberMe = findViewById<CheckBox>(R.id.cbRememberMe)

        // Load saved credentials if Remember Me was checked
        val prefs = getSharedPreferences("queueless_prefs", Context.MODE_PRIVATE)
        val savedEmail    = prefs.getString("saved_email", "")
        val savedPassword = prefs.getString("saved_password", "")
        val rememberMe    = prefs.getBoolean("remember_me", false)

        if (rememberMe && !savedEmail.isNullOrEmpty()) {
            etEmail.setText(savedEmail)
            etPassword.setText(savedPassword)
            cbRememberMe.isChecked = true
        }

        btnLogin.setOnClickListener {
            // Anti-spam: ignore if already logging in
            if (isLoggingIn) return@setOnClickListener

            val email    = etEmail.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Lock the button and show loading state
            isLoggingIn = true
            btnLogin.text = "Logging in..."
            btnLogin.isEnabled = false

            // Save or clear credentials based on Remember Me
            val editor = prefs.edit()
            if (cbRememberMe.isChecked) {
                editor.putString("saved_email", email)
                editor.putString("saved_password", password)
                editor.putBoolean("remember_me", true)
            } else {
                editor.clear()
            }
            editor.apply()

            auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        val userId = auth.currentUser?.uid ?: return@addOnCompleteListener

                        // Save FCM token
                        FirebaseMessaging.getInstance().token
                            .addOnSuccessListener { token ->
                                db.collection("users").document(userId)
                                    .update("fcmToken", token)
                            }

                        // Check if admin
                        db.collection("users").document(userId).get()
                            .addOnSuccessListener { document ->
                                val isAdmin = document.getBoolean("isAdmin") ?: false
                                if (isAdmin) {
                                    Toast.makeText(this, "Welcome, Admin!", Toast.LENGTH_SHORT).show()
                                    startActivity(Intent(this, AdminActivity::class.java))
                                } else {
                                    Toast.makeText(this, "Welcome Back!", Toast.LENGTH_SHORT).show()
                                    startActivity(Intent(this, HomeActivity::class.java))
                                }
                                finish()
                            }
                            .addOnFailureListener {
                                resetLoginButton()
                                Toast.makeText(this, "Failed to load user data", Toast.LENGTH_SHORT).show()
                            }
                    } else {
                        resetLoginButton()
                        Toast.makeText(this, "Login Failed: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                    }
                }
        }

        tvSignUp.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun resetLoginButton() {
        isLoggingIn = false
        val btnLogin = findViewById<MaterialButton>(R.id.btnLogin)
        btnLogin.text = "Log In"
        btnLogin.isEnabled = true
    }
}