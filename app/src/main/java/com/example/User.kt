package com.example.queueless

data class User(
    val firstName: String = "",
    val lastName: String = "",
    val middleName: String = "",
    val email: String = "",
    val phone: String = "",
    val studentId: String = "",
    val course: String = "",
    val gradeLevel: String = "",
    val userId: String = ""
) {
    fun getFullName(): String {
        return if (middleName.isNotEmpty()) {
            "$firstName $middleName $lastName"
        } else {
            "$firstName $lastName"
        }
    }
}