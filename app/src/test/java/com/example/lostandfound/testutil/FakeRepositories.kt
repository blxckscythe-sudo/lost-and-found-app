package com.example.lostandfound.testutil

// In-memory test doubles for every repository interface, shared across unit tests so
// ViewModels can be constructed and exercised without touching real Firebase.

import android.location.Location
import com.example.lostandfound.data.AuthRepository
import com.example.lostandfound.data.ClaimRepository
import com.example.lostandfound.data.ConversationRepository
import com.example.lostandfound.data.DeviceLocationProvider
import com.example.lostandfound.data.FcmTokenProvider
import com.example.lostandfound.data.ItemRepository
import com.example.lostandfound.data.NetworkStatusRepository
import com.example.lostandfound.data.ReportRepository
import com.example.lostandfound.data.UserRepository
import com.example.lostandfound.model.AppUser
import com.example.lostandfound.model.Claim
import com.example.lostandfound.model.ClaimStatus
import com.example.lostandfound.model.Conversation
import com.example.lostandfound.model.Item
import com.example.lostandfound.model.Message
import com.example.lostandfound.model.Report
import com.example.lostandfound.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map

/** In-memory [AuthRepository] test double — no Firebase involved. */
class FakeAuthRepository(initialUser: AppUser? = null) : AuthRepository {
    private val _currentUser = MutableStateFlow(initialUser)
    override val currentUser: StateFlow<AppUser?> = _currentUser

    var signInResult: Result<AppUser>? = null
    var signUpResult: Result<AppUser>? = null
    var googleSignInResult: Result<AppUser>? = null
    var linkEmailResult: Result<AppUser>? = null
    var linkGoogleResult: Result<AppUser>? = null
    var isPasswordAccountValue: Boolean = true

    fun setCurrentUser(user: AppUser?) {
        _currentUser.value = user
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AppUser> =
        signInResult ?: error("signInResult not stubbed")

    override suspend fun signUpWithEmail(email: String, password: String): Result<AppUser> =
        signUpResult ?: error("signUpResult not stubbed")

    override suspend fun signInWithGoogleIdToken(idToken: String): Result<AppUser> =
        googleSignInResult ?: error("googleSignInResult not stubbed")

    override fun signOut() {
        _currentUser.value = null
    }

    override suspend fun signInAnonymously(): Result<AppUser> = error("not used in tests")

    override suspend fun linkCurrentAnonymousUserWithEmail(email: String, password: String): Result<AppUser> =
        linkEmailResult ?: error("linkEmailResult not stubbed")

    override suspend fun linkCurrentAnonymousUserWithGoogleIdToken(idToken: String): Result<AppUser> =
        linkGoogleResult ?: error("linkGoogleResult not stubbed")

    override fun isPasswordAccount(): Boolean = isPasswordAccountValue

    override suspend fun reauthenticateWithPassword(password: String): Result<Unit> = Result.success(Unit)

    override suspend fun reauthenticateWithGoogleIdToken(idToken: String): Result<Unit> = Result.success(Unit)

    override suspend fun updatePassword(newPassword: String): Result<Unit> = Result.success(Unit)

    var updateAuthDisplayNameCalls = mutableListOf<String>()
        private set

    override suspend fun updateAuthDisplayName(displayName: String): Result<Unit> {
        updateAuthDisplayNameCalls.add(displayName)
        _currentUser.value?.let { _currentUser.value = it.copy(displayName = displayName) }
        return Result.success(Unit)
    }

    override suspend fun deleteCurrentUser(): Result<Unit> = Result.success(Unit)
}

/** In-memory [UserRepository] test double, keyed by uid. */
class FakeUserRepository(
    initialProfiles: Map<String, UserProfile> = emptyMap()
) : UserRepository {
    private val profiles = MutableStateFlow(initialProfiles)
    var ensureProfileExistsCallCount = 0
        private set
    var updateDisplayNameCalls = mutableListOf<Pair<String, String>>()
        private set

    override suspend fun ensureProfileExists(user: AppUser): UserProfile {
        ensureProfileExistsCallCount++
        return profiles.value[user.uid] ?: UserProfile(uid = user.uid, displayName = user.displayName).also {
            profiles.value = profiles.value + (user.uid to it)
        }
    }

    override fun observeProfile(uid: String): Flow<UserProfile?> = profiles.map { it[uid] }

    override suspend fun getProfileOnce(uid: String): UserProfile? = profiles.value[uid]

    override suspend fun updateDisplayName(uid: String, displayName: String) {
        updateDisplayNameCalls.add(uid to displayName)
        val existing = profiles.value[uid] ?: UserProfile(uid = uid)
        profiles.value = profiles.value + (uid to existing.copy(displayName = displayName))
    }

    override suspend fun blockUser(uid: String, blockedUid: String) {
        val existing = profiles.value[uid] ?: UserProfile(uid = uid)
        profiles.value = profiles.value + (uid to existing.copy(blockedUids = existing.blockedUids + blockedUid))
    }

    override suspend fun unblockUser(uid: String, blockedUid: String) {
        val existing = profiles.value[uid] ?: return
        profiles.value = profiles.value + (uid to existing.copy(blockedUids = existing.blockedUids - blockedUid))
    }

    override suspend fun updateProfileFields(uid: String, fields: Map<String, Any?>) {
        // Not needed by current tests beyond recording that it was reachable.
    }

    override suspend fun deleteProfile(uid: String) {
        profiles.value = profiles.value - uid
    }

    override suspend fun updateFcmToken(uid: String, token: String) {
        val existing = profiles.value[uid] ?: UserProfile(uid = uid)
        profiles.value = profiles.value + (uid to existing.copy(fcmToken = token))
    }
}

/** In-memory [ItemRepository] test double. */
class FakeItemRepository(initialItems: List<Item> = emptyList()) : ItemRepository {
    private val _items = MutableStateFlow(initialItems)
    override val items: StateFlow<List<Item>> = _items

