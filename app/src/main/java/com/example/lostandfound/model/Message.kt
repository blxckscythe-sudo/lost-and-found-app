/**
 * Header: Defines the Message data class — a single chat message within a Conversation.
 * Carries the sender's uid/name, the message text, and a server-stamped timestamp for ordering.
 * Stored in the "conversations/{conversationId}/messages" Firestore subcollection via FirestoreConversationRepository.
 */

package com.example.lostandfound.model

/** A single chat message, stored under `conversations/{conversationId}/messages` keyed by auto id. */
data class Message(
    val id: String = "",
    val conversationId: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val text: String = "",
    val timestamp: Long = 0L
)
