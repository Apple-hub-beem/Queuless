package com.example.queueless

import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class HomeActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth

    private lateinit var tvServicesCount: TextView
    private lateinit var tvInQueueCount:  TextView
    private lateinit var tvYourQueue:     TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        db   = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        tvServicesCount = findViewById(R.id.tvServicesCount)
        tvInQueueCount  = findViewById(R.id.tvInQueueCount)
        tvYourQueue     = findViewById(R.id.tvYourQueueCount)

        loadStats()
        loadUserQueue()
        setupNav()

        // Service card clicks
        findViewById<CardView>(R.id.llRegistrar).setOnClickListener {
            startActivity(Intent(this, RegistrarActivity::class.java))
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
        }
        findViewById<CardView>(R.id.llFinance).setOnClickListener {
            startActivity(Intent(this, FinanceActivity::class.java))
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
        }
    }

    private fun setupNav() {
        findViewById<LinearLayout>(R.id.llNavHome).setOnClickListener {
            // Already here
        }
        findViewById<LinearLayout>(R.id.llNavMyQueue).setOnClickListener {
            navigateToMyQueue()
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

    private fun loadStats() {
        tvServicesCount.text = "2"

        db.collection("queues")
            .whereIn("status", listOf("waiting", "called", "serving"))
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                tvInQueueCount.text = (snapshot?.size() ?: 0).toString()
            }

        db.collection("queues")
            .whereEqualTo("office", "Finance")
            .whereEqualTo("status", "waiting")
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val count = snapshot?.size() ?: 0
                findViewById<TextView>(R.id.tvFinanceQueue).text  = "$count in queue"
                findViewById<TextView>(R.id.tvFinanceWait).text   = "${count * 5} min"
            }

        db.collection("queues")
            .whereEqualTo("office", "Registrar")
            .whereEqualTo("status", "waiting")
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val count = snapshot?.size() ?: 0
                findViewById<TextView>(R.id.tvRegistrarQueue).text = "$count in queue"
                findViewById<TextView>(R.id.tvRegistrarWait).text  = "${count * 5} min"
            }
    }

    private fun loadUserQueue() {
        val userId = auth.currentUser?.uid ?: return
        db.collection("users").document(userId).get()
            .addOnSuccessListener { userDoc ->
                val studentId = userDoc.getString("studentId") ?: ""
                db.collection("queues")
                    .whereEqualTo("studentId", studentId)
                    .whereIn("status", listOf("waiting", "called", "serving"))
                    .addSnapshotListener { snapshot, error ->
                        if (error != null) return@addSnapshotListener
                        val active = snapshot?.documents?.firstOrNull()
                        tvYourQueue.text = if (active != null)
                            "A-%03d".format(active.getLong("queueNumber")?.toInt() ?: 0)
                        else "None"
                    }
            }
    }

    private fun navigateToMyQueue() {
        val userId = auth.currentUser?.uid ?: run {
            Toast.makeText(this, "Please log in first", Toast.LENGTH_SHORT).show()
            return
        }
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
                            intent.putExtra("queueId",     active.id)
                            intent.putExtra("queueNumber", active.getLong("queueNumber")?.toInt() ?: 0)
                            intent.putExtra("office",      active.getString("office") ?: "")
                            startActivity(intent)
                            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
                        } else {
                            Toast.makeText(this, "You have no active queue", Toast.LENGTH_SHORT).show()
                        }
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "Failed to load queue", Toast.LENGTH_SHORT).show()
                    }
            }
    }
}