package com.office.attendance.data

import java.util.UUID

enum class AttendanceStatus(val labelBn: String) {
    PRESENT("উপস্থিত"),
    HALF_DAY("হাফ ছুটি"),
    EARLY_LEAVE("আগে প্রস্থান"),
    ABSENT("অনুপস্থিত")
}

data class EmployeeShortcut(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val designation: String = ""
)

data class AttendanceRecord(
    val id: String = UUID.randomUUID().toString(),
    val dateKey: String, // Format: yyyy-MM-dd
    val employeeName: String,
    val designation: String = "",
    val status: AttendanceStatus = AttendanceStatus.PRESENT,
    val inTime: String = "",
    val outTime: String = "",
    val note: String = ""
)
