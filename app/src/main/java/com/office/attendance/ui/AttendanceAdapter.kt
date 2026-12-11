package com.office.attendance.ui

import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.office.attendance.R
import com.office.attendance.data.AttendanceRecord
import com.office.attendance.data.AttendanceStatus

class AttendanceAdapter(
    private var items: List<AttendanceRecord>,
    private val onQuickCheckOut: (AttendanceRecord) -> Unit,
    private val onEdit: (AttendanceRecord) -> Unit,
    private val onDelete: (AttendanceRecord) -> Unit
) : RecyclerView.Adapter<AttendanceAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvAvatar: TextView = view.findViewById(R.id.tvAvatar)
        val tvEmployeeName: TextView = view.findViewById(R.id.tvEmployeeName)
        val tvDesignation: TextView = view.findViewById(R.id.tvDesignation)
        val tvStatusBadge: TextView = view.findViewById(R.id.tvStatusBadge)
        val layoutTimeRow: LinearLayout = view.findViewById(R.id.layoutTimeRow)
        val tvInTime: TextView = view.findViewById(R.id.tvInTime)
        val tvOutTime: TextView = view.findViewById(R.id.tvOutTime)
        val tvNote: TextView = view.findViewById(R.id.tvNote)
        val btnQuickCheckOut: MaterialButton = view.findViewById(R.id.btnQuickCheckOut)
        val btnEditRecord: MaterialButton = view.findViewById(R.id.btnEditRecord)
        val btnDeleteRecord: MaterialButton = view.findViewById(R.id.btnDeleteRecord)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_attendance, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val context = holder.itemView.context

        holder.tvEmployeeName.text = item.employeeName
        holder.tvAvatar.text = item.employeeName.firstOrNull()?.toString() ?: "অ"

        if (item.designation.isNotBlank()) {
            holder.tvDesignation.visibility = View.VISIBLE
            holder.tvDesignation.text = item.designation
        } else {
            holder.tvDesignation.visibility = View.GONE
        }

        holder.tvStatusBadge.text = item.status.labelBn
        val (bgColorRes, textColorRes) = when (item.status) {
            AttendanceStatus.PRESENT -> R.color.status_present_bg to R.color.status_present_text
            AttendanceStatus.HALF_DAY -> R.color.status_half_bg to R.color.status_half_text
            AttendanceStatus.EARLY_LEAVE -> R.color.status_early_bg to R.color.status_early_text
            AttendanceStatus.ABSENT -> R.color.status_absent_bg to R.color.status_absent_text
        }
        val bgDrawable = GradientDrawable().apply {
            cornerRadius = 24f
            setColor(ContextCompat.getColor(context, bgColorRes))
        }
        holder.tvStatusBadge.background = bgDrawable
        holder.tvStatusBadge.setTextColor(ContextCompat.getColor(context, textColorRes))

        if (item.status == AttendanceStatus.ABSENT) {
            holder.layoutTimeRow.visibility = View.GONE
            holder.btnQuickCheckOut.visibility = View.GONE
        } else {
            holder.layoutTimeRow.visibility = View.VISIBLE
            val inStr = item.inTime.ifBlank { "দেওয়া হয়নি" }
            val outStr = item.outTime.ifBlank { "চলমান..." }
            holder.tvInTime.text = "🟢 প্রবেশ: $inStr"
            holder.tvOutTime.text = "🔴 প্রস্থান: $outStr"

            holder.btnQuickCheckOut.visibility = if (item.outTime.isBlank()) View.VISIBLE else View.GONE
        }

        if (item.note.isNotBlank()) {
            holder.tvNote.visibility = View.VISIBLE
            holder.tvNote.text = "📝 নোট: ${item.note}"
        } else {
            holder.tvNote.visibility = View.GONE
        }

        holder.btnQuickCheckOut.setOnClickListener { onQuickCheckOut(item) }
        holder.btnEditRecord.setOnClickListener { onEdit(item) }
        holder.btnDeleteRecord.setOnClickListener { onDelete(item) }
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<AttendanceRecord>) {
        items = newItems
        notifyDataSetChanged()
    }
}
