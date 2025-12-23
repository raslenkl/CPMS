// data/AuthRepository.kt
package com.example.cpms.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

object AuthRepository {
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    fun login(email: String, password: String, onResult: (Boolean, String?) -> Unit) {
        auth.signInWithEmailAndPassword(email.trim(), password)
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.message) }
    }

    fun register(email: String, password: String, onResult: (Boolean, String?) -> Unit) {
        auth.createUserWithEmailAndPassword(email.trim(), password)
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.message) }
    }

    fun logout() {
        auth.signOut()
    }

    fun isLoggedIn(): Boolean = auth.currentUser != null

    fun getCurrentUserUid(): String? = auth.currentUser?.uid

    /**
     * Get the companyId of the current logged-in user
     * Returns null if not logged in or no companyId
     */
    suspend fun getCurrentUserCompanyId(): String? {
        val uid = getCurrentUserUid() ?: return null
        return try {
            val doc = db.collection("users").document(uid).get().await()
            doc.getString("companyId")
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Get the role of the current user ("owner", "manager", "staff")
     */
    suspend fun getCurrentUserRole(): String? {
        val uid = getCurrentUserUid() ?: return null
        return try {
            val doc = db.collection("users").document(uid).get().await()
            doc.getString("role")
        } catch (e: Exception) {
            null
        }
    }
}