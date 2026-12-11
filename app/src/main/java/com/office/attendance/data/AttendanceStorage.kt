package com.office.attendance.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class AttendanceStorage(context: Context, userScope: String = "default_user") {

    private val safeScope = userScope.replace(Regex("[^a-zA-Z0-9._-]"), "_")
    private val prefs = context.getSharedPreferences("office_attendance_prefs_$safeScope", Context.MODE_PRIVATE)
    private val gson = Gson()

    companion object {
        private const val KEY_RECORDS = "attendance_records"
        private const val KEY_SHORTCUTS = "employee_shortcuts"
    }

    fun getAllRecords(): MutableList<AttendanceRecord> {
        val json = prefs.getString(KEY_RECORDS, null) ?: return mutableListOf()
        val type = object : TypeToken<MutableList<AttendanceRecord>>() {}.type
        return gson.fromJson(json, type) ?: mutableListOf()
    }

    fun saveAllRecords(records: List<AttendanceRecord>) {
        prefs.edit().putString(KEY_RECORDS, gson.toJson(records)).apply()
    }

    fun getRecordsByDate(dateKey: String): List<AttendanceRecord> {
        return getAllRecords().filter { it.dateKey == dateKey }
    }

    fun upsertRecord(record: AttendanceRecord) {
        val list = getAllRecords()
        val index = list.indexOfFirst { it.id == record.id }
        if (index != -1) {
            list[index] = record
        } else {
            list.add(0, record)
        }
        saveAllRecords(list)
    }

    fun deleteRecord(recordId: String) {
        val list = getAllRecords()
        list.removeAll { it.id == recordId }
        saveAllRecords(list)
    }

    fun getShortcuts(): MutableList<EmployeeShortcut> {
        val json = prefs.getString(KEY_SHORTCUTS, null)
        if (json == null) {
            val defaults = mutableListOf(
                EmployeeShortcut(name = "রফিকুল ইসলাম", designation = "অফিস সহকারী"),
                EmployeeShortcut(name = "তানভীর আহমেদ", designation = "ফিল্ড টেকনিশিয়ান"),
                EmployeeShortcut(name = "সুমাইয়া আক্তার", designation = "অ্যাকাউন্টস")
            )
            saveShortcuts(defaults)
            return defaults
        }
        val type = object : TypeToken<MutableList<EmployeeShortcut>>() {}.type
        return gson.fromJson(json, type) ?: mutableListOf()
    }

    fun saveShortcuts(shortcuts: List<EmployeeShortcut>) {
        prefs.edit().putString(KEY_SHORTCUTS, gson.toJson(shortcuts)).apply()
    }

    fun addShortcutIfNotExists(name: String, designation: String = "") {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val list = getShortcuts()
        if (list.none { it.name.equals(trimmed, ignoreCase = true) }) {
            list.add(EmployeeShortcut(name = trimmed, designation = designation.trim()))
            saveShortcuts(list)
        }
    }

    fun removeShortcut(id: String) {
        val list = getShortcuts()
        list.removeAll { it.id == id }
        saveShortcuts(list)
    }
}