    var nextGeneratedId = "generated-id"

    override suspend fun addItem(item: Item): Item {
        val saved = item.copy(id = item.id.ifBlank { nextGeneratedId })
        _items.value = _items.value + saved
        return saved
    }

    override fun getItem(id: String): Item? = _items.value.find { it.id == id }

    override suspend fun markResolved(itemId: String) {
        _items.value = _items.value.map { if (it.id == itemId) it.copy(isResolved = true) else it }
    }

    override suspend fun updateItem(item: Item) {
        _items.value = _items.value.map { if (it.id == item.id) item else it }
    }

    override suspend fun deleteItem(itemId: String) {
        _items.value = _items.value.filterNot { it.id == itemId }
    }
}

/** In-memory [ClaimRepository] test double. */
class FakeClaimRepository(initialClaims: List<Claim> = emptyList()) : ClaimRepository {
    private val _claims = MutableStateFlow(initialClaims)
    val claimsValue: List<Claim> get() = _claims.value

    var nextGeneratedId = "generated-claim-id"
    var submitClaimError: Throwable? = null
    var updateClaimStatusError: Throwable? = null

    override fun observeClaimsForItem(itemId: String): Flow<List<Claim>> =
        _claims.map { list -> list.filter { it.itemId == itemId } }

    override fun observeClaimsByUser(uid: String): Flow<List<Claim>> =
        _claims.map { list -> list.filter { it.claimantUid == uid } }

    override suspend fun submitClaim(claim: Claim): Claim {
        submitClaimError?.let { throw it }
        val saved = claim.copy(id = claim.id.ifBlank { nextGeneratedId })
        _claims.value = _claims.value + saved
        return saved
    }

    override suspend fun updateClaimStatus(claimId: String, status: ClaimStatus) {
        updateClaimStatusError?.let { throw it }
        _claims.value = _claims.value.map { if (it.id == claimId) it.copy(status = status) else it }
    }

