package com.example.umelec

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FirestoreElectionHelper {
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
    private const val ELECTIONS_COLLECTION = "elections"
    private const val TAG = "FirestoreElectionHelper"

    fun determineElectionState(
        onSuccess: (ElectionState) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser == null) {
            onFailure("User not authenticated")
            return
        }

        firestore.collection("users").document(currentUser.uid)
            .get()
            .addOnSuccessListener { userDoc ->
                if (!userDoc.exists()) {
                    onFailure("User profile not found")
                    return@addOnSuccessListener
                }

                val userCollege = userDoc.getString("college").orEmpty()
                if (userCollege.isEmpty()) {
                    onFailure("User college information not found")
                    return@addOnSuccessListener
                }

                firestore.collection(ELECTIONS_COLLECTION)
                    .whereEqualTo("isActive", true)
                    .whereEqualTo("college", userCollege)
                    .get()
                    .addOnSuccessListener { documents ->
                        if (documents.isEmpty) {
                            onSuccess(ElectionState.NO_ELECTION)
                            return@addOnSuccessListener
                        }

                        val mostRecentElection = documents.documents.maxByOrNull { doc ->
                            doc.getTimestamp("startDate")?.toDate()?.time ?: 0L
                        }

                        if (mostRecentElection == null) {
                            onSuccess(ElectionState.NO_ELECTION)
                            return@addOnSuccessListener
                        }

                        val firestoreStatus = mostRecentElection.getString("status")
                            ?.trim()
                            ?.lowercase()
                            ?: "pending"

                        if (!isElectionApprovedForMobile(firestoreStatus)) {
                            Log.d(TAG, "Election blocked: status=$firestoreStatus")
                            onSuccess(ElectionState.NO_ELECTION)
                            return@addOnSuccessListener
                        }

                        val now = Date()
                        val startDate = mostRecentElection.getTimestamp("startDate")?.toDate()
                            ?: Date(Long.MAX_VALUE)
                        val endDate = mostRecentElection.getTimestamp("endDate")?.toDate()
                            ?: Date(0)

                        val state = when {
                            now.before(startDate) -> ElectionState.UPCOMING
                            now.after(endDate) -> ElectionState.ENDED
                            else -> ElectionState.ONGOING
                        }

                        onSuccess(state)
                    }
                    .addOnFailureListener {
                        Log.e(TAG, "determineElectionState failed: ${it.message}", it)
                        onFailure(it.message ?: "Error determining election state")
                    }
            }
            .addOnFailureListener {
                Log.e(TAG, "User lookup failed: ${it.message}", it)
                onFailure(it.message ?: "Failed to load user profile")
            }
    }

    fun getCurrentElection(
        onSuccess: (ElectionDetails?) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser == null) {
            onFailure("User not authenticated")
            return
        }

        firestore.collection("users").document(currentUser.uid)
            .get()
            .addOnSuccessListener { userDoc ->
                if (!userDoc.exists()) {
                    onFailure("User profile not found")
                    return@addOnSuccessListener
                }

                val userCollege = userDoc.getString("college").orEmpty()
                if (userCollege.isEmpty()) {
                    onFailure("User college information not found")
                    return@addOnSuccessListener
                }

                firestore.collection(ELECTIONS_COLLECTION)
                    .whereEqualTo("isActive", true)
                    .whereEqualTo("college", userCollege)
                    .get()
                    .addOnSuccessListener { documents ->
                        if (documents.isEmpty) {
                            Log.d(TAG, "No active elections found for getCurrentElection")
                            onSuccess(null)
                            return@addOnSuccessListener
                        }

                        val mostRecentDoc = documents.documents.maxByOrNull { doc ->
                            doc.getTimestamp("startDate")?.toDate()?.time ?: 0L
                        }

                        if (mostRecentDoc == null) {
                            Log.d(TAG, "No valid election document found")
                            onSuccess(null)
                            return@addOnSuccessListener
                        }

                        val firestoreStatus = mostRecentDoc.getString("status")
                            ?.trim()
                            ?.lowercase()
                            ?: "pending"

                        if (!isElectionApprovedForMobile(firestoreStatus)) {
                            Log.d(TAG, "Current election hidden from mobile: status=$firestoreStatus")
                            onSuccess(null)
                            return@addOnSuccessListener
                        }

                        val data = mostRecentDoc.data ?: run {
                            Log.d(TAG, "Election document has no data")
                            onSuccess(null)
                            return@addOnSuccessListener
                        }

                        val title = data["title"] as? String
                            ?: data["electionName"] as? String
                            ?: ""

                        val startDate = mostRecentDoc.getTimestamp("startDate")?.toDate() ?: Date()
                        val endDate = mostRecentDoc.getTimestamp("endDate")?.toDate() ?: Date()

                        val period = formatDateRange(startDate, endDate)
                        val status = when {
                            Date().before(startDate) -> "Upcoming"
                            Date().after(endDate) -> "Ended"
                            else -> "Ongoing"
                        }

                        val electionDetails = ElectionDetails(
                            title = title,
                            period = period,
                            status = status
                        )

                        Log.d(TAG, "Current election loaded: $title ($status)")
                        onSuccess(electionDetails)
                    }
                    .addOnFailureListener { exception ->
                        Log.e(TAG, "Error getting current election: ${exception.message}", exception)
                        onFailure(exception.message ?: "Failed to get election details")
                    }
            }
            .addOnFailureListener { exception ->
                Log.e(TAG, "Error getting user profile: ${exception.message}", exception)
                onFailure(exception.message ?: "Failed to get user profile")
            }
    }

    fun getCurrentElectionId(
        onSuccess: (String?) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser == null) {
            onFailure("User not authenticated")
            return
        }

        firestore.collection("users").document(currentUser.uid)
            .get()
            .addOnSuccessListener { userDoc ->
                if (!userDoc.exists()) {
                    onFailure("User profile not found")
                    return@addOnSuccessListener
                }

                val userCollege = userDoc.getString("college").orEmpty()
                if (userCollege.isEmpty()) {
                    onFailure("User college information not found")
                    return@addOnSuccessListener
                }

                firestore.collection(ELECTIONS_COLLECTION)
                    .whereEqualTo("isActive", true)
                    .whereEqualTo("college", userCollege)
                    .get()
                    .addOnSuccessListener { documents ->
                        if (documents.isEmpty) {
                            Log.d(TAG, "No active elections found for getCurrentElectionId")
                            onSuccess(null)
                            return@addOnSuccessListener
                        }

                        val mostRecentDoc = documents.documents.maxByOrNull { doc ->
                            doc.getTimestamp("startDate")?.toDate()?.time ?: 0L
                        }

                        if (mostRecentDoc == null) {
                            Log.d(TAG, "No valid election document found")
                            onSuccess(null)
                            return@addOnSuccessListener
                        }

                        val firestoreStatus = mostRecentDoc.getString("status")
                            ?.trim()
                            ?.lowercase()
                            ?: "pending"

                        if (!isElectionApprovedForMobile(firestoreStatus)) {
                            Log.d(TAG, "Election ID blocked from mobile: status=$firestoreStatus")
                            onSuccess(null)
                            return@addOnSuccessListener
                        }

                        Log.d(TAG, "Current election ID: ${mostRecentDoc.id}")
                        onSuccess(mostRecentDoc.id)
                    }
                    .addOnFailureListener { exception ->
                        Log.e(TAG, "Error getting election ID: ${exception.message}", exception)
                        onFailure(exception.message ?: "Failed to get election ID")
                    }
            }
            .addOnFailureListener { exception ->
                Log.e(TAG, "Error getting user profile: ${exception.message}", exception)
                onFailure(exception.message ?: "Failed to get user profile")
            }
    }

    fun hasUserVoted(
        userId: String,
        electionId: String,
        onSuccess: (Boolean) -> Unit,
        onFailure: (String) -> Unit
    ) {
        firestore.collection("votes")
            .whereEqualTo("userId", userId)
            .whereEqualTo("electionId", electionId)
            .limit(1)
            .get()
            .addOnSuccessListener { documents ->
                onSuccess(!documents.isEmpty)
            }
            .addOnFailureListener { exception ->
                Log.e(TAG, "Error checking if user voted: ${exception.message}", exception)
                onFailure(exception.message ?: "Failed to check vote status")
            }
    }

    private fun isElectionApprovedForMobile(status: String): Boolean {
        return status in setOf("approved", "ongoing", "completed", "official")
    }

    private fun formatDateRange(startDate: Date, endDate: Date): String {
        val format = SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault())
        val startStr = format.format(startDate)
        val endStr = format.format(endDate)
        return "$startStr - $endStr"
    }
}
