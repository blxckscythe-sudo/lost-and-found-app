/**
 * Header: Firestore-backed implementation of ConversationRepository, reading/writing the "conversations" collection and its "messages" subcollection.
 * Provides real-time listeners for the Messages list and chat screen, plus idempotent conversation creation keyed by claim id.
 * Instantiated behind ConversationRepositoryProvider so ViewModels never touch Firestore directly.
 */

package com.example.lostandfound.data

import com.example.lostandfound.model.Claim
import com.example.lostandfound.model.Conversation
import com.example.lostandfound.model.Item
import com.example.lostandfound.model.Message
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

private const val CONVERSATIONS_COLLECTION = "conversations"
private const val MESSAGES_SUBCOLLECTION = "messages"

/**
 * Firestore-backed [ConversationRepository]. A conversation's document id is always its claim's
 * id, so [getOrCreateConversationForClaim] is naturally idempotent with no query needed to check
 * for an existing one.
 */
class FirestoreConversationRepository : ConversationRepository {

    private val db = FirebaseFirestore.getInstance()
    private val conversationsCollection = db.collection(CONVERSATIONS_COLLECTION)

    override fun observeConversationsForUser(uid: String): Flow<List<Conversation>> = callbackFlow {
        val registration = conversationsCollection.whereArrayContains("participantUids", uid)
            .addSnapshotListener { snapshot, _ ->
                val conversations = snapshot?.documents
                    ?.mapNotNull { it.toConversation() }
                    ?.sortedByDescending { it.lastMessageTimestamp }
                    ?: emptyList()
                trySend(conversations)
            }
        awaitClose { registration.remove() }
    }

    override fun observeConversation(conversationId: String): Flow<Conversation?> = callbackFlow {
        val registration = conversationsCollection.document(conversationId)
            .addSnapshotListener { snapshot, _ ->
                trySend(snapshot?.toConversation())
            }
        awaitClose { registration.remove() }
    }

    override fun observeMessages(conversationId: String): Flow<List<Message>> = callbackFlow {
        val registration = conversationsCollection.document(conversationId)
            .collection(MESSAGES_SUBCOLLECTION)
            .orderBy("timestamp")
            .addSnapshotListener { snapshot, _ ->
                val messages = snapshot?.documents?.mapNotNull { it.toMessage() } ?: emptyList()
                trySend(messages)
            }
        awaitClose { registration.remove() }
    }

    override suspend fun getOrCreateConversationForClaim(claim: Claim, item: Item): Conversation {
        val docRef = conversationsCollection.document(claim.id)
        val existing = docRef.get().await().toConversation()
        if (existing != null) return existing

        val conversation = Conversation(
            id = claim.id,
            itemId = item.id,
            itemTitle = item.title,
            claimId = claim.id,
            claimantUid = claim.claimantUid,
            claimantName = claim.claimantName,
            reporterUid = item.reporterUid,
            reporterName = item.reporterName,
            participantUids = listOf(claim.claimantUid, item.reporterUid)
        )
        docRef.set(conversation.toFirestoreMap()).await()
        return conversation
    }

    override suspend fun sendMessage(conversationId: String, senderUid: String, senderName: String, text: String) {
        val conversationRef = conversationsCollection.document(conversationId)
        val messageRef = conversationRef.collection(MESSAGES_SUBCOLLECTION).document()
        val message = Message(
            id = messageRef.id,
            conversationId = conversationId,
            senderUid = senderUid,
            senderName = senderName,
            text = text
        )
        messageRef.set(message.toFirestoreMap()).await()
        conversationRef.update(
            mapOf(
                "lastMessage" to text,
                "lastMessageTimestamp" to FieldValue.serverTimestamp(),
                "lastMessageSenderUid" to senderUid,
                "lastReadTimestamps.$senderUid" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    override suspend fun markConversationRead(conversationId: String, uid: String) {
        conversationsCollection.document(conversationId)
            .update("lastReadTimestamps.$uid", FieldValue.serverTimestamp())
            .await()
    }
}

private fun Conversation.toFirestoreMap(): Map<String, Any?> = mapOf(
    "itemId" to itemId,
    "itemTitle" to itemTitle,
    "claimId" to claimId,
    "claimantUid" to claimantUid,
    "claimantName" to claimantName,
    "reporterUid" to reporterUid,
    "reporterName" to reporterName,
    "participantUids" to participantUids,
    "lastMessage" to lastMessage,
    "lastMessageTimestamp" to null,
    "lastMessageSenderUid" to lastMessageSenderUid,
    "lastReadTimestamps" to emptyMap<String, Any?>()
)

private fun DocumentSnapshot.toConversation(): Conversation? {
    if (!exists()) return null
    val itemId = getString("itemId") ?: return null
    @Suppress("UNCHECKED_CAST")
    val rawReadMap = get("lastReadTimestamps") as? Map<String, Any?> ?: emptyMap()
    val lastReadTimestamps = rawReadMap.mapNotNull { (uid, value) ->
        (value as? Timestamp)?.toDate()?.time?.let { uid to it }
    }.toMap()

    @Suppress("UNCHECKED_CAST")
    val participantUids = (get("participantUids") as? List<String>) ?: emptyList()

    return Conversation(
        id = id,
        itemId = itemId,
        itemTitle = getString("itemTitle") ?: "",
        claimId = getString("claimId") ?: "",
        claimantUid = getString("claimantUid") ?: "",
        claimantName = getString("claimantName") ?: "",
        reporterUid = getString("reporterUid") ?: "",
        reporterName = getString("reporterName") ?: "",
        participantUids = participantUids,
        lastMessage = getString("lastMessage") ?: "",
        lastMessageTimestamp = getTimestamp("lastMessageTimestamp")?.toDate()?.time ?: 0L,
        lastMessageSenderUid = getString("lastMessageSenderUid") ?: "",
        lastReadTimestamps = lastReadTimestamps
    )
}

private fun Message.toFirestoreMap(): Map<String, Any?> = mapOf(
    "conversationId" to conversationId,
    "senderUid" to senderUid,
    "senderName" to senderName,
    "text" to text,
    "timestamp" to FieldValue.serverTimestamp()
)

private fun DocumentSnapshot.toMessage(): Message? {
    val conversationId = getString("conversationId") ?: return null
    return Message(
        id = id,
        conversationId = conversationId,
        senderUid = getString("senderUid") ?: "",
        senderName = getString("senderName") ?: "",
        text = getString("text") ?: "",
        timestamp = getTimestamp("timestamp")?.toDate()?.time ?: 0L
    )
}