    override suspend fun deleteClaim(claimId: String) {
        _claims.value = _claims.value.filterNot { it.id == claimId }
    }
}

/** In-memory [ConversationRepository] test double, keyed by conversation (== claim) id. */
class FakeConversationRepository(
    initialConversations: List<Conversation> = emptyList()
) : ConversationRepository {
    private val _conversations = MutableStateFlow(initialConversations)
    val conversationsValue: List<Conversation> get() = _conversations.value

    private val _messagesByConversation = MutableStateFlow<Map<String, List<Message>>>(emptyMap())
    fun messagesFor(conversationId: String): List<Message> = _messagesByConversation.value[conversationId].orEmpty()

    var nextGeneratedMessageId = "generated-message-id"

    override fun observeConversationsForUser(uid: String): Flow<List<Conversation>> =
        _conversations.map { list -> list.filter { it.participantUids.contains(uid) } }

    override fun observeConversation(conversationId: String): Flow<Conversation?> =
        _conversations.map { list -> list.find { it.id == conversationId } }

    override fun observeMessages(conversationId: String): Flow<List<Message>> =
        _messagesByConversation.map { it[conversationId].orEmpty() }

    override suspend fun getOrCreateConversationForClaim(claim: Claim, item: Item): Conversation {
        _conversations.value.find { it.id == claim.id }?.let { return it }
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
        _conversations.value = _conversations.value + conversation
        return conversation
    }

    override suspend fun sendMessage(conversationId: String, senderUid: String, senderName: String, text: String) {
        val message = Message(
            id = nextGeneratedMessageId,
            conversationId = conversationId,
            senderUid = senderUid,
            senderName = senderName,
            text = text,
            timestamp = System.currentTimeMillis()
        )
        _messagesByConversation.value = _messagesByConversation.value +
            (conversationId to (_messagesByConversation.value[conversationId].orEmpty() + message))
        _conversations.value = _conversations.value.map {
            if (it.id == conversationId) {
                it.copy(
                    lastMessage = text,
                    lastMessageTimestamp = message.timestamp,
                    lastMessageSenderUid = senderUid
                )
            } else {
                it
            }
        }
    }

    override suspend fun markConversationRead(conversationId: String, uid: String) {
        _conversations.value = _conversations.value.map {
            if (it.id == conversationId) {
                it.copy(lastReadTimestamps = it.lastReadTimestamps + (uid to System.currentTimeMillis()))
            } else {
                it
            }
        }
    }
}

/** Always-on/off [NetworkStatusRepository] test double. */
class FakeNetworkStatusRepository(online: Boolean = true) : NetworkStatusRepository {
    private val _isOnline = MutableStateFlow(online)
    override val isOnline: StateFlow<Boolean> = _isOnline

    fun setOnline(value: Boolean) {
        _isOnline.value = value
    }
}

/** In-memory [ReportRepository] test double. */
class FakeReportRepository : ReportRepository {
    val submittedReports = mutableListOf<Report>()
    var submitReportError: Throwable? = null

    override suspend fun submitReport(report: Report): Report {
        submitReportError?.let { throw it }
        val saved = report.copy(id = report.id.ifBlank { "generated-report-id" })
        submittedReports.add(saved)
        return saved
    }
}

/** [DeviceLocationProvider] test double returning a fixed (or null) fix. */
class FakeDeviceLocationProvider(private var location: Location? = null) : DeviceLocationProvider {
    fun setLocation(value: Location?) {
        location = value
    }

    override suspend fun getLastKnownLocation(): Location? = location
}

/** [FcmTokenProvider] test double returning a fixed (or null) token. */
class FakeFcmTokenProvider(private var token: String? = "fake-fcm-token") : FcmTokenProvider {
    fun setToken(value: String?) {
        token = value
    }

    override suspend fun getToken(): String? = token
}
