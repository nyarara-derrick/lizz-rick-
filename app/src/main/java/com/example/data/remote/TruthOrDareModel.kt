package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class TruthOrDareActiveState(
    val activePromptId: String = "",
    val activeType: String = TYPE_TRUTH,
    val activePromptText: String = "",
    val activeAddedBy: String = "Us",
    val pickedBy: String = "Rick",
    val roundCount: Long = 0L,
    val updatedAt: Long = 0L
) {
    companion object {
        const val TYPE_TRUTH = "truth"
        const val TYPE_DARE = "dare"
    }
}
