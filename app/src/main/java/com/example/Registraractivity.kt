package com.example.queueless

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class RegistrarActivity : AppCompatActivity() {

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth

    private lateinit var tvLocationStatus: TextView
    private lateinit var tvQueueCount: TextView
    private lateinit var tvEstWaitTime: TextView
    private lateinit var btnJoinQueue: MaterialButton

    // ── NEW: views that show admin-controlled text ────────────────────────────
    private lateinit var tvLocationValue: TextView
    private lateinit var tvHoursValue: TextView

    private var isWithinSchool = false
    private var currentUser: User? = null

    private val SCHOOL_LAT = 10.302124646192249
    private val SCHOOL_LNG = 123.89187083458
    private val ALLOWED_RADIUS_METERS = 1000.0
    private val LOCATION_PERMISSION_CODE = 100

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_registrar)

        db   = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        initViews()
        loadOfficeConfig()       // ← NEW: pull admin settings from Firestore
        checkLocationPermission()
        loadUserData()
        loadQueueStats()
        setupListeners()
    }

    private fun initViews() {
        tvLocationStatus = findViewById(R.id.tvLocationStatus)
        tvQueueCount     = findViewById(R.id.tvQueueCount)
        tvEstWaitTime    = findViewById(R.id.tvEstWaitTime)
        btnJoinQueue     = findViewById(R.id.btnJoinQueue)
        tvLocationValue  = findViewById(R.id.tvLocationValue)
        tvHoursValue     = findViewById(R.id.tvHoursValue)

        findViewById<TextView>(R.id.tvBack).setOnClickListener { finish() }
    }

    // ── Load admin-controlled office info from Firestore ──────────────────────
    private fun loadOfficeConfig() {
        db.collection("officeConfig").document("Registrar")
            .addSnapshotListener { doc, error ->
                if (error != null || doc == null) return@addSnapshotListener
                tvLocationValue.text = doc.getString("location")       ?: "Admin Building"
                tvHoursValue.text    = doc.getString("operatingHours") ?: "8:00 AM – 5:00 PM"
            }
    }

    private fun setupListeners() {
        btnJoinQueue.setOnClickListener {
            if (isWithinSchool && currentUser != null) {
                val intent = Intent(this, RegistrarPaymentFormActivity::class.java)
                intent.putExtra("studentName", currentUser?.getFullName())
                intent.putExtra("studentId",   currentUser?.studentId)
                intent.putExtra("course",      currentUser?.course)
                startActivity(intent)
            } else if (!isWithinSchool) {
                Toast.makeText(this, "You must be within school premises", Toast.LENGTH_LONG).show()
            }
        }

        findViewById<LinearLayout>(R.id.llNavHome).setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java))
            finish()
        }
        findViewById<LinearLayout>(R.id.llNavMyQueue).setOnClickListener {
            Toast.makeText(this, "My Queue clicked (TODO)", Toast.LENGTH_SHORT).show()
        }
        findViewById<LinearLayout>(R.id.llNavAlerts).setOnClickListener {
            startActivity(Intent(this, AlertsActivity::class.java))
        }
        findViewById<LinearLayout>(R.id.llNavProfile).setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }
    }

    private fun checkLocationPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                LOCATION_PERMISSION_CODE
            )
        } else {
            checkUserLocation()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == LOCATION_PERMISSION_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                checkUserLocation()
            } else {
                tvLocationStatus.text = "Permission denied — cannot verify location"
                tvLocationStatus.setTextColor(ContextCompat.getColor(this, android.R.color.holo_red_dark))
                setButtonLocked()
            }
        }
    }

    private fun checkUserLocation() {
        if (ActivityCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
            if (location != null) {
                val distance = calculateDistance(
                    location.latitude, location.longitude,
                    SCHOOL_LAT, SCHOOL_LNG
                )
                isWithinSchool = distance <= ALLOWED_RADIUS_METERS

                if (isWithinSchool) {
                    tvLocationStatus.text = "✓ Within school premises (${distance.toInt()}m away)"
                    tvLocationStatus.setTextColor(ContextCompat.getColor(this, android.R.color.holo_green_dark))
                    setButtonUnlocked()
                } else {
                    tvLocationStatus.text = "✗ Too far — you are ${distance.toInt()}m from the Registrar office"
                    tvLocationStatus.setTextColor(ContextCompat.getColor(this, android.R.color.holo_red_dark))
                    setButtonLocked()
                }
            } else {
                tvLocationStatus.text = "Unable to get location. Try again."
                tvLocationStatus.setTextColor(ContextCompat.getColor(this, android.R.color.holo_orange_dark))
                setButtonLocked()
            }
        }
    }

    private fun setButtonLocked() {
        btnJoinQueue.isEnabled = false
        btnJoinQueue.text = "🔒  You must be on-site to join the queue"
        btnJoinQueue.setTextColor(ContextCompat.getColor(this, android.R.color.darker_gray))
        btnJoinQueue.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.darker_gray)
    }

    private fun setButtonUnlocked() {
        btnJoinQueue.isEnabled = true
        btnJoinQueue.text = "Join Queue"
        btnJoinQueue.setTextColor(ContextCompat.getColor(this, android.R.color.white))
        btnJoinQueue.backgroundTintList = android.content.res.ColorStateList.valueOf(
            android.graphics.Color.parseColor("#6B0000")
        )
    }

    private fun calculateDistance(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Float {
        val results = FloatArray(1)
        Location.distanceBetween(lat1, lng1, lat2, lng2, results)
        return results[0]
    }

    private fun loadUserData() {
        val userId = auth.currentUser?.uid ?: return
        db.collection("users").document(userId).get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    currentUser = User(
                        firstName  = document.getString("firstName")  ?: "",
                        lastName   = document.getString("lastName")   ?: "",
                        middleName = document.getString("middleName") ?: "",
                        email      = document.getString("email")      ?: "",
                        phone      = document.getString("phone")      ?: "",
                        studentId  = document.getString("studentId")  ?: "",
                        course     = document.getString("course")     ?: "",
                        gradeLevel = document.getString("gradeLevel") ?: "",
                        userId     = document.getString("userId")     ?: ""
                    )
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to load user data", Toast.LENGTH_SHORT).show()
            }
    }

    private fun loadQueueStats() {
        db.collection("queues")
            .whereEqualTo("office", "Registrar")
            .whereEqualTo("status", "waiting")
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val count = snapshot?.size() ?: 0
                tvQueueCount.text  = count.toString()
                tvEstWaitTime.text = "${count * 5} min"
            }
    }
}