package com.example.queueless

import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.firestore.FirebaseFirestore

class AdminSettingsActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore

    // Finance fields
    private lateinit var etFinanceLocation: TextInputEditText
    private lateinit var etFinanceHours: TextInputEditText

    // Registrar fields
    private lateinit var etRegistrarLocation: TextInputEditText
    private lateinit var etRegistrarHours: TextInputEditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_settings)

        db = FirebaseFirestore.getInstance()

        etFinanceLocation    = findViewById(R.id.etFinanceLocation)
        etFinanceHours       = findViewById(R.id.etFinanceHours)
        etRegistrarLocation  = findViewById(R.id.etRegistrarLocation)
        etRegistrarHours     = findViewById(R.id.etRegistrarHours)

        findViewById<TextView>(R.id.tvBack).setOnClickListener { finish() }

        loadSettings()

        findViewById<MaterialButton>(R.id.btnSaveSettings).setOnClickListener {
            saveSettings()
        }
    }

    // ─── Load current values from Firestore ───────────────────────────────────

    private fun loadSettings() {
        // Finance config
        db.collection("officeConfig").document("Finance").get()
            .addOnSuccessListener { doc ->
                etFinanceLocation.setText(doc.getString("location") ?: "Admin Building")
                etFinanceHours.setText(doc.getString("operatingHours") ?: "8:00 AM – 5:00 PM")
            }
            .addOnFailureListener {
                // Use defaults silently if doc doesn't exist yet
                etFinanceLocation.setText("Admin Building")
                etFinanceHours.setText("8:00 AM – 5:00 PM")
            }

        // Registrar config
        db.collection("officeConfig").document("Registrar").get()
            .addOnSuccessListener { doc ->
                etRegistrarLocation.setText(doc.getString("location") ?: "Admin Building")
                etRegistrarHours.setText(doc.getString("operatingHours") ?: "8:00 AM – 5:00 PM")
            }
            .addOnFailureListener {
                etRegistrarLocation.setText("Admin Building")
                etRegistrarHours.setText("8:00 AM – 5:00 PM")
            }
    }

    // ─── Save both offices in one go ──────────────────────────────────────────

    private fun saveSettings() {
        val financeLocation   = etFinanceLocation.text.toString().trim()
        val financeHours      = etFinanceHours.text.toString().trim()
        val registrarLocation = etRegistrarLocation.text.toString().trim()
        val registrarHours    = etRegistrarHours.text.toString().trim()

        if (financeLocation.isEmpty() || financeHours.isEmpty() ||
            registrarLocation.isEmpty() || registrarHours.isEmpty()) {
            Toast.makeText(this, "All fields are required", Toast.LENGTH_SHORT).show()
            return
        }

        val btn = findViewById<MaterialButton>(R.id.btnSaveSettings)
        btn.isEnabled = false
        btn.text = "Saving…"

        val financeData = mapOf(
            "location"       to financeLocation,
            "operatingHours" to financeHours
        )
        val registrarData = mapOf(
            "location"       to registrarLocation,
            "operatingHours" to registrarHours
        )

        // Use set() with merge so document is created if it doesn't exist yet
        db.collection("officeConfig").document("Finance")
            .set(financeData)
            .addOnSuccessListener {
                db.collection("officeConfig").document("Registrar")
                    .set(registrarData)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Settings saved!", Toast.LENGTH_SHORT).show()
                        btn.isEnabled = true
                        btn.text = "Save Changes"
                        finish()
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(this, "Failed to save Registrar: ${e.message}", Toast.LENGTH_LONG).show()
                        btn.isEnabled = true
                        btn.text = "Save Changes"
                    }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to save Finance: ${e.message}", Toast.LENGTH_LONG).show()
                btn.isEnabled = true
                btn.text = "Save Changes"
            }
    }
}