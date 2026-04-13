package com.example.queueless

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*

class RegistrarPaymentFormActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth

    private lateinit var tvDate: TextView
    private lateinit var tvStudentName: TextView
    private lateinit var tvStudentId: TextView
    private lateinit var tvCourse: TextView

    private lateinit var etPurpose1: TextInputEditText
    private lateinit var etAmount1: TextInputEditText
    private lateinit var etPurpose2: TextInputEditText
    private lateinit var etAmount2: TextInputEditText
    private lateinit var etPurpose3: TextInputEditText
    private lateinit var etAmount3: TextInputEditText
    private lateinit var tvTotalAmount: TextView

    private lateinit var btnAddPurpose2: LinearLayout
    private lateinit var btnAddPurpose3: LinearLayout
    private lateinit var layoutPurpose2: LinearLayout
    private lateinit var layoutPurpose3: LinearLayout
    private lateinit var tvToggle2: TextView
    private lateinit var tvToggle3: TextView

    private lateinit var chkCash: CheckBox
    private lateinit var chkCard: CheckBox
    private lateinit var chkCheque: CheckBox
    private lateinit var chkGcash: CheckBox

    private lateinit var layoutCash: LinearLayout
    private lateinit var layoutCard: LinearLayout
    private lateinit var layoutCheque: LinearLayout
    private lateinit var layoutGcash: LinearLayout

    private lateinit var etCashAmount: TextInputEditText
    private lateinit var tvChange: TextView

    private lateinit var rbDebit: RadioButton
    private lateinit var rbCredit: RadioButton
    private lateinit var etCardHolder: TextInputEditText
    private lateinit var etBank: TextInputEditText
    private lateinit var etCardAmount: TextInputEditText

    private lateinit var etChequeNo: TextInputEditText
    private lateinit var etChequeBank: TextInputEditText
    private lateinit var etChequeAmount: TextInputEditText

    private lateinit var etGcashName: TextInputEditText
    private lateinit var etGcashAmount: TextInputEditText

    private lateinit var btnSubmit: MaterialButton

    private var studentName = ""
    private var studentId = ""
    private var course = ""
    private var totalAmount = 0.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_registrar_payment_form)

        db   = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        studentName = intent.getStringExtra("studentName") ?: ""
        studentId   = intent.getStringExtra("studentId")   ?: ""
        course      = intent.getStringExtra("course")      ?: ""

        initViews()
        setupStudentInfo()
        setupListeners()
    }

    private fun initViews() {
        tvDate        = findViewById(R.id.tvDate)
        tvStudentName = findViewById(R.id.tvStudentName)
        tvStudentId   = findViewById(R.id.tvStudentId)
        tvCourse      = findViewById(R.id.tvCourse)

        etPurpose1    = findViewById(R.id.etPurpose1)
        etAmount1     = findViewById(R.id.etAmount1)
        etPurpose2    = findViewById(R.id.etPurpose2)
        etAmount2     = findViewById(R.id.etAmount2)
        etPurpose3    = findViewById(R.id.etPurpose3)
        etAmount3     = findViewById(R.id.etAmount3)
        tvTotalAmount = findViewById(R.id.tvTotalAmount)

        btnAddPurpose2  = findViewById(R.id.btnAddPurpose2)
        btnAddPurpose3  = findViewById(R.id.btnAddPurpose3)
        layoutPurpose2  = findViewById(R.id.layoutPurpose2)
        layoutPurpose3  = findViewById(R.id.layoutPurpose3)
        tvToggle2       = findViewById(R.id.tvToggle2)
        tvToggle3       = findViewById(R.id.tvToggle3)

        chkCash   = findViewById(R.id.chkCash)
        chkCard   = findViewById(R.id.chkCard)
        chkCheque = findViewById(R.id.chkCheque)
        chkGcash  = findViewById(R.id.chkGcash)

        layoutCash   = findViewById(R.id.layoutCash)
        layoutCard   = findViewById(R.id.layoutCard)
        layoutCheque = findViewById(R.id.layoutCheque)
        layoutGcash  = findViewById(R.id.layoutGcash)

        etCashAmount = findViewById(R.id.etCashAmount)
        tvChange     = findViewById(R.id.tvChange)

        rbDebit      = findViewById(R.id.rbDebit)
        rbCredit     = findViewById(R.id.rbCredit)
        etCardHolder = findViewById(R.id.etCardHolder)
        etBank       = findViewById(R.id.etBank)
        etCardAmount = findViewById(R.id.etCardAmount)

        etChequeNo   = findViewById(R.id.etChequeNo)
        etChequeBank = findViewById(R.id.etChequeBank)
        etChequeAmount = findViewById(R.id.etChequeAmount)

        etGcashName   = findViewById(R.id.etGcashName)
        etGcashAmount = findViewById(R.id.etGcashAmount)

        btnSubmit = findViewById(R.id.btnSubmit)
    }

    private fun setupStudentInfo() {
        val date = SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault()).format(Date())
        tvDate.text        = date
        tvStudentName.text = studentName
        tvStudentId.text   = studentId
        tvCourse.text      = course
    }

    private fun setupListeners() {
        findViewById<TextView>(R.id.tvBack).setOnClickListener { finish() }

        // Purpose dropdowns
        btnAddPurpose2.setOnClickListener {
            val show = layoutPurpose2.visibility == View.GONE
            layoutPurpose2.visibility = if (show) View.VISIBLE else View.GONE
            tvToggle2.text = if (show) "▲" else "▼"
            if (show) btnAddPurpose3.visibility = View.VISIBLE
            else {
                btnAddPurpose3.visibility = View.GONE
                layoutPurpose3.visibility = View.GONE
                tvToggle3.text = "▼"
                etPurpose2.text?.clear(); etAmount2.text?.clear()
                etPurpose3.text?.clear(); etAmount3.text?.clear()
                calculateTotal()
            }
        }

        btnAddPurpose3.setOnClickListener {
            val show = layoutPurpose3.visibility == View.GONE
            layoutPurpose3.visibility = if (show) View.VISIBLE else View.GONE
            tvToggle3.text = if (show) "▲" else "▼"
            if (!show) { etPurpose3.text?.clear(); etAmount3.text?.clear(); calculateTotal() }
        }

        val amountWatcher = object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { calculateTotal() }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        }
        etAmount1.addTextChangedListener(amountWatcher)
        etAmount2.addTextChangedListener(amountWatcher)
        etAmount3.addTextChangedListener(amountWatcher)

        chkCash.setOnCheckedChangeListener   { _, c -> layoutCash.visibility   = if (c) View.VISIBLE else View.GONE }
        chkCard.setOnCheckedChangeListener   { _, c -> layoutCard.visibility   = if (c) View.VISIBLE else View.GONE }
        chkCheque.setOnCheckedChangeListener { _, c -> layoutCheque.visibility = if (c) View.VISIBLE else View.GONE }
        chkGcash.setOnCheckedChangeListener  { _, c -> layoutGcash.visibility  = if (c) View.VISIBLE else View.GONE }

        etCashAmount.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { calculateChange() }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        btnSubmit.setOnClickListener { submitPaymentForm() }
    }

    private fun calculateTotal() {
        val a1 = etAmount1.text.toString().toDoubleOrNull() ?: 0.0
        val a2 = etAmount2.text.toString().toDoubleOrNull() ?: 0.0
        val a3 = etAmount3.text.toString().toDoubleOrNull() ?: 0.0
        totalAmount = a1 + a2 + a3
        tvTotalAmount.text = "₱%.2f".format(totalAmount)
    }

    private fun calculateChange() {
        val cash = etCashAmount.text.toString().toDoubleOrNull() ?: 0.0
        val change = cash - totalAmount
        tvChange.text = if (change >= 0) "Change: ₱%.2f".format(change) else "⚠️ Insufficient"
        tvChange.setTextColor(if (change >= 0) 0xFF22AA66.toInt() else 0xFFE53935.toInt())
    }

    private fun submitPaymentForm() {
        if (etPurpose1.text.isNullOrBlank() || etAmount1.text.isNullOrBlank()) {
            Toast.makeText(this, "Please fill at least one purpose and amount", Toast.LENGTH_SHORT).show()
            return
        }
        if (totalAmount <= 0) {
            Toast.makeText(this, "Total amount must be greater than 0", Toast.LENGTH_SHORT).show()
            return
        }
        if (!chkCash.isChecked && !chkCard.isChecked && !chkCheque.isChecked && !chkGcash.isChecked) {
            Toast.makeText(this, "Please select at least one payment method", Toast.LENGTH_SHORT).show()
            return
        }

        val purposes = mutableListOf<PaymentPurpose>()
        if (!etPurpose1.text?.toString().isNullOrBlank() && !etAmount1.text?.toString().isNullOrBlank())
            purposes.add(PaymentPurpose(etPurpose1.text.toString(), etAmount1.text.toString().toDouble()))
        if (!etPurpose2.text?.toString().isNullOrBlank() && !etAmount2.text?.toString().isNullOrBlank())
            purposes.add(PaymentPurpose(etPurpose2.text.toString(), etAmount2.text.toString().toDouble()))
        if (!etPurpose3.text?.toString().isNullOrBlank() && !etAmount3.text?.toString().isNullOrBlank())
            purposes.add(PaymentPurpose(etPurpose3.text.toString(), etAmount3.text.toString().toDouble()))

        val paymentMethods = mutableListOf<PaymentMethod>()
        if (chkCash.isChecked) {
            val ca = etCashAmount.text.toString().toDoubleOrNull() ?: 0.0
            paymentMethods.add(PaymentMethod("cash", ca, mapOf("cashTendered" to ca.toString())))
        }
        if (chkCard.isChecked) {
            val cardType = if (rbDebit.isChecked) "debit" else "credit"
            val ca = etCardAmount.text.toString().toDoubleOrNull() ?: 0.0
            paymentMethods.add(PaymentMethod("card", ca, mapOf("cardType" to cardType, "cardHolder" to etCardHolder.text.toString(), "bank" to etBank.text.toString())))
        }
        if (chkCheque.isChecked) {
            val ca = etChequeAmount.text.toString().toDoubleOrNull() ?: 0.0
            paymentMethods.add(PaymentMethod("cheque", ca, mapOf("chequeNo" to etChequeNo.text.toString(), "bank" to etChequeBank.text.toString())))
        }
        if (chkGcash.isChecked) {
            val ca = etGcashAmount.text.toString().toDoubleOrNull() ?: 0.0
            paymentMethods.add(PaymentMethod("gcash", ca, mapOf("gcashName" to etGcashName.text.toString())))
        }

        btnSubmit.isEnabled = false
        btnSubmit.text = "Joining Queue..."

        getNextQueueNumber { queueNumber ->
            val queueId = UUID.randomUUID().toString()
            val entry = QueueEntry(
                queueId = queueId, queueNumber = queueNumber,
                office = "Registrar", studentId = studentId,
                studentName = studentName, course = course,
                timestamp = System.currentTimeMillis(), status = "waiting",
                purposes = purposes, totalAmount = totalAmount,
                paymentMethods = paymentMethods
            )
            db.collection("queues").document(queueId).set(entry)
                .addOnSuccessListener {
                    Toast.makeText(this, "Joined! Your number is R-%03d".format(queueNumber), Toast.LENGTH_LONG).show()
                    val intent = Intent(this, QueueStatusActivity::class.java)
                    intent.putExtra("queueId", queueId)
                    intent.putExtra("queueNumber", queueNumber)
                    intent.putExtra("office", "Registrar")
                    startActivity(intent)
                    finish()
                }
                .addOnFailureListener { e ->
                    btnSubmit.isEnabled = true
                    btnSubmit.text = "Submit & Join Queue"
                    Toast.makeText(this, "Failed: ${e.message}", Toast.LENGTH_LONG).show()
                }
        }
    }

    private fun getNextQueueNumber(callback: (Int) -> Unit) {
        db.collection("queues").whereEqualTo("office", "Registrar").get()
            .addOnSuccessListener { docs ->
                val max = docs.mapNotNull { it.getLong("queueNumber")?.toInt() }.maxOrNull() ?: 0
                callback(if (max >= 999) 1 else max + 1)
            }
            .addOnFailureListener { callback(1) }
    }
}