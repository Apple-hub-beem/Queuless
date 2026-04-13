package com.example.queueless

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
import com.google.android.material.button.MaterialButton
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AdminHistoryActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: HistoryAdapter
    private lateinit var btnFilterAll: MaterialButton
    private lateinit var btnFilterFinance: MaterialButton
    private lateinit var btnFilterRegistrar: MaterialButton
    private lateinit var tvEmpty: TextView
    private lateinit var tvHistoryCount: TextView
    private val historyList = mutableListOf<Map<String, Any>>()
    private var currentFilter = "All"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_history)

        db = FirebaseFirestore.getInstance()

        recyclerView = findViewById(R.id.recyclerHistory)
        tvEmpty = findViewById(R.id.tvEmpty)
        tvHistoryCount = findViewById(R.id.tvHistoryCount)
        btnFilterAll = findViewById(R.id.btnFilterAll)
        btnFilterFinance = findViewById(R.id.btnFilterFinance)
        btnFilterRegistrar = findViewById(R.id.btnFilterRegistrar)

        findViewById<TextView>(R.id.tvBack).setOnClickListener { finish() }

        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = HistoryAdapter(historyList)
        recyclerView.adapter = adapter

        // Start with office passed from AdminActivity
        val office = intent.getStringExtra("office") ?: "All"
        selectFilter(office)

        btnFilterAll.setOnClickListener { selectFilter("All") }
        btnFilterFinance.setOnClickListener { selectFilter("Finance") }
        btnFilterRegistrar.setOnClickListener { selectFilter("Registrar") }
    }

    private fun selectFilter(filter: String) {
        currentFilter = filter

        val maroon = android.graphics.Color.parseColor("#800000")
        val white = android.graphics.Color.WHITE
        val maroonList = android.content.res.ColorStateList.valueOf(maroon)
        val whiteList = android.content.res.ColorStateList.valueOf(white)

        btnFilterAll.backgroundTintList = if (filter == "All") maroonList else whiteList
        btnFilterAll.setTextColor(if (filter == "All") white else maroon)
        btnFilterFinance.backgroundTintList = if (filter == "Finance") maroonList else whiteList
        btnFilterFinance.setTextColor(if (filter == "Finance") white else maroon)
        btnFilterRegistrar.backgroundTintList = if (filter == "Registrar") maroonList else whiteList
        btnFilterRegistrar.setTextColor(if (filter == "Registrar") white else maroon)

        loadHistory()
    }

    private fun loadHistory() {
        var query = db.collection("queues")
            .orderBy("timestamp", Query.Direction.DESCENDING)

        if (currentFilter != "All") {
            query = db.collection("queues")
                .whereEqualTo("office", currentFilter)
                .orderBy("timestamp", Query.Direction.DESCENDING)
        }

        query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Toast.makeText(this, "Error loading history", Toast.LENGTH_SHORT).show()
                return@addSnapshotListener
            }

            historyList.clear()
            snapshot?.documents?.forEach { doc ->
                val data = doc.data?.toMutableMap() ?: mutableMapOf()
                data["queueId"] = doc.id
                historyList.add(data)
            }

            tvHistoryCount.text = "Total: ${historyList.size} records"

            if (historyList.isEmpty()) {
                tvEmpty.visibility = View.VISIBLE
                recyclerView.visibility = View.GONE
            } else {
                tvEmpty.visibility = View.GONE
                recyclerView.visibility = View.VISIBLE
            }

            adapter.notifyDataSetChanged()
        }
    }
}

class HistoryAdapter(
    private val list: MutableList<Map<String, Any>>
) : RecyclerView.Adapter<HistoryAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvQueueNumber: TextView = view.findViewById(R.id.tvQueueNumber)
        val tvStudentName: TextView = view.findViewById(R.id.tvStudentName)
        val tvStudentId: TextView = view.findViewById(R.id.tvStudentId)
        val tvOffice: TextView = view.findViewById(R.id.tvOffice)
        val tvStatus: TextView = view.findViewById(R.id.tvStatus)
        val tvTime: TextView = view.findViewById(R.id.tvTime)
        val tvPurposes: TextView = view.findViewById(R.id.tvPurposes)
        val tvAmount: TextView = view.findViewById(R.id.tvAmount)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_history, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = list[position]
        val num = (item["queueNumber"] as? Long)?.toInt() ?: 0
        val office = item["office"] as? String ?: ""
        val status = item["status"] as? String ?: ""
        val timestamp = (item["timestamp"] as? Long) ?: 0L
        val totalAmount = (item["totalAmount"] as? Double) ?: 0.0

        val prefix = if (office == "Registrar") "R" else "A"
        holder.tvQueueNumber.text = "$prefix-${"$num".padStart(3, '0')}"
        holder.tvStudentName.text = item["studentName"] as? String ?: "Unknown"
        holder.tvStudentId.text = "ID: ${item["studentId"] as? String ?: "-"}"
        holder.tvOffice.text = "$office Office"
        holder.tvStatus.text = status.replaceFirstChar { it.uppercase() }
        holder.tvAmount.text = "₱%.2f".format(totalAmount)

        holder.tvStatus.setTextColor(
            when (status) {
                "waiting" -> android.graphics.Color.parseColor("#FF9800")
                "called" -> android.graphics.Color.parseColor("#2196F3")
                "serving" -> android.graphics.Color.parseColor("#4CAF50")
                "completed" -> android.graphics.Color.parseColor("#4CAF50")
                "missed" -> android.graphics.Color.parseColor("#F44336")
                "cancelled" -> android.graphics.Color.parseColor("#757575")
                else -> android.graphics.Color.parseColor("#757575")
            }
        )

        if (timestamp > 0) {
            val sdf = SimpleDateFormat("MMM dd, yyyy hh:mm a", Locale.getDefault())
            holder.tvTime.text = sdf.format(Date(timestamp))
        }

        // Purposes
        @Suppress("UNCHECKED_CAST")
        val purposes = item["purposes"] as? List<Map<String, Any>> ?: emptyList()
        if (purposes.isNotEmpty()) {
            holder.tvPurposes.text = purposes.joinToString("\n") { p ->
                "• ${p["purpose"]} — ₱${"%.2f".format((p["amount"] as? Double) ?: 0.0)}"
            }
        } else {
            holder.tvPurposes.text = "No purposes listed"
        }
    }

    override fun getItemCount() = list.size
}