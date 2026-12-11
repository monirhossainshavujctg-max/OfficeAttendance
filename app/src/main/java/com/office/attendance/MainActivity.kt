package com.office.attendance

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.checkbox.MaterialCheckBox
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.office.attendance.data.AttendanceRecord
import com.office.attendance.data.AttendanceStatus
import com.office.attendance.data.AttendanceStorage
import com.office.attendance.ui.AttendanceAdapter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_USER_EMAIL = "extra_user_email"
    }

    private lateinit var storage: AttendanceStorage
    private lateinit var adapter: AttendanceAdapter

    private val currentCalendar = Calendar.getInstance()
    private val keyFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayFormatter = SimpleDateFormat("dd MMM, yyyy (EEEE)", Locale("bn", "BD"))
    private val timeFormatter = SimpleDateFormat("hh:mm a", Locale.US)

    private var selectedFilter: AttendanceStatus? = null

    // UI Views
    private lateinit var tvLoggedInUser: TextView
    private lateinit var tvSelectedDate: TextView
    private lateinit var tvCountPresent: TextView
    private lateinit var tvCountHalfDay: TextView
    private lateinit var tvCountEarlyLeave: TextView
    private lateinit var tvCountAbsent: TextView
    private lateinit var chipGroupShortcuts: ChipGroup
    private lateinit var layoutEmptyState: LinearLayout
    private lateinit var recyclerAttendance: RecyclerView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val currentUser = try {
            if (FirebaseApp.getApps(this).isNotEmpty()) FirebaseAuth.getInstance().currentUser else null
        } catch (_: Exception) {
            null
        }
        val userEmail = currentUser?.email ?: intent.getStringExtra(EXTRA_USER_EMAIL).orEmpty()
        val userScope = currentUser?.uid ?: userEmail.ifBlank { "default_user" }

        storage = AttendanceStorage(this, userScope)

        initViews()
        tvLoggedInUser.text = if (userEmail.isNotBlank()) "👤 $userEmail" else "দৈনিক উপস্থিতি, ইন-আউট ও ছুটির হিসাব"

        setupRecyclerView()
        setupListeners()
        refreshShortcuts()
        refreshAttendanceUI()
    }

    private fun initViews() {
        tvLoggedInUser = findViewById(R.id.tvLoggedInUser)
        tvSelectedDate = findViewById(R.id.tvSelectedDate)
        tvCountPresent = findViewById(R.id.tvCountPresent)
        tvCountHalfDay = findViewById(R.id.tvCountHalfDay)
        tvCountEarlyLeave = findViewById(R.id.tvCountEarlyLeave)
        tvCountAbsent = findViewById(R.id.tvCountAbsent)
        chipGroupShortcuts = findViewById(R.id.chipGroupShortcuts)
        layoutEmptyState = findViewById(R.id.layoutEmptyState)
        recyclerAttendance = findViewById(R.id.recyclerAttendance)
    }

    private fun setupRecyclerView() {
        adapter = AttendanceAdapter(
            items = emptyList(),
            onQuickCheckOut = { record ->
                val nowTime = timeFormatter.format(Calendar.getInstance().time)
                val updated = record.copy(outTime = nowTime)
                storage.upsertRecord(updated)
                refreshAttendanceUI()
                Toast.makeText(this, "${record.employeeName}-এর প্রস্থানের সময় ($nowTime) সেভ হয়েছে", Toast.LENGTH_SHORT).show()
            },
            onEdit = { record ->
                showEntryDialog(existingRecord = record)
            },
            onDelete = { record ->
                AlertDialog.Builder(this)
                    .setTitle("এন্ট্রি মুছুন")
                    .setMessage("আপনি কি নিশ্চিতভাবে ${record.employeeName}-এর আজকের হিসাব মুছে ফেলতে চান?")
                    .setPositiveButton("মুছুন") { _, _ ->
                        storage.deleteRecord(record.id)
                        refreshAttendanceUI()
                    }
                    .setNegativeButton("বাতিল", null)
                    .show()
            }
        )
        recyclerAttendance.layoutManager = LinearLayoutManager(this)
        recyclerAttendance.adapter = adapter
    }

    private fun setupListeners() {
        findViewById<MaterialButton>(R.id.btnLogout).setOnClickListener {
            try {
                if (FirebaseApp.getApps(this).isNotEmpty()) {
                    FirebaseAuth.getInstance().signOut()
                }
            } catch (_: Exception) {
            }
            val intent = Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            finish()
        }

        findViewById<TextView>(R.id.btnPrevDate).setOnClickListener {
            currentCalendar.add(Calendar.DAY_OF_MONTH, -1)
            refreshAttendanceUI()
        }

        findViewById<TextView>(R.id.btnNextDate).setOnClickListener {
            currentCalendar.add(Calendar.DAY_OF_MONTH, 1)
            refreshAttendanceUI()
        }

        tvSelectedDate.setOnClickListener {
            DatePickerDialog(
                this,
                { _, year, month, day ->
                    currentCalendar.set(year, month, day)
                    refreshAttendanceUI()
                },
                currentCalendar.get(Calendar.YEAR),
                currentCalendar.get(Calendar.MONTH),
                currentCalendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        findViewById<ExtendedFloatingActionButton>(R.id.fabAddAttendance).setOnClickListener {
            showEntryDialog()
        }

        findViewById<MaterialButton>(R.id.btnManageShortcuts).setOnClickListener {
            showManageShortcutsDialog()
        }

        findViewById<TextView>(R.id.tvQuickAddAll).setOnClickListener {
            val dateKey = keyFormatter.format(currentCalendar.time)
            val existingToday = storage.getRecordsByDate(dateKey)
            val shortcuts = storage.getShortcuts()
            val nowTime = timeFormatter.format(Calendar.getInstance().time)
            var addedCount = 0

            for (sc in shortcuts) {
                if (existingToday.none { it.employeeName.equals(sc.name, ignoreCase = true) }) {
                    storage.upsertRecord(
                        AttendanceRecord(
                            dateKey = dateKey,
                            employeeName = sc.name,
                            designation = sc.designation,
                            status = AttendanceStatus.PRESENT,
                            inTime = nowTime
                        )
                    )
                    addedCount++
                }
            }
            refreshAttendanceUI()
            Toast.makeText(this, "$addedCount জন কর্মীর উপস্থিতি যোগ হয়েছে", Toast.LENGTH_SHORT).show()
        }

        findViewById<MaterialButton>(R.id.btnExportCsv).setOnClickListener {
            shareDailyReport()
        }

        findViewById<ChipGroup>(R.id.chipGroupFilter).setOnCheckedStateChangeListener { _, checkedIds ->
            val id = checkedIds.firstOrNull()
            selectedFilter = when (id) {
                R.id.chipFilterPresent -> AttendanceStatus.PRESENT
                R.id.chipFilterHalf -> AttendanceStatus.HALF_DAY
                R.id.chipFilterEarly -> AttendanceStatus.EARLY_LEAVE
                R.id.chipFilterAbsent -> AttendanceStatus.ABSENT
                else -> null
            }
            refreshAttendanceUI()
        }
    }

    private fun refreshShortcuts() {
        chipGroupShortcuts.removeAllViews()
        val shortcuts = storage.getShortcuts()
        for (sc in shortcuts) {
            val chip = Chip(this).apply {
                text = "+ ${sc.name}"
                setChipBackgroundColorResource(R.color.primary_light)
                setTextColor(resources.getColor(R.color.primary, theme))
                setOnClickListener {
                    showEntryDialog(prefillName = sc.name, prefillDesignation = sc.designation)
                }
            }
            chipGroupShortcuts.addView(chip)
        }
    }

    private fun refreshAttendanceUI() {
        val dateKey = keyFormatter.format(currentCalendar.time)
        tvSelectedDate.text = displayFormatter.format(currentCalendar.time)

        val dayRecords = storage.getRecordsByDate(dateKey)

        tvCountPresent.text = dayRecords.count { it.status == AttendanceStatus.PRESENT }.toString()
        tvCountHalfDay.text = dayRecords.count { it.status == AttendanceStatus.HALF_DAY }.toString()
        tvCountEarlyLeave.text = dayRecords.count { it.status == AttendanceStatus.EARLY_LEAVE }.toString()
        tvCountAbsent.text = dayRecords.count { it.status == AttendanceStatus.ABSENT }.toString()

        val filtered = if (selectedFilter == null) {
            dayRecords
        } else {
            dayRecords.filter { it.status == selectedFilter }
        }

        adapter.updateData(filtered)
        if (filtered.isEmpty()) {
            layoutEmptyState.visibility = View.VISIBLE
            recyclerAttendance.visibility = View.GONE
        } else {
            layoutEmptyState.visibility = View.GONE
            recyclerAttendance.visibility = View.VISIBLE
        }
    }

    private fun showEntryDialog(
        existingRecord: AttendanceRecord? = null,
        prefillName: String = "",
        prefillDesignation: String = ""
    ) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_attendance_entry, null)

        val tvDialogTitle = dialogView.findViewById<TextView>(R.id.tvDialogTitle)
        val etName = dialogView.findViewById<TextInputEditText>(R.id.etEmployeeName)
        val etDesignation = dialogView.findViewById<TextInputEditText>(R.id.etDesignation)
        val cbSaveShortcut = dialogView.findViewById<MaterialCheckBox>(R.id.cbSaveShortcut)
        val rgStatus = dialogView.findViewById<RadioGroup>(R.id.rgStatus)
        val rbPresent = dialogView.findViewById<RadioButton>(R.id.rbPresent)
        val rbHalfDay = dialogView.findViewById<RadioButton>(R.id.rbHalfDay)
        val rbEarlyLeave = dialogView.findViewById<RadioButton>(R.id.rbEarlyLeave)
        val rbAbsent = dialogView.findViewById<RadioButton>(R.id.rbAbsent)
        val layoutTimePickers = dialogView.findViewById<LinearLayout>(R.id.layoutTimePickers)
        val btnPickInTime = dialogView.findViewById<MaterialButton>(R.id.btnPickInTime)
        val btnPickOutTime = dialogView.findViewById<MaterialButton>(R.id.btnPickOutTime)
        val etNote = dialogView.findViewById<TextInputEditText>(R.id.etNote)

        var selectedInTime = existingRecord?.inTime ?: timeFormatter.format(Calendar.getInstance().time)
        var selectedOutTime = existingRecord?.outTime ?: ""

        if (existingRecord != null) {
            tvDialogTitle.text = "অ্যাটেন্ডেন্স এডিট করুন"
            etName.setText(existingRecord.employeeName)
            etDesignation.setText(existingRecord.designation)
            etNote.setText(existingRecord.note)
            cbSaveShortcut.visibility = View.GONE

            when (existingRecord.status) {
                AttendanceStatus.PRESENT -> rbPresent.isChecked = true
                AttendanceStatus.HALF_DAY -> rbHalfDay.isChecked = true
                AttendanceStatus.EARLY_LEAVE -> rbEarlyLeave.isChecked = true
                AttendanceStatus.ABSENT -> rbAbsent.isChecked = true
            }
        } else {
            etName.setText(prefillName)
            etDesignation.setText(prefillDesignation)
        }

        fun updateTimeButtons() {
            btnPickInTime.text = if (selectedInTime.isNotBlank()) "প্রবেশ: $selectedInTime" else "প্রবেশ সময় দিন"
            btnPickOutTime.text = if (selectedOutTime.isNotBlank()) "প্রস্থান: $selectedOutTime" else "প্রস্থান সময় দিন"
        }
        updateTimeButtons()

        rgStatus.setOnCheckedChangeListener { _, checkedId ->
            layoutTimePickers.visibility = if (checkedId == R.id.rbAbsent) View.GONE else View.VISIBLE
        }
        if (rbAbsent.isChecked) layoutTimePickers.visibility = View.GONE

        btnPickInTime.setOnClickListener {
            pickTime { formatted ->
                selectedInTime = formatted
                updateTimeButtons()
            }
        }

        btnPickOutTime.setOnClickListener {
            pickTime { formatted ->
                selectedOutTime = formatted
                updateTimeButtons()
            }
        }

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setPositiveButton("সেভ করুন", null)
            .setNegativeButton("বাতিল", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = etName.text?.toString()?.trim() ?: ""
                if (name.isEmpty()) {
                    etName.error = "কর্মীর নাম লিখুন"
                    return@setOnClickListener
                }
                val designation = etDesignation.text?.toString()?.trim() ?: ""
                val note = etNote.text?.toString()?.trim() ?: ""

                val status = when (rgStatus.checkedRadioButtonId) {
                    R.id.rbHalfDay -> AttendanceStatus.HALF_DAY
                    R.id.rbEarlyLeave -> AttendanceStatus.EARLY_LEAVE
                    R.id.rbAbsent -> AttendanceStatus.ABSENT
                    else -> AttendanceStatus.PRESENT
                }

                if (cbSaveShortcut.isChecked) {
                    storage.addShortcutIfNotExists(name, designation)
                    refreshShortcuts()
                }

                val dateKey = existingRecord?.dateKey ?: keyFormatter.format(currentCalendar.time)
                val record = AttendanceRecord(
                    id = existingRecord?.id ?: java.util.UUID.randomUUID().toString(),
                    dateKey = dateKey,
                    employeeName = name,
                    designation = designation,
                    status = status,
                    inTime = if (status == AttendanceStatus.ABSENT) "" else selectedInTime,
                    outTime = if (status == AttendanceStatus.ABSENT) "" else selectedOutTime,
                    note = note
                )

                storage.upsertRecord(record)
                refreshAttendanceUI()
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun pickTime(onPicked: (String) -> Unit) {
        val cal = Calendar.getInstance()
        TimePickerDialog(
            this,
            { _, hourOfDay, minute ->
                cal.set(Calendar.HOUR_OF_DAY, hourOfDay)
                cal.set(Calendar.MINUTE, minute)
                onPicked(timeFormatter.format(cal.time))
            },
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE),
            false
        ).show()
    }

    private fun showManageShortcutsDialog() {
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_manage_shortcuts, null)
        val etNewName = view.findViewById<TextInputEditText>(R.id.etNewShortcutName)
        val btnAdd = view.findViewById<MaterialButton>(R.id.btnAddShortcutItem)
        val recycler = view.findViewById<RecyclerView>(R.id.recyclerShortcuts)

        val shortcuts = storage.getShortcuts()

        class ShortcutListAdapter : RecyclerView.Adapter<ShortcutListAdapter.VH>() {
            inner class VH(v: View) : RecyclerView.ViewHolder(v) {
                val tvTitle: TextView = v.findViewById(android.R.id.text1)
            }

            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
                val v = LayoutInflater.from(parent.context)
                    .inflate(android.R.layout.simple_list_item_1, parent, false)
                return VH(v)
            }

            override fun onBindViewHolder(holder: VH, position: Int) {
                val item = shortcuts[position]
                holder.tvTitle.text = "👤 ${item.name}   (মুছতে ট্যাপ করুন)"
                holder.itemView.setOnClickListener {
                    storage.removeShortcut(item.id)
                    shortcuts.removeAt(position)
                    notifyDataSetChanged()
                    refreshShortcuts()
                }
            }

            override fun getItemCount() = shortcuts.size
        }

        val listAdapter = ShortcutListAdapter()
        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = listAdapter

        btnAdd.setOnClickListener {
            val name = etNewName.text?.toString()?.trim() ?: ""
            if (name.isNotEmpty()) {
                storage.addShortcutIfNotExists(name)
                shortcuts.clear()
                shortcuts.addAll(storage.getShortcuts())
                listAdapter.notifyDataSetChanged()
                refreshShortcuts()
                etNewName.setText("")
            }
        }

        AlertDialog.Builder(this)
            .setView(view)
            .setPositiveButton("সম্পন্ন", null)
            .show()
    }

    private fun shareDailyReport() {
        val dateKey = keyFormatter.format(currentCalendar.time)
        val displayDate = displayFormatter.format(currentCalendar.time)
        val records = storage.getRecordsByDate(dateKey)

        if (records.isEmpty()) {
            Toast.makeText(this, "শেয়ার করার মতো কোনো ডেটা নেই", Toast.LENGTH_SHORT).show()
            return
        }

        val sb = StringBuilder()
        sb.appendLine("📋 অফিস অ্যাটেন্ডেন্স রিপোর্ট")
        sb.appendLine("তারিখ: $displayDate")
        sb.appendLine("--------------------------------")
        records.forEachIndexed { idx, r ->
            sb.appendLine("${idx + 1}. ${r.employeeName} [${r.status.labelBn}]")
            if (r.status != AttendanceStatus.ABSENT) {
                sb.appendLine("   প্রবেশ: ${r.inTime.ifBlank { "-" }} | প্রস্থান: ${r.outTime.ifBlank { "-" }}")
            }
            if (r.note.isNotBlank()) {
                sb.appendLine("   নোট: ${r.note}")
            }
        }

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "অফিস অ্যাটেন্ডেন্স - $displayDate")
            putExtra(Intent.EXTRA_TEXT, sb.toString())
        }
        startActivity(Intent.createChooser(intent, "রিপোর্ট শেয়ার করুন"))
    }
}
