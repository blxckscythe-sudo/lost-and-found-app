/**
 * Header: Firestore-backed implementation of ClaimRepository, reading/writing the "claims" collection.
 * Maintains per-item and per-user snapshot listeners that sort results client-side to avoid needing composite indexes.
 * Instantiated behind ClaimRepositoryProvider; submitted claims here are what trigger conversation creation.
 */

package com.example.lostandfound.data

import com.example.lostandfound.model.Claim
import com.example.lostandfound.model.ClaimStatus
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

private const val CLAIMS_COLLECTION = "claims"

/**
 * Firestore-backed [ClaimRepository]. Queries filter by a single field and sort client-side
 * rather than combining a `where` with an `orderBy` on a different field, which would require
 * a manually-created Firestore composite index.
 */
class FirestoreClaimRepository : ClaimRepository {

    private val db = FirebaseFirestore.getInstance()
    private val claimsCollection = db.collection(CLAIMS_COLLECTION)

    override fun observeClaimsForItem(itemId: String): Flow<List<Claim>> = callbackFlow {
        val registration = claimsCollection.whereEqualTo("itemId", itemId)
            .addSnapshotListener { snapshot, _ ->
                val claims = snapshot?.documents
                    ?.mapNotNull { it.toClaim() }
                    ?.sortedByDescending { it.timestamp }
                    ?: emptyList()
                trySend(claims)
            }
        awaitClose { registration.remove() }
    }

    override fun observeClaimsByUser(uid: String): Flow<List<Claim>> = callbackFlow {
        val registration = claimsCollection.whereEqualTo("claimantUid", uid)
            .addSnapshotListener { snapshot, _ ->
                val claims = snapshot?.documents
                    ?.mapNotNull { it.toClaim() }
                    ?.sortedByDescending { it.timestamp }
                    ?: emptyList()
                trySend(claims)
            }
        awaitClose { registration.remove() }
    }

    override suspend fun submitClaim(claim: Claim): Claim {
        val docRef = claimsCollection.document()
        val saved = claim.copy(id = docRef.id)
        docRef.set(saved.toFirestoreMap()).await()
        return saved
    }

    override suspend fun updateClaimStatus(claimId: String, status: ClaimStatus) {
        claimsCollection.document(claimId).update("status", status.name).await()
    }

    override suspend fun deleteClaim(claimId: String) {
        claimsCollection.document(claimId).delete().await()
    }
}

/** Field set written for a newly-submitted claim, with a server-stamped [Claim.timestamp]. */
private fun Claim.toFirestoreMap(): Map<String, Any?> = mapOf(
    "itemId" to itemId,
    "claimantUid" to claimantUid,
    "claimantName" to claimantName,
    "claimantEmail" to claimantEmail,
    "message" to message,
    "status" to status.name,
    "timestamp" to FieldValue.serverTimestamp()
)

/** Parses a Firestore document into a [Claim], or null if it's missing the required [itemId]
 *  field. */
private fun DocumentSnapshot.toClaim(): Claim? {
    val itemId = getString("itemId") ?: return null
    return Claim(
        id = id,
        itemId = itemId,
        claimantUid = getString("claimantUid") ?: "",
        claimantName = getString("claimantName") ?: "",
        claimantEmail = getString("claimantEmail") ?: "",
        message = getString("message") ?: "",
        timestamp = getTimestamp("timestamp")?.toDate()?.time ?: 0L,
        status = getString("status")
            ?.let { runCatching { ClaimStatus.valueOf(it) }.getOrNull() }
            ?: ClaimStatus.Pending
    )
}
