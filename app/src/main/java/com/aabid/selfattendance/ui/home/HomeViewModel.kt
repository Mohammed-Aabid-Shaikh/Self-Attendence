package com.aabid.selfattendance.ui.home

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.aabid.selfattendance.models.Subject
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class HomeViewModel : ViewModel() {

    // Private MutableLiveData jise सिर्फ ViewModel hi badal sakta hai
    private val _subjects = MutableLiveData<List<Subject>>()
    // Public LiveData jise Fragment observe karega
    val subjects: LiveData<List<Subject>> = _subjects

    private val firebaseAuth = FirebaseAuth.getInstance()
    private val database = FirebaseDatabase.getInstance().reference

    // Listener ko track karne ke liye
    private var subjectsListener: ValueEventListener? = null
    private val currentUser = firebaseAuth.currentUser

    init {
        // ViewModel ke bante hi subjects ko load karna shuru karein
        loadSubjectsFromDB()
    }

    private fun loadSubjectsFromDB() {
        if (currentUser == null) {
            _subjects.value = emptyList() // Agar user logged in nahi hai, to list ko khaali set karein
            Log.d("HomeViewModel", "User is not logged in. Cannot load subjects.")
            return
        }

        // Database mein user ke subjects ke path ka reference
        val subjectsRef = database.child("subjects").child(currentUser.uid)

        // Pehle se lage hue listener ko hatayein taaki duplicate na ho
        if (subjectsListener != null) {
            subjectsRef.removeEventListener(subjectsListener!!)
        }

        // Real-time updates ke liye listener add karein
        subjectsListener = subjectsRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val subjectList = mutableListOf<Subject>()
                // Har ek subject ke data ko loop karein
                for (subjectSnapshot in snapshot.children) {
                    val subject = subjectSnapshot.getValue(Subject::class.java)
                    if (subject != null) {
                        // Subject ki unique key ko subjectId mein save karein
                        subject.subjectId = subjectSnapshot.key ?: ""
                        subjectList.add(subject)
                    }
                }
                // Naye subjects ko upar dikhane ke liye list ko reverse karein
                subjectList.reverse()
                _subjects.value = subjectList // LiveData ko nayi list se update karein
                Log.d("HomeViewModel", "Subjects loaded: ${subjectList.size} items")
            }

            override fun onCancelled(error: DatabaseError) {
                // Error ke case mein list ko khaali set karein
                _subjects.value = emptyList()
                Log.e("HomeViewModel", "Database error: ${error.message}")
            }
        })
    }

    // ViewModel ke destroy hone par listener ko remove karein taaki memory leak na ho
    override fun onCleared() {
        super.onCleared()
        if (currentUser != null && subjectsListener != null) {
            database.child("subjects").child(currentUser.uid).removeEventListener(subjectsListener!!)
        }
    }
}