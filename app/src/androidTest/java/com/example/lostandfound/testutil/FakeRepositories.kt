package com.example.lostandfound.testutil

import android.location.Location
import com.example.lostandfound.data.AuthRepository
import com.example.lostandfound.data.ClaimRepository
import com.example.lostandfound.data.ConversationRepository
import com.example.lostandfound.data.DeviceLocationProvider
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

/** In-memory test doubles for the Compose UI flow tests — no real Firebase/network involved,
 *  so these tests exercise the actual screens without depending on backend state. Mirrors the
 *  fakes under src/test (kept separate since test/androidTest are different source sets). */
class FakeAuthRepository(initialUser: AppUser? = null) : AuthRepository {
    private val _currentUser = MutableStateFlow(initialUser)
    override val currentUser: StateFlow<AppUser?> = _currentUser

    var signInResult: Result<AppUser>? = null
    var signUpResult: Result<AppUser>? = null
    var googleSignInResult: Result<AppUser>? = null
    var linkEmailResult: Result<AppUser>? = null
    var linkGoogleResult: Result<AppUser>? = null

    override suspend fun signInWithEmail(email: String, password: String): Result<AppUser> =
        signInResult ?: error("signInResult not stubbed")

    override suspend fun signUpWithEmail(email: String, password: String): Result<AppUser> =
        signUpResult ?: error("signUpResult not stubbed")

    override suspend fun signInWithGoogleIdToken(idToken: String): Result<AppUser> =
        googleSignInResult ?: error("googleSignInResult not stubbed")

    override fun signOut() {
        _currentUser.value = null
    }

    override suspend fun signInAnonymously(): Result<AppUser> = error("not used in these tests")

    override suspend fun linkCurrentAnonymousUserWithEmail(email: String, password: String): Result<AppUser> =
        linkEmailResult ?: error("linkEmailResult not stubbed")

    override suspend fun linkCurrentAnonymousUserWithGoogleIdToken(idToken: String): Result<AppUser> =
        linkGoogleResult ?: error("linkGoogleResult not stubbed")

    override fun isPasswordAccount(): Boolean = true

    override suspend fun reauthenticateWithPassword(password: String): Result<Unit> = Result.success(Unit)

    override suspend fun reauthenticateWithGoogleIdToken(idToken: String): Result<Unit> = Result.success(Unit)

    override suspend fun updatePassword(newPassword: String): Result<Unit> = Result.success(Unit)

    override suspend fun updateAuthDisplayName(displayName: String): Result<Unit> {
        _currentUser.value?.let { _currentUser.value = it.copy(displayName = displayName) }
        return Result.success(Unit)
    }

    override suspend fun deleteCurrentUser(): Result<Unit> = Result.success(Unit)
}

class FakeUserRepository(
    initialProfiles: Map<String, UserProfile> = emptyMap()
) : UserRepository {
    private val profiles = MutableStateFlow(initialProfiles)

    override suspend fun ensureProfileExists(user: AppUser): UserProfile =
        profiles.value[user.uid] ?: UserProfile(uid = user.uid, displayName = user.displayName).also {
            profiles.value = profiles.value + (user.uid to it)
        }

    override fun observeProfile(uid: String): Flow<UserProfile?> = profiles.map { it[uid] }

    override suspend fun getProfileOnce(uid: String): UserProfile? = profiles.value[uid]

    override suspend fun updateDisplayName(uid: String, displayName: String) {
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

    override suspend fun updateProfileFields(uid: String, fields: Map<String, Any?>) = Unit

    override suspend fun deleteProfile(uid: String) {
        profiles.value = profiles.value - uid
    }

    override suspend fun updateFcmToken(uid: String, token: String) {
        val existing = profiles.value[uid] ?: UserProfile(uid = uid)
        profiles.value = profiles.value + (uid to existing.copy(fcmToken = token))
    }
}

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

class FakeClaimRepository(initialClaims: List<Claim> = emptyList()) : ClaimRepository {
    private val _claims = MutableStateFlow(initialClaims)
    val claimsValue: List<Claim> get() = _claims.value

    var nextGeneratedId = "generated-claim-id"

    override fun observeClaimsForItem(itemId: String): Flow<List<Claim>> =
        _claims.map { list -> list.filter { it.itemId == itemId } }

    override fun observeClaimsByUser(uid: String): Flow<List<Claim>> =
        _claims.map { list -> list.filter { it.claimantUid == uid } }

    override suspend fun submitClaim(claim: Claim): Claim {
        val saved = claim.copy(id = claim.id.ifBlank { nextGeneratedId })
        _claims.value = _claims.value + saved
        return saved
    }

    override suspend fun updateClaimStatus(claimId: String, status: ClaimStatus) {
        _claims.value = _claims.value.map { if (it.id == claimId) it.copy(status = status) else it }
    }

    override suspend fun deleteClaim(claimId: String) {
        _claims.value = _claims.value.filterNot { it.id == claimId }
    }
}

class FakeReportRepository : ReportRepository {
    val submittedReports = mutableListOf<Report>()

    override suspend fun submitReport(report: Report): Report {
        val saved = report.copy(id = report.id.ifBlank { "generated-report-id" })
        submittedReports.add(saved)
        return saved
    }
}

class FakeConversationRepository(
    initialConversations: List<Conversation> = emptyList()
) : ConversationRepository {
    private val _conversations = MutableStateFlow(initialConversations)
    private val _messagesByConversation = MutableStateFlow<Map<String, List<Message>>>(emptyMap())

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
            id = "generated-message-id",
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
                it.copy(lastMessage = text, lastMessageTimestamp = message.timestamp, lastMessageSenderUid = senderUid)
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

class FakeNetworkStatusRepository(online: Boolean = true) : NetworkStatusRepository {
    private val _isOnline = MutableStateFlow(online)
    override val isOnline: StateFlow<Boolean> = _isOnline
}

class FakeDeviceLocationProvider(private val location: Location? = null) : DeviceLocationProvider {
    override suspend fun getLastKnownLocation(): Location? = location
}
