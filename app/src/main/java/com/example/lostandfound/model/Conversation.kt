/**
 * Header: Defines the Conversation data class — a message thread between an item's claimant and reporter.
 * Denormalizes participant/item names for list display and tracks per-participant last-read timestamps for unread state.
 * Created automatically when a claim is submitted; stored in the "conversations" Firestore collection via FirestoreConversationRepository.
 */

package com.example.lostandfound.model

/**
 * A message thread between a claim's claimant and the item's reporter, keyed by the claim's id
 * (so creation is idempotent — one conversation per claim). Denormalizes item/participant names
 * so the Messages list can render without extra lookups.
 */
data class Conversation(
    val id: String = "",
    val itemId: String = "",
    val itemTitle: String = "",
    val claimId: String = "",
    val claimantUid: String = "",
    val claimantName: String = "",
    val reporterUid: String = "",
    val reporterName: String = "",
    /** Always `[claimantUid, reporterUid]` — lets [com.example.lostandfound.data.ConversationRepository.observeConversationsForUser]
     *  query with a single `whereArrayContains` instead of two separate queries. */
    val participantUids: List<String> = emptyList(),
    val lastMessage: String = "",
    val lastMessageTimestamp: Long = 0L,
    val lastMessageSenderUid: String = "",
    /** Per-participant "last read" timestamp (epoch millis) — a message is unread for a
     *  participant if it postdates their own entry here. */
    val lastReadTimestamps: Map<String, Long> = emptyMap()
) {
    /** The uid of the participant who isn't [uid]. */
    fun otherUid(uid: String): String = if (claimantUid == uid) reporterUid else claimantUid

    /** The display name of the participant who isn't [uid]. */
    fun otherName(uid: String): String = if (claimantUid == uid) reporterName else claimantName

    /** True if [uid] hasn't read the latest message — i.e. someone else sent it more recently
     *  than [uid] last opened this conversation. */
    fun isUnreadFor(uid: String): Boolean =
        lastMessageTimestamp > 0L &&
            lastMessageSenderUid.isNotBlank() &&
            lastMessageSenderUid != uid &&
            (lastReadTimestamps[uid] ?: 0L) < lastMessageTimestamp
}
