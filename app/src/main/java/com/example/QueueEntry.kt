package com.example.queueless

data class QueueEntry(
    val queueId: String = "",
    val queueNumber: Int = 0,
    val office: String = "", // "Finance" or "Registrar"
    val studentId: String = "",
    val studentName: String = "",
    val course: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val status: String = "waiting", // "waiting", "called", "serving", "completed", "missed"

    // Finance-specific fields
    val purposes: List<PaymentPurpose> = emptyList(),
    val totalAmount: Double = 0.0,
    val paymentMethods: List<PaymentMethod> = emptyList()
)

data class PaymentPurpose(
    val description: String = "",
    val amount: Double = 0.0
)

data class PaymentMethod(
    val type: String = "", // "cash", "card", "cheque", "gcash"
    val amount: Double = 0.0,
    val details: Map<String, String> = emptyMap() // cardType, cardHolder, bank, chequeNo, gcashName, etc.
)