package com.example.queueless

import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class QueueStatusActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private var queueListener: ListenerRegistration? = null

    private lateinit var tvQueueNumber:   TextView
    private lateinit var tvStatus:        TextView
    private lateinit var tvPeopleAhead:   TextView
    private lateinit var tvEstWaitTime:   TextView
    private lateinit var tvCurrentServing:TextView
    private lateinit var tvStudentName:   TextView
    private lateinit var tvStudentId:     TextView
    private lateinit var tvCourse:        TextView
    private lateinit var tvOffice:        TextView
    private lateinit var tvPurposes:      TextView
    private lateinit var tvTotalAmount:   TextView
    private lateinit var cardPaymentSummary: CardView
    private lateinit var btnCancelQueue:  MaterialButton

    private var queueId     = ""
    private var queueNumber = 0
    private var office      = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_queue_status)

        db   = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        queueId     = intent.getStringExtra("queueId")    ?: ""
        queueNumber = intent.getIntExtra("queueNumber", 0)
        office      = intent.getStringExtra("office")     ?: ""

        initViews()
        setupListeners()
        loadQueueData()
        startRealtimeUpdates()
    }

    private fun initViews() {
        tvQueueNumber    = findViewById(R.id.tvQueueNumber)
        tvStatus         = findViewById(R.id.tvStatus)
        tvPeopleAhead    = findViewById(R.id.tvPeopleAhead)
        tvEstWaitTime    = findViewById(R.id.tvEstWaitTime)
        tvCurrentServing = findViewById(R.id.tvCurrentServing)
        tvStudentName    = findViewById(R.id.tvStudentName)
        tvStudentId      = findViewById(R.id.tvStudentId)
        tvCourse         = findViewById(R.id.tvCourse)
        tvOffice         = findViewById(R.id.tvOffice)
        tvPurposes       = findViewById(R.id.tvPurposes)
        tvTotalAmount    = findViewById(R.id.tvTotalAmount)
        cardPaymentSummary = findViewById(R.id.cardPaymentSummary)
        btnCancelQueue   = findViewById(R.id.btnCancelQueue)

        val prefix = if (office == "Registrar") "R" else "A"
        tvQueueNumber.text = "$prefix-%03d".format(queueNumber)
    }

    private fun setupListeners() {
        findViewById<TextView>(R.id.tvBack).setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java))
            overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right)
            finish()
        }

        btnCancelQueue.setOnClickListener { showCancelDialog() }

        findViewById<LinearLayout>(R.id.llNavHome).setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java))
            overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right)
            finish()
        }
        findViewById<LinearLayout>(R.id.llNavMyQueue).setOnClickListener {
            // Already here
        }
        findViewById<LinearLayout>(R.id.llNavAlerts).setOnClickListener {
            startActivity(Intent(this, AlertsActivity::class.java))
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
        }
        findViewById<LinearLayout>(R.id.llNavProfile).setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
        }
    }

    private fun loadQueueData() {
        db.collection("queues").document(queueId).get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    if (office.isEmpty()) {
                        office = document.getString("office") ?: ""
                        val prefix = if (office == "Registrar") "R" else "A"
                        tvQueueNumber.text = "$prefix-%03d".format(queueNumber)
                    }
                    tvOffice.text      = "$office Office"
                    tvStudentName.text = "Name: ${document.getString("studentName") ?: ""}"
                    tvStudentId.text   = "ID: ${document.getString("studentId")    ?: ""}"
                    tvCourse.text      = "Course: ${document.getString("course")   ?: ""}"

                    val purposes    = document.get("purposes") as? List<HashMap<String, Any>>
                    val totalAmount = document.getDouble("totalAmount") ?: 0.0

                    if (!purposes.isNullOrEmpty()) {
                        val sb = StringBuilder("Purposes:\n")
                        purposes.forEach { p ->
                            sb.append("• ${p["description"]} - ₱%.2f\n".format(p["amount"] as? Double ?: 0.0))
                        }
                        tvPurposes.text    = sb.toString().trim()
                        tvTotalAmount.text = "Total Amount: ₱%.2f".format(totalAmount)
                        cardPaymentSummary.visibility = android.view.View.VISIBLE
                    } else {
                        cardPaymentSummary.visibility = android.view.View.GONE
                    }

                    updateStatus(document.getString("status") ?: "waiting")
                }
            }
    }

    private fun startRealtimeUpdates() {
        queueListener = db.collection("queues").document(queueId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                if (snapshot != null && snapshot.exists()) {
                    updateStatus(snapshot.getString("status") ?: "waiting")
                }
            }

        db.collection("queues")
            .whereEqualTo("office", office)
            .whereEqualTo("status", "waiting")
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val waiting = snapshot?.documents
                    ?.mapNotNull { it.getLong("queueNumber")?.toInt() }?.sorted() ?: emptyList()
                val ahead = maxOf(waiting.indexOf(queueNumber), 0)
                tvPeopleAhead.text = ahead.toString()
                tvEstWaitTime.text = "${ahead * 5} minutes"
            }

        db.collection("queues")
            .whereEqualTo("office", office)
            .whereEqualTo("status", "serving")
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val serving = snapshot?.documents?.firstOrNull()?.getLong("queueNumber")?.toInt()
                val prefix  = if (office == "Registrar") "R" else "A"
                tvCurrentServing.text = if (serving != null) "$prefix-%03d".format(serving) else "None"
            }
    }

    private fun updateStatus(status: String) {
        when (status) {
            "waiting"   -> { tvStatus.text = "⏳ Waiting";        tvStatus.setTextColor(ContextCompat.getColor(this, android.R.color.holo_orange_dark)) }
            "called"    -> { tvStatus.text = "📢 You're Called!"; tvStatus.setTextColor(ContextCompat.getColor(this, android.R.color.holo_blue_dark));   showNotification("It's your turn!", "Please proceed to $office Office now.") }
            "serving"   -> { tvStatus.text = "✅ Being Served";   tvStatus.setTextColor(ContextCompat.getColor(this, android.R.color.holo_green_dark)) }
            "completed" -> { tvStatus.text = "✔️ Completed";      tvStatus.setTextColor(ContextCompat.getColor(this, android.R.color.holo_green_dark));  btnCancelQueue.visibility = android.view.View.GONE }
            "missed"    -> { tvStatus.text = "❌ Missed";          tvStatus.setTextColor(ContextCompat.getColor(this, android.R.color.holo_red_dark));    btnCancelQueue.text = "Rejoin Queue" }
            "cancelled" -> { tvStatus.text = "🚫 Cancelled";      tvStatus.setTextColor(ContextCompat.getColor(this, android.R.color.holo_red_dark));    finish() }
        }
    }

    private fun showNotification(title: String, message: String) {
        AlertDialog.Builder(this)
            .setTitle(title).setMessage(message)
            .setPositiveButton("OK") { d, _ -> d.dismiss() }
            .setCancelable(false).show()
    }

    private fun showCancelDialog() {
        AlertDialog.Builder(this)
            .setTitle("Cancel Queue?")
            .setMessage("Are you sure you want to cancel? You'll lose your position.")
            .setPositiveButton("Yes, Cancel") { _, _ -> cancelQueue() }
            .setNegativeButton("No", null).show()
    }

    private fun cancelQueue() {
        db.collection("queues").document(queueId)
            .update("status", "cancelled")
            .addOnSuccessListener {
                Toast.makeText(this, "Queue cancelled", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, HomeActivity::class.java))
                overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right)
                finish()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to cancel", Toast.LENGTH_SHORT).show()
            }
    }

    override fun onDestroy() {
        super.onDestroy()
        queueListener?.remove()
    }
}