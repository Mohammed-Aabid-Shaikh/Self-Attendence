package com.aabid.selfattendance.ui.home

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Filter
import android.widget.Filterable
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.aabid.selfattendance.R
import com.aabid.selfattendance.models.Subject
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import java.util.*
import kotlin.collections.ArrayList

class SubjectAdapter(
    initialSubjects: List<Subject>,
    private val onItemClick: (Subject) -> Unit, // Normal click ke liye listener
    private val onItemLongClick: (View, Subject) -> Unit // Long press ke liye listener
) : RecyclerView.Adapter<SubjectAdapter.SubjectViewHolder>(), Filterable {

    private var subjectList: MutableList<Subject> = initialSubjects.toMutableList()
    private var subjectListFull: List<Subject> = ArrayList(initialSubjects)

    /**
     * ViewHolder class jo har item ke views ko hold karti hai.
     */
    class SubjectViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val subjectName: TextView = view.findViewById(R.id.subject_name_text)
        val percentageText: TextView = view.findViewById(R.id.percentage_text)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SubjectViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_subject, parent, false)
        return SubjectViewHolder(view)
    }

    override fun onBindViewHolder(holder: SubjectViewHolder, position: Int) {
        val subject = subjectList[position]
        holder.subjectName.text = subject.subjectName

        // 🔥 Load percentage live from Firebase
        loadSubjectPercentage(subject, holder)

        // Normal click listener
        holder.itemView.setOnClickListener {
            onItemClick(subject)
        }

        // Long press listener
        holder.itemView.setOnLongClickListener {
            onItemLongClick(it, subject)
            true
        }
    }

    private fun loadSubjectPercentage(subject: Subject, holder: SubjectViewHolder) {

        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return

        val ref = FirebaseDatabase.getInstance().reference
            .child("users")
            .child(userId)
            .child("subjects")
            .child(subject.subjectId)
            .child("attendance")

        ref.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {

                var present = 0
                var absent = 0
                var half = 0
                var ot = 0

                // Loop year → month → days
                for (yearSnap in snapshot.children) {
                    for (monthSnap in yearSnap.children) {
                        for (daySnap in monthSnap.children) {

                            val v = daySnap.value
                            val status = when (v) {
                                is String -> v
                                is Map<*, *> -> v["status"]?.toString() ?: ""
                                else -> ""
                            }

                            when (status) {
                                "present" -> present++
                                "absent" -> absent++
                                "half_day" -> half++
                                "ot" -> ot++
                            }
                        }
                    }
                }

                val total = present + absent + half + ot
                val percent = if (total == 0) 0 else (present * 100 / total)

                subject.percentage = percent
                holder.percentageText.text = "$percent%"

                val context = holder.itemView.context

                //  Apply circle color
                when {
                    percent >= 75 -> {
                        holder.percentageText.background =
                            ContextCompat.getDrawable(context, R.drawable.circle_background_green)
                        holder.percentageText.setTextColor(
                            ContextCompat.getColor(context, R.color.green)
                        )
                    }
                    percent >= 40 -> {
                        holder.percentageText.background =
                            ContextCompat.getDrawable(context, R.drawable.circle_background_orange)
                        holder.percentageText.setTextColor(
                            ContextCompat.getColor(context, R.color.orange)
                        )
                    }
                    else -> {
                        holder.percentageText.background =
                            ContextCompat.getDrawable(context, R.drawable.circle_background_red)
                        holder.percentageText.setTextColor(
                            ContextCompat.getColor(context, R.color.red)
                        )
                    }
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }


    override fun getItemCount() = subjectList.size

    // Search functionality ke liye getFilter method
    override fun getFilter(): Filter {
        return subjectFilter
    }

    private val subjectFilter = object : Filter() {
        override fun performFiltering(constraint: CharSequence?): FilterResults {
            val filteredList: MutableList<Subject> = ArrayList()
            if (constraint.isNullOrEmpty()) {
                filteredList.addAll(subjectListFull)
            } else {
                val filterPattern = constraint.toString().lowercase(Locale.getDefault()).trim()
                for (item in subjectListFull) {
                    if (item.subjectName.lowercase(Locale.getDefault()).contains(filterPattern)) {
                        filteredList.add(item)
                    }
                }
            }
            val results = FilterResults()
            results.values = filteredList
            return results
        }

        @Suppress("UNCHECKED_CAST")
        override fun publishResults(constraint: CharSequence?, results: FilterResults?) {
            subjectList.clear()
            if (results?.values != null) {
                subjectList.addAll(results.values as List<Subject>)
            }
            notifyDataSetChanged()
        }
    }

    // HomeFragment se data update karne ke liye function
    fun updateData(newSubjects: List<Subject>) {
        subjectList.clear()
        subjectList.addAll(newSubjects)
        subjectListFull = ArrayList(newSubjects)
        notifyDataSetChanged()
    }

    // UI update karne ke liye functions
    fun renameSubject(position: Int, newName: String) {
        if (position in subjectList.indices) {
            subjectList[position].subjectName = newName
            notifyItemChanged(position)
        }
    }

    fun removeSubject(position: Int) {
        if (position in subjectList.indices) {
            subjectList.removeAt(position)
            notifyItemRemoved(position)
        }
    }
}