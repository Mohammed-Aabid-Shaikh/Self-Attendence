package com.aabid.selfattendance.models

import com.google.firebase.database.Exclude

/**
 * Yeh data class ek single subject ya work ki details ko hold karti hai.
 */
data class Subject(
    @get:Exclude // Isse yeh field database mein data ke andar save nahi hogi
    var subjectId: String = "",
    var subjectName: String = "",
    var percentage: Int = 0,
    var createdAt: String = ""
)

