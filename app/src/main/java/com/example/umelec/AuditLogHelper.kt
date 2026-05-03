package com.example.umelec

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.Timestamp

object AuditLogHelper {
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private const val TAG = "AuditLogHelper"

    // REMOVED the "Unknown User" default from the parameters
    // to prevent the app from ever using it.
    fun logAction(action: String, details: String) {
        val currentUser = auth.currentUser ?: return
        val uid = currentUser.uid

        db.collection("users").document(uid).get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    // Pulling EXACTLY what you showed in your fields
                    val fName = document.getString("firstname") ?: ""
                    val lName = document.getString("lastname") ?: ""
                    val fullName = "$fName $lName".trim()

                    // Fallback to email only if BOTH name fields are empty in DB
                    val finalName = if (fullName.isEmpty()) currentUser.email ?: "No Name" else fullName
                    val userProgram = document.getString("program") ?: "N/A"

                    val logData = hashMapOf(
                        "userId" to uid,
                        "userEmail" to (currentUser.email ?: "unknown"),
                        "userName" to finalName,
                        "college" to userProgram,
                        "action" to action,
                        "details" to details,
                        "timestamp" to Timestamp.now()
                    )

                    db.collection("auditLogs").add(logData)
                        .addOnSuccessListener {
                            Log.d(TAG, "Successfully logged for: $finalName")
                        }
                } else {
                    Log.e(TAG, "UID $uid not found in 'users' collection. Check your Firestore!")
                }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Firestore error: ${e.message}")
            }
    }
}