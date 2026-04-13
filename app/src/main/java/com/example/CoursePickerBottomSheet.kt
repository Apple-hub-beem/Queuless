package com.example.queueless

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.textfield.TextInputEditText

class CoursePickerBottomSheet(
    private val currentSelection: String = "",
    private val onCourseSelected: (String) -> Unit
) : BottomSheetDialogFragment() {

    // ── Edit this list to match your school's courses ─────────────────────────
    private val allCourses = listOf(
        "Nursing",
        "MedTech",
        "Pharmacy",
        "RadTech",
        "Optometry",
        "Dentistry",
        "Medicine",
        "Business",
        "IT",
        "Engineering",
        "Law",
        "Arts & Sciences",
        "SHS - STEM",
        "SHS - ABM",
        "SHS - HUMSS",
        "SHS - Arts & Design",
        "Graduate Programs",
        "Other"
    )
    // ─────────────────────────────────────────────────────────────────────────

    private lateinit var adapter: CourseAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.bottom_sheet_course_picker, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val etSearch  = view.findViewById<TextInputEditText>(R.id.etSearch)
        val rvCourses = view.findViewById<RecyclerView>(R.id.rvCourses)

        adapter = CourseAdapter(allCourses, currentSelection) { course ->
            onCourseSelected(course)
            dismiss()
        }

        rvCourses.layoutManager = LinearLayoutManager(requireContext())
        rvCourses.adapter = adapter

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                adapter.filter(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    // ── RecyclerView Adapter ──────────────────────────────────────────────────

    private inner class CourseAdapter(
        private val allItems: List<String>,
        private var selected: String,
        private val onClick: (String) -> Unit
    ) : RecyclerView.Adapter<CourseAdapter.VH>() {

        private var filtered = allItems.toMutableList()

        inner class VH(view: View) : RecyclerView.ViewHolder(view) {
            val name: TextView   = view.findViewById(R.id.tvCourseName)
            val check: ImageView = view.findViewById(R.id.ivCheck)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
            VH(LayoutInflater.from(parent.context).inflate(R.layout.item_course, parent, false))

        override fun getItemCount() = filtered.size

        override fun onBindViewHolder(holder: VH, position: Int) {
            val course = filtered[position]
            holder.name.text = course
            holder.check.visibility = if (course == selected) View.VISIBLE else View.GONE
            holder.name.setTextColor(
                if (course == selected)
                    android.graphics.Color.parseColor("#800000")
                else
                    android.graphics.Color.parseColor("#030213")
            )
            holder.itemView.setOnClickListener { onClick(course) }
        }

        fun filter(query: String) {
            filtered = if (query.isBlank()) {
                allItems.toMutableList()
            } else {
                allItems.filter { it.contains(query, ignoreCase = true) }.toMutableList()
            }
            notifyDataSetChanged()
        }
    }
}