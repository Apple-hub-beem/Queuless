package com.example.queueless

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class AlertsActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: AlertsAdapter
    private lateinit var tvEmpty: TextView
    private val alertsList = mutableListOf<Map<String, Any>>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_alerts)

        db   = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        recyclerView = findViewById(R.id.recyclerAlerts)
        tvEmpty      = findViewById(R.id.tvEmpty)

        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = AlertsAdapter(alertsList) { queueId, queueNumber, office ->
            val intent = Intent(this, QueueStatusActivity::class.java)
            intent.putExtra("queueId", queueId)
            intent.putExtra("queueNumber", queueNumber)
            intent.putExtra("office", office)
            startActivity(intent)
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
        }
        recyclerView.adapter = adapter

        loadAlerts()
        setupNav()
    }

    private fun loadAlerts() {
        val userId = auth.currentUser?.uid ?: return
        db.collection("users").document(userId).get()
            .addOnSuccessListener { userDoc ->
                val studentId = userDoc.getString("studentId") ?: ""
                db.collection("queues")
                    .whereEqualTo("studentId", studentId)
                    .orderBy("timestamp", Query.Direction.DESCENDING)
                    .addSnapshotListener { snapshot, error ->
                        if (error != null) return@addSnapshotListener
                        alertsList.clear()
                        snapshot?.documents?.forEach { doc ->
                            val data = doc.data?.toMutableMap() ?: mutableMapOf()
                            data["queueId"] = doc.id
                            alertsList.add(data)
                        }
                        tvEmpty.visibility      = if (alertsList.isEmpty()) View.VISIBLE else View.GONE
                        recyclerView.visibility = if (alertsList.isEmpty()) View.GONE    else View.VISIBLE
                        adapter.notifyDataSetChanged()
                    }
            }
    }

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
            // Already here
        }
        findViewById<LinearLayout>(R.id.llNavProfile).setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
        }
    }
}

class AlertsAdapter(
    private val list: MutableList<Map<String, Any>>,
    private val onClick: (String, Int, String) -> Unit
) : RecyclerView.Adapter<AlertsAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvQueueNumber: TextView = view.findViewById(R.id.tvQueueNumber)
        val tvOffice:      TextView = view.findViewById(R.id.tvOffice)
        val tvStatus:      TextView = view.findViewById(R.id.tvStatus)
        val tvTime:        TextView = view.findViewById(R.id.tvTime)
        val tvMessage:     TextView = view.findViewById(R.id.tvMessage)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_alert, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item      = list[position]
        val queueId   = item["queueId"]     as? String ?: ""
        val num       = (item["queueNumber"] as? Long)?.toInt() ?: 0
        val office    = item["office"]      as? String ?: ""
        val status    = item["status"]      as? String ?: ""
        val timestamp = (item["timestamp"]  as? Long)  ?: 0L

        val prefix = if (office == "Registrar") "R" else "A"
        holder.tvQueueNumber.text = "$prefix-%03d".format(num)
        holder.tvOffice.text      = "$office Office"

        when (status) {
            "waiting"   -> { holder.tvStatus.text = "⏳ Waiting";       holder.tvStatus.setTextColor(android.graphics.Color.parseColor("#FF9800")); holder.tvMessage.text = "You are in the queue" }
            "called"    -> { holder.tvStatus.text = "📢 Called";         holder.tvStatus.setTextColor(android.graphics.Color.parseColor("#2196F3")); holder.tvMessage.text = "It's your turn! Please proceed to $office Office" }
            "serving"   -> { holder.tvStatus.text = "✅ Being Served";   holder.tvStatus.setTextColor(android.graphics.Color.parseColor("#4CAF50")); holder.tvMessage.text = "You are currently being served" }
            "completed" -> { holder.tvStatus.text = "✔️ Completed";      holder.tvStatus.setTextColor(android.graphics.Color.parseColor("#4CAF50")); holder.tvMessage.text = "Your transaction is complete" }
            "missed"    -> { holder.tvStatus.text = "❌ Missed";          holder.tvStatus.setTextColor(android.graphics.Color.parseColor("#F44336")); holder.tvMessage.text = "You missed your turn" }
            "cancelled" -> { holder.tvStatus.text = "🚫 Cancelled";      holder.tvStatus.setTextColor(android.graphics.Color.parseColor("#757575")); holder.tvMessage.text = "Queue was cancelled" }
        }

        if (timestamp > 0) {
            val sdf = java.text.SimpleDateFormat("MMM dd, yyyy hh:mm a", java.util.Locale.getDefault())
            holder.tvTime.text = sdf.format(java.util.Date(timestamp))
        }

        if (status in listOf("waiting", "called", "serving")) {
            holder.itemView.setOnClickListener { onClick(queueId, num, office) }
            holder.itemView.alpha = 1.0f
        } else {
            holder.itemView.setOnClickListener(null)
            holder.itemView.alpha = 0.7f
        }
    }

    override fun getItemCount() = list.size
}