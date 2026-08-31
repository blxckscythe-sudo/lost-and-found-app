/**
 * Header: Defines the abstraction over conversations and their messages — create-on-claim, observe list/single/messages, send, mark read.
 * Declares the messaging surface the UI layer depends on without knowing about Firestore's document/subcollection shape.
 * Implemented by FirestoreConversationRepository and used by MessagesViewModel, ConversationViewModel, and ItemDetailViewModel.
 */

package com.example.lostandfound.data

import com.example.lostandfound.model.Claim
import com.example.lostandfound.model.Conversation
import com.example.lostandfound.model.Item
import com.example.lostandfound.model.Message
import kotlinx.coroutines.flow.Flow

interface ConversationRepository {
    /** Live conversations [uid] is a participant in — for the Messages list. */
    fun observeConversationsForUser(uid: String): Flow<List<Conversation>>

    /** Live updates for a single conversation (name/last-message/read-state changes). */
    fun observeConversation(conversationId: String): Flow<Conversation?>

    /** Live, timestamp-ordered messages within a conversation — for the chat screen. */
    fun observeMessages(conversationId: String): Flow<List<Message>>

    /** Creates the conversation between [claim]'s claimant and [item]'s reporter if it doesn't
     *  already exist (keyed by [claim]'s id, so this is safe to call every time a claim is
     *  submitted), otherwise returns the existing one. */
    suspend fun getOrCreateConversationForClaim(claim: Claim, item: Item): Conversation

    suspend fun sendMessage(conversationId: String, senderUid: String, senderName: String, text: String)

    /** Stamps [uid]'s last-read time on [conversationId] to now, clearing their unread indicator. */
    suspend fun markConversationRead(conversationId: String, uid: String)
}

/** Provides the single, app-wide [ConversationRepository] instance. */
object ConversationRepositoryProvider {
    val repository: ConversationRepository by lazy { FirestoreConversationRepository() }
}
