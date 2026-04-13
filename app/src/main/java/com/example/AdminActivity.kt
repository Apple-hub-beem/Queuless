package com.example.queueless

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class AdminActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: QueueAdminAdapter

    private lateinit var tvCurrentServing: TextView
    private lateinit var tvQueueCount: TextView
    private lateinit var btnCallNext: MaterialButton
    private lateinit var btnResetQueue: MaterialButton
    private lateinit var btnFinance: MaterialButton
    private lateinit var btnRegistrar: MaterialButton
    private lateinit var btnHistory: MaterialButton
    private lateinit var btnSettings: MaterialButton

    // ✅ Only tvAdminName remains — role and office removed
    private lateinit var tvAdminName: TextView
    private lateinit var btnLogout: MaterialButton

    private val queueList = mutableListOf<Map<String, Any>>()

    private var queueListener: ListenerRegistration? = null
    private var servingListener: ListenerRegistration? = null
    private var currentOffice = "Finance"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin)

        db   = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        tvCurrentServing = findViewById(R.id.tvCurrentServing)
        tvQueueCount     = findViewById(R.id.tvQueueCount)
        btnCallNext      = findViewById(R.id.btnCallNext)
        btnResetQueue    = findViewById(R.id.btnResetQueue)
        btnFinance       = findViewById(R.id.btnFinance)
        btnRegistrar     = findViewById(R.id.btnRegistrar)
        btnHistory       = findViewById(R.id.btnHistory)
        btnSettings      = findViewById(R.id.btnSettings)
        recyclerView     = findViewById(R.id.recyclerQueues)
        tvAdminName      = findViewById(R.id.tvAdminName)
        btnLogout        = findViewById(R.id.btnLogout)

        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = QueueAdminAdapter(queueList, currentOffice) { action, queueId ->
            handleAction(action, queueId)
        }
        recyclerView.adapter = adapter

        loadAdminProfile()
        selectOffice("Finance")

        btnFinance.setOnClickListener   { selectOffice("Finance") }
        btnRegistrar.setOnClickListener { selectOffice("Registrar") }

        btnCallNext.setOnClickListener   { callNextQueue() }
        btnResetQueue.setOnClickListener { resetQueue() }

        btnHistory.setOnClickListener {
            val intent = Intent(this, AdminHistoryActivity::class.java)
            intent.putExtra("office", currentOffice)
            startActivity(intent)
        }

        btnSettings.setOnClickListener {
            startActivity(Intent(this, AdminSettingsActivity::class.java))
        }

        btnLogout.setOnClickListener {
            showLogoutDialog()
        }
    }

    private fun loadAdminProfile() {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            Toast.makeText(this, "Please log in first", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        db.collection("admins")
            .document(currentUser.uid)
            .get()
            .addOnSuccessListener { document ->
                // ✅ Only setting name — role and office removed
                tvAdminName.text = if (document.exists())
                    document.getString("name") ?: "Admin User"
                else
                    "Admin"
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to load profile", Toast.LENGTH_SHORT).show()
            }
    }

    private fun showLogoutDialog() {
        AlertDialog.Builder(this)
            .setTitle("Logout")
            .setMessage("Are you sure you want to logout?")
            .setPositiveButton("Yes") { _, _ ->
                auth.signOut()
                Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show()
                val intent = Intent(this, MainActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            }
            .setNegativeButton("No") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    private fun selectOffice(office: String) {
        currentOffice = office
        adapter.updateOffice(office)

        val maroon = Color.parseColor("#800000")
        val white  = Color.WHITE

        if (office == "Finance") {
            btnFinance.backgroundTintList   = ColorStateList.valueOf(maroon)
            btnFinance.setTextColor(white)
            btnRegistrar.backgroundTintList = ColorStateList.valueOf(white)
            btnRegistrar.setTextColor(maroon)
        } else {
            btnRegistrar.backgroundTintList = ColorStateList.valueOf(maroon)
            btnRegistrar.setTextColor(white)
            btnFinance.backgroundTintList   = ColorStateList.valueOf(white)
            btnFinance.setTextColor(maroon)
        }

        queueListener?.remove()
        servingListener?.remove()
        queueList.clear()
        adapter.notifyDataSetChanged()

        listenToQueues()
        listenToCurrentServing()
    }

    private fun listenToQueues() {
        queueListener = db.collection("queues")
            .whereEqualTo("office", currentOffice)
            .whereIn("status", listOf("waiting", "called", "serving"))
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Toast.makeText(this, "Error: ${error.message}", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }
                queueList.clear()
                val sorted = snapshot?.documents
                    ?.filter { doc ->
                        val data = doc.data ?: return@filter false
                        data["office"] == currentOffice &&
                                data["status"] in listOf("waiting", "called", "serving")
                    }
                    ?.sortedBy { it.getLong("queueNumber") ?: 0L }
                    ?: emptyList()

                sorted.forEach { doc ->
                    val data = doc.data?.toMutableMap() ?: mutableMapOf()
                    data["queueId"] = doc.id
                    queueList.add(data)
                }

                tvQueueCount.text = "In Queue: ${queueList.size}"
                adapter.notifyDataSetChanged()
            }
    }

    private fun listenToCurrentServing() {
        servingListener = db.collection("queues")
            .whereEqualTo("office", currentOffice)
            .whereEqualTo("status", "serving")
            .addSnapshotListener { snapshot, _ ->
                if (snapshot?.isEmpty == true) {
                    db.collection("queues")
                        .whereEqualTo("office", currentOffice)
                        .whereEqualTo("status", "called")
                        .get()
                        .addOnSuccessListener { calledSnap ->
                            val called = calledSnap.documents.firstOrNull()?.getLong("queueNumber")?.toInt()
                            val prefix = if (currentOffice == "Registrar") "R" else "A"
                            tvCurrentServing.text = if (called != null)
                                "Now Calling: $prefix-%03d".format(called)
                            else
                                "Now Serving: None"
                        }
                } else {
                    val serving = snapshot?.documents?.firstOrNull()?.getLong("queueNumber")?.toInt()
                    val prefix  = if (currentOffice == "Registrar") "R" else "A"
                    tvCurrentServing.text = if (serving != null)
                        "Now Serving: $prefix-%03d".format(serving)
                    else
                        "Now Serving: None"
                }
            }
    }

    private fun callNextQueue() {
        db.collection("queues")
            .whereEqualTo("office", currentOffice)
            .whereIn("status", listOf("serving", "called"))
            .get()
            .addOnSuccessListener { current ->
                val batch = db.batch()
                current.documents.forEach { batch.update(it.reference, "status", "completed") }
                batch.commit().addOnSuccessListener {
                    db.collection("queues")
                        .whereEqualTo("office", currentOffice)
                        .whereEqualTo("status", "waiting")
                        .get()
                        .addOnSuccessListener { waiting ->
                            val next = waiting.documents
                                .sortedBy { it.getLong("queueNumber") ?: 0L }
                                .firstOrNull()

                            if (next != null) {
                                val num       = next.getLong("queueNumber")?.toInt() ?: 0
                                val studentId = next.getString("studentId") ?: ""
                                val prefix    = if (currentOffice == "Registrar") "R" else "A"

                                next.reference.update(
                                    mapOf(
                                        "status"   to "called",
                                        "calledAt" to System.currentTimeMillis()
                                    )
                                ).addOnSuccessListener {
                                    Toast.makeText(
                                        this,
                                        "Called $prefix-${"%03d".format(num)}",
                                        Toast.LENGTH_SHORT
                                    ).show()

                                    db.collection("users")
                                        .whereEqualTo("studentId", studentId)
                                        .get()
                                        .addOnSuccessListener { users ->
                                            val fcmToken = users.documents.firstOrNull()
                                                ?.getString("fcmToken") ?: ""
                                            if (fcmToken.isNotEmpty()) {
                                                sendNotificationToStudent(
                                                    fcmToken,
                                                    "It's your turn! 📢",
                                                    "Queue $prefix-${"%03d".format(num)} — Please proceed to $currentOffice Office now."
                                                )
                                            }
                                        }
                                }
                            } else {
                                Toast.makeText(this, "No more students waiting", Toast.LENGTH_SHORT).show()
                            }
                        }
                }
            }
    }

    private fun sendNotificationToStudent(token: String, title: String, body: String) {
        db.collection("notifications").add(
            mapOf(
                "token"  to token,
                "title"  to title,
                "body"   to body,
                "sentAt" to System.currentTimeMillis(),
                "sent"   to false
            )
        )
    }

    private fun handleAction(action: String, queueId: String) {
        val newStatus = when (action) {
            "serve"    -> "serving"
            "complete" -> "completed"
            "missed"   -> "missed"
            else       -> return
        }
        db.collection("queues").document(queueId)
            .update("status", newStatus)
            .addOnSuccessListener {
                Toast.makeText(this, "Updated to $newStatus", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to update", Toast.LENGTH_SHORT).show()
            }
    }

    private fun resetQueue() {
        db.collection("queues")
            .whereEqualTo("office", currentOffice)
            .whereIn("status", listOf("waiting", "called", "serving"))
            .get()
            .addOnSuccessListener { docs ->
                if (docs.isEmpty) {
                    Toast.makeText(this, "No active queues to reset", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }
                val batch = db.batch()
                docs.documents.forEach { batch.update(it.reference, "status", "cancelled") }
                batch.commit().addOnSuccessListener {
                    Toast.makeText(this, "$currentOffice queue reset!", Toast.LENGTH_SHORT).show()
                }
            }
    }

    override fun onDestroy() {
        super.onDestroy()
        queueListener?.remove()
        servingListener?.remove()
    }
}

class QueueAdminAdapter(
    private val list: MutableList<Map<String, Any>>,
    private var office: String,
    private val onAction: (String, String) -> Unit
) : RecyclerView.Adapter<QueueAdminAdapter.ViewHolder>() {

    fun updateOffice(newOffice: String) {
        office = newOffice
        notifyDataSetChanged()
    }

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvNumber: TextView          = view.findViewById(R.id.tvQueueNumber)
        val tvName: TextView            = view.findViewById(R.id.tvStudentName)
        val tvStatus: TextView          = view.findViewById(R.id.tvStatus)
        val btnServe: MaterialButton    = view.findViewById(R.id.btnServe)
        val btnComplete: MaterialButton = view.findViewById(R.id.btnComplete)
        val btnMissed: MaterialButton   = view.findViewById(R.id.btnMissed)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_queue_admin, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item       = list[position]
        val queueId    = item["queueId"] as? String ?: ""
        val num        = (item["queueNumber"] as? Long)?.toInt() ?: 0
        val status     = item["status"] as? String ?: ""
        val itemOffice = item["office"] as? String ?: office
        val prefix     = if (itemOffice == "Registrar") "R" else "A"

        holder.tvNumber.text = "$prefix-${"%03d".format(num)}"
        holder.tvName.text   = item["studentName"] as? String ?: "Unknown"
        holder.tvStatus.text = status.replaceFirstChar { it.uppercase() }

        holder.tvStatus.setTextColor(
            when (status) {
                "waiting" -> Color.parseColor("#FF9800")
                "called"  -> Color.parseColor("#2196F3")
                "serving" -> Color.parseColor("#4CAF50")
                else      -> Color.parseColor("#757575")
            }
        )

        holder.btnServe.setOnClickListener    { onAction("serve",    queueId) }
        holder.btnComplete.setOnClickListener { onAction("complete", queueId) }
        holder.btnMissed.setOnClickListener   { onAction("missed",   queueId) }
    }

    override fun getItemCount() = list.size
}