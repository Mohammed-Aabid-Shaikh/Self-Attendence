package com.aabid.selfattendance.ui.home

import android.app.AlertDialog
import android.app.Dialog
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.aabid.selfattendance.databinding.FragmentHomeBinding
import com.aabid.selfattendance.R
import com.aabid.selfattendance.SubjectDetailActivity
import com.aabid.selfattendance.models.Subject
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private lateinit var homeViewModel: HomeViewModel
    private lateinit var subjectAdapter: SubjectAdapter
    private val firebaseAuth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val realtimeDatabase: DatabaseReference by lazy { FirebaseDatabase.getInstance().reference }
    private var subjectsListener: ValueEventListener? = null
    private lateinit var subjectsRef: DatabaseReference

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        //homeViewModel = ViewModelProvider(this).get(HomeViewModel::class.java)
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        val root: View = binding.root

        setupRecyclerView()
        //observeViewModel()
        setupSearchFunctionality() // Search bar ki functionality ke liye function

        return root

    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        listenForSubjects()
    }

    private fun setupRecyclerView() {
        subjectAdapter = SubjectAdapter(
            mutableListOf(),
            onItemClick = { subject ->
                // Normal Click: SubjectDetailActivity open karein
                val intent = Intent(requireContext(), SubjectDetailActivity::class.java).apply {
                    putExtra("SUBJECT_ID", subject.subjectId)
                    putExtra("SUBJECT_NAME", subject.subjectName)
                }
                startActivity(intent)
            },
            onItemLongClick = { view, subject ->
                // Long Press: Popup menu dikhayein
                showPopupMenu(view, subject)
            }
        )
        binding.subjectsRecyclerView.layoutManager = LinearLayoutManager(context)
        binding.subjectsRecyclerView.adapter = subjectAdapter
    }

    private fun listenForSubjects() {
        val currentUser = firebaseAuth.currentUser
        if (currentUser == null) {
            binding.textEmptyView.visibility = View.VISIBLE
            binding.subjectsRecyclerView.visibility = View.GONE
            binding.loadingAnimation.visibility = View.GONE
            return
        }

        binding.loadingAnimation.visibility = View.VISIBLE

        subjectsRef = realtimeDatabase.child("users").child(currentUser.uid).child("subjects")


        subjectsListener?.let { subjectsRef.removeEventListener(it) } // Remove old listener if any

        subjectsListener = subjectsRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                binding.loadingAnimation.visibility = View.GONE

                if (!snapshot.exists()) {
                    binding.textEmptyView.visibility = View.VISIBLE
                    binding.subjectsRecyclerView.visibility = View.GONE
                    return
                }

                val subjects = mutableListOf<Subject>()
                for (subjectSnapshot in snapshot.children) {
                    val subject = subjectSnapshot.getValue(Subject::class.java)
                    if (subject != null) {
                        subject.subjectId = subjectSnapshot.key ?: ""
                        subjects.add(subject)
                    }
                }

                if (subjects.isEmpty()) {
                    binding.textEmptyView.visibility = View.VISIBLE
                    binding.subjectsRecyclerView.visibility = View.GONE
                } else {
                    subjects.reverse()
                    subjectAdapter.updateData(subjects)
                    binding.textEmptyView.visibility = View.GONE
                    binding.subjectsRecyclerView.visibility = View.VISIBLE
                }
            }

            override fun onCancelled(error: DatabaseError) {
                binding.loadingAnimation.visibility = View.GONE
                Toast.makeText(context, "Failed to load subjects: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }


    private fun showPopupMenu(view: View, subject: Subject) {
        val popup = androidx.appcompat.widget.PopupMenu(requireContext(), view)
        popup.menuInflater.inflate(R.menu.subject_item_menu, popup.menu)

        try {
            val field = popup.javaClass.getDeclaredField("mPopup")
            field.isAccessible = true
            val menuHelper = field.get(popup)
            val classPopupHelper = Class.forName(menuHelper.javaClass.name)
            val setForceIcons = classPopupHelper.getMethod("setForceShowIcon", Boolean::class.javaPrimitiveType)
            setForceIcons.invoke(menuHelper, true)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        popup.setOnMenuItemClickListener { menuItem ->
            when(menuItem.itemId) {
                R.id.menu_rename -> {
                    showRenameDialog(subject)
                    true
                }
                R.id.menu_delete -> {
                    showDeleteDialog(subject)
                    true
                }
                // ... (baaki ke menu items)
                else -> false
            }
        }
        popup.show()
    }


    private fun showRenameDialog(subject: Subject) {
        val dialog = Dialog(requireContext())
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_rename_subject)

        // *** YAHAN BADLAV KIYA GAYA HAI ***
        // Dialog ki width ko screen ki width ka 90% set karein
        dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.90).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val etNewName = dialog.findViewById<EditText>(R.id.editNewName)
        etNewName.setText(subject.subjectName)
        etNewName.requestFocus()

        dialog.findViewById<Button>(R.id.btnCancel).setOnClickListener {
            dialog.dismiss()
        }

        dialog.findViewById<Button>(R.id.btnRename).setOnClickListener {
            val newName = etNewName.text.toString().trim()
            if (newName.isNotEmpty()) {
                renameSubjectInDatabase(subject, newName, dialog)
            } else {
                Toast.makeText(context, "Name cannot be empty", Toast.LENGTH_SHORT).show()
            }
        }
        dialog.show()
    }

    private fun renameSubjectInDatabase(subject: Subject, newName: String, dialog: Dialog) {
        val userId = firebaseAuth.currentUser?.uid ?: return
        //realtimeDatabase.child("subjects").child(userId).child(subject.subjectId)
        realtimeDatabase.child("users").child(userId).child("subjects").child(subject.subjectId)
            .child("subjectName").setValue(newName)
            .addOnSuccessListener {
                dialog.dismiss()
                Toast.makeText(context, "Subject renamed successfully", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                Toast.makeText(context, "Failed to rename subject", Toast.LENGTH_SHORT).show()
            }
    }

//    private fun showDeleteConfirmationDialog(subject: Subject) {
//        AlertDialog.Builder(requireContext())
//            .setTitle("Delete Subject")
//            .setMessage("Are you sure you want to delete '${subject.subjectName}'? This action cannot be undone.")
//            .setPositiveButton("Delete") { _, _ ->
//                deleteSubjectFromDatabase(subject)
//            }
//            .setNegativeButton("Cancel", null)
//            .show()
//    }

    private fun showDeleteDialog(subject: Subject) {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_delete_subject, null)

        val title = dialogView.findViewById<TextView>(R.id.delete_title)
        val message = dialogView.findViewById<TextView>(R.id.delete_message)
        val btnCancel = dialogView.findViewById<View>(R.id.btn_cancel)
        val btnContinue = dialogView.findViewById<View>(R.id.btn_continue)

        // 👇 Subject name dynamically set karo
        title.text = "Delete ${subject.subjectName} ?"
        message.text = "This subject \"${subject.subjectName}\" and all related data will be deleted permanently."

        val alertDialog = androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .setCancelable(false)
            .create()

        btnCancel.setOnClickListener {
            alertDialog.dismiss()
        }

        btnContinue.setOnClickListener {
            alertDialog.dismiss()
            deleteSubjectFromDatabase(subject) // Firebase se delete
        }

        alertDialog.show()
    }

    private fun deleteSubjectFromDatabase(subject: Subject) {
        val userId = firebaseAuth.currentUser?.uid ?: return
        //realtimeDatabase.child("subjects").child(userId).child(subject.subjectId)
        realtimeDatabase.child("users").child(userId).child("subjects").child(subject.subjectId)
            .removeValue()
            .addOnSuccessListener {
                Toast.makeText(context, "'${subject.subjectName}' deleted", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                Toast.makeText(context, "Failed to delete subject", Toast.LENGTH_SHORT).show()
            }
    }




    private fun observeViewModel() {
        // Start me loader dikhao
        binding.loadingAnimation.visibility = View.VISIBLE
        binding.textEmptyView.visibility = View.GONE
        binding.subjectsRecyclerView.visibility = View.GONE

        homeViewModel.subjects.observe(viewLifecycleOwner) { subjects ->
            binding.loadingAnimation.visibility = View.GONE // Data aate hi loader hide karo

            if (subjects.isNullOrEmpty()) {
                binding.textEmptyView.visibility = View.VISIBLE
                binding.subjectsRecyclerView.visibility = View.GONE
            } else {
                binding.textEmptyView.visibility = View.GONE
                binding.subjectsRecyclerView.visibility = View.VISIBLE
                subjectAdapter.updateData(subjects)
            }
        }
    }

    private fun setupSearchFunctionality() {
        binding.searchIcon.setImageResource(R.drawable.search2)
        binding.searchIcon.tag = "search"

        binding.searchEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (s.isNullOrEmpty()) {
                    binding.searchIcon.setImageResource(R.drawable.search2)
                    binding.searchIcon.tag = "search"
                } else {
                    binding.searchIcon.setImageResource(R.drawable.close2)
                    binding.searchIcon.tag = "close"
                }
                subjectAdapter.filter.filter(s)
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        binding.searchIcon.setOnClickListener {
            if (binding.searchIcon.tag == "close") {
                binding.searchEditText.text.clear()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // Listener ko remove karein taaki memory leak na ho
        if (subjectsListener != null) {
            subjectsRef.removeEventListener(subjectsListener!!)
        }
        _binding = null
    }
}

