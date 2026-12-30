package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CoCreateRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun deterministicConversationId(uidA: String, uidB: String): String {
        val sorted = listOf(uidA, uidB).sorted()
        return "conv_${sorted[0].take(16)}_${sorted[1].take(16)}"
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
    }

    // ---- OBSERVE STREAMS ----

    fun observeOwnProfile(uid: String): Flow<UserProfile?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error -> logFlowError(error, OperationType.GET, "users/$uid"); throw error }

    fun observePrivateInfo(uid: String): Flow<PrivateContactInfo?> =
        db.collection("users").document(uid).collection("private").document("info")
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(PrivateContactInfo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error -> logFlowError(error, OperationType.GET, "users/$uid/private/info"); throw error }

    fun observeFollowingIds(uid: String): Flow<Set<String>> =
        db.collection("users").document(uid).collection("following")
            .snapshots()
            .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
            .catch { error -> logFlowError(error, OperationType.LIST, "users/$uid/following"); throw error }

    fun observeWalletTransactions(uid: String): Flow<List<WalletTransaction>> =
        db.collection("users").document(uid).collection("walletTransactions")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error -> logFlowError(error, OperationType.LIST, "users/$uid/walletTransactions"); throw error }

    fun observeDirectoryUsers(): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error -> logFlowError(error, OperationType.LIST, "users"); throw error }

    fun observeReels(): Flow<List<ReelPost>> =
        db.collection("reels")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ReelPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error -> logFlowError(error, OperationType.LIST, "reels"); throw error }

    fun observeConversations(uid: String): Flow<List<Conversation>> =
        db.collection("conversations")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .catch { error -> logFlowError(error, OperationType.LIST, "conversations"); throw error }

    fun observeMessages(uid: String, conversationId: String): Flow<List<ChatMessage>> = flow {
        require(conversationId.isNotBlank())
        emitAll(
            db.collection("conversations").document(conversationId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    logFlowError(error, OperationType.LIST, "conversations/$conversationId/messages")
                    throw error
                }
        )
    }

    fun observeOrders(uid: String): Flow<List<EscrowOrder>> =
        db.collection("orders")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(EscrowOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .catch { error -> logFlowError(error, OperationType.LIST, "orders"); throw error }

    private fun logFlowError(error: Throwable, op: OperationType, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val toLog = firestoreError ?: (error as? Exception) ?: return
        if (auth.currentUser != null) {
            handleFirestoreError(toLog, op, path)
        }
    }

    // ---- PROFILE & PRIVACY MUTATIONS ----

    suspend fun createInitialProfile(
        displayName: String,
        handle: String,
        role: String,
        niche: String,
        bio: String,
        phone: String,
        location: String,
        startingRateInr: Long
    ): Result<Unit> = runMutation(OperationType.CREATE, "users/${auth.currentUser?.uid ?: "none"}") {
        val uid = requireUserId()
        val email = auth.currentUser?.email.orEmpty()
        val emailVerified = auth.currentUser?.isEmailVerified ?: false
        val cleanHandle = handle.trim().lowercase().removePrefix("@")
            .replace(Regex("[^a-z0-9_]"), "")
            .take(32)
            .ifBlank { "creator_${uid.take(6).lowercase()}" }
        val cleanName = displayName.trim().take(60).ifBlank { "CoCreate Member" }
        val cleanBio = bio.trim().take(240)
        val cleanNiche = niche.ifBlank { "Reels/Shorts" }
        val validRole = if (role in listOf("CREATOR", "EDITOR", "BOTH")) role else "CREATOR"

        val defaultPackages = if (validRole == "CREATOR") {
            emptyList()
        } else {
            listOf(
                ServicePackage("1 Trending Reel Edit", startingRateInr.coerceAtLeast(100L), 24L, "Fast cuts, captions & SFX"),
                ServicePackage("5 Reels Bundle", (startingRateInr.coerceAtLeast(100L) * 4), 72L, "Best value monthly drop")
            ).map { it.toMap() }
        }

        val batch = db.batch()
        val publicRef = db.collection("users").document(uid)
        batch.set(
            publicRef,
            mapOf(
                "uid" to uid,
                "displayName" to cleanName,
                "handle" to cleanHandle,
                "role" to validRole,
                "bio" to cleanBio,
                "niche" to cleanNiche,
                "avatarPreset" to if (validRole == "EDITOR") "cyber" else "graded",
                "startingRateInr" to startingRateInr.coerceIn(0L, 500000L),
                "deliveryHours" to 24L,
                "followersCount" to 0L,
                "followingCount" to 0L,
                "contactVerified" to emailVerified,
                "redTickPro" to false,
                "showEmailPublic" to false,
                "showPhonePublic" to false,
                "showLocationPublic" to false,
                "publicEmail" to "",
                "publicPhone" to "",
                "publicLocation" to "",
                "packages" to defaultPackages,
                "completedOrders" to 0L,
                "ratingTenths" to 50L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        val privateRef = publicRef.collection("private").document("info")
        batch.set(
            privateRef,
            mapOf(
                "userId" to uid,
                "email" to email.take(120),
                "phone" to phone.trim().take(24),
                "exactLocation" to location.trim().take(120),
                "upiId" to "",
                "walletBalanceInr" to 2000L, // Starter demo escrow balance for testing hire flow
                "escrowLockedInr" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
    }

    suspend fun updatePrivacySettings(
        showEmailPublic: Boolean,
        showPhonePublic: Boolean,
        showLocationPublic: Boolean,
        privateInfo: PrivateContactInfo
    ): Result<Unit> = runMutation(OperationType.UPDATE, "users/${auth.currentUser?.uid}/privacy") {
        val uid = requireUserId()
        val batch = db.batch()
        batch.update(
            db.collection("users").document(uid),
            mapOf(
                "showEmailPublic" to showEmailPublic,
                "showPhonePublic" to showPhonePublic,
                "showLocationPublic" to showLocationPublic,
                "publicEmail" to if (showEmailPublic) privateInfo.email.take(120) else "",
                "publicPhone" to if (showPhonePublic) privateInfo.phone.take(24) else "",
                "publicLocation" to if (showLocationPublic) privateInfo.exactLocation.take(120) else "",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
    }

    suspend fun updateContactDetails(
        phone: String,
        exactLocation: String,
        upiId: String,
        currentProfile: UserProfile
    ): Result<Unit> = runMutation(OperationType.UPDATE, "users/${auth.currentUser?.uid}/private/info") {
        val uid = requireUserId()
        val cleanPhone = phone.trim().take(24)
        val cleanLoc = exactLocation.trim().take(120)
        val cleanUpi = upiId.trim().take(80)
        val batch = db.batch()
        batch.update(
            db.collection("users").document(uid).collection("private").document("info"),
            mapOf(
                "phone" to cleanPhone,
                "exactLocation" to cleanLoc,
                "upiId" to cleanUpi,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        if (currentProfile.showPhonePublic || currentProfile.showLocationPublic) {
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "publicPhone" to if (currentProfile.showPhonePublic) cleanPhone else "",
                    "publicLocation" to if (currentProfile.showLocationPublic) cleanLoc else "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
    }

    suspend fun toggleRedTickPro(enable: Boolean): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/${auth.currentUser?.uid}") {
            val uid = requireUserId()
            db.collection("users").document(uid).update(
                mapOf(
                    "redTickPro" to enable,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun addServicePackage(currentPackages: List<ServicePackage>, pkg: ServicePackage): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/${auth.currentUser?.uid}") {
            val uid = requireUserId()
            require(currentPackages.size < 6) { "Maximum 6 packages allowed" }
            val updated = (currentPackages + pkg.copy(title = pkg.title.trim().take(80))).map { it.toMap() }
            db.collection("users").document(uid).update(
                mapOf(
                    "packages" to updated,
                    "startingRateInr" to updated.minOfOrNull { (it["priceInr"] as? Long) ?: 300L }.let { it ?: 300L },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // ---- FOLLOW SYSTEM ----

    suspend fun toggleFollow(
        target: UserProfile,
        currentlyFollowing: Boolean,
        myProfile: UserProfile,
        isShowcaseTarget: Boolean
    ): Result<Unit> = runMutation(OperationType.WRITE, "users/${target.uid}/follow") {
        val uid = requireUserId()
        if (uid == target.uid) return@runMutation
        val batch = db.batch()
        val myFollowRef = db.collection("users").document(uid).collection("following").document(target.uid)
        val myProfileRef = db.collection("users").document(uid)

        if (currentlyFollowing) {
            batch.delete(myFollowRef)
            batch.update(
                myProfileRef,
                mapOf(
                    "followingCount" to (myProfile.followingCount - 1L).coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (!isShowcaseTarget) {
                val edgeRef = db.collection("users").document(target.uid).collection("followers").document(uid)
                batch.delete(edgeRef)
                batch.update(
                    db.collection("users").document(target.uid),
                    mapOf(
                        "followersCount" to (target.followersCount - 1L).coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        } else {
            batch.set(
                myFollowRef,
                mapOf(
                    "followerUid" to uid,
                    "targetUid" to target.uid,
                    "targetName" to target.displayName.take(60),
                    "targetHandle" to target.handle.take(32),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                myProfileRef,
                mapOf(
                    "followingCount" to (myProfile.followingCount + 1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (!isShowcaseTarget) {
                val edgeRef = db.collection("users").document(target.uid).collection("followers").document(uid)
                batch.set(
                    edgeRef,
                    mapOf(
                        "followerUid" to uid,
                        "targetUid" to target.uid,
                        "targetName" to myProfile.displayName.take(60),
                        "targetHandle" to myProfile.handle.take(32),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    db.collection("users").document(target.uid),
                    mapOf(
                        "followersCount" to (target.followersCount + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }
        batch.commit().await()
    }

    // ---- REELS & HIRING REQUESTS ----

    suspend fun publishPost(
        author: UserProfile,
        postType: String,
        title: String,
        caption: String,
        niche: String,
        budgetInr: Long,
        deliveryHours: Long,
        thumbnailPreset: String,
        mediaLabel: String
    ): Result<Unit> = runMutation(OperationType.CREATE, "reels") {
        val uid = requireUserId()
        require(title.trim().length >= 2) { "Title must be at least 2 characters" }
        val docRef = db.collection("reels").document()
        docRef.set(
            mapOf(
                "authorId" to uid,
                "authorName" to author.displayName.take(60),
                "authorHandle" to author.handle.take(32),
                "authorRole" to author.role,
                "authorRedTick" to author.isRedTickVerified,
                "postType" to if (postType == "HIRING_REQUEST") "HIRING_REQUEST" else "REEL_DEMO",
                "title" to title.trim().take(100),
                "caption" to caption.trim().take(300),
                "niche" to niche.ifBlank { "Reels/Shorts" },
                "budgetInr" to budgetInr.coerceIn(0L, 500000L),
                "deliveryHours" to deliveryHours.coerceIn(1L, 720L),
                "thumbnailPreset" to thumbnailPreset.take(30),
                "mediaLabel" to mediaLabel.take(120),
                "likesCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun toggleReelLike(reel: ReelPost, liked: Boolean): Result<Unit> =
        runMutation(OperationType.UPDATE, "reels/${reel.id}") {
            requireUserId()
            if (reel.id.startsWith("showcase_")) return@runMutation
            val next = if (liked) (reel.likesCount - 1L).coerceAtLeast(0L) else reel.likesCount + 1L
            db.collection("reels").document(reel.id).update(
                mapOf(
                    "likesCount" to next,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // ---- CHAT & WATERMARKED DEMOS ----

    suspend fun ensureConversation(myProfile: UserProfile, peer: UserProfile): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val convId = deterministicConversationId(uid, peer.uid)
        return try {
            val convRef = db.collection("conversations").document(convId)
            val snap = convRef.get().await()
            if (!snap.exists()) {
                convRef.set(
                    mapOf(
                        "memberUids" to listOf(uid, peer.uid),
                        "initiatorId" to uid,
                        "initiatorName" to myProfile.displayName.take(60),
                        "initiatorHandle" to myProfile.handle.take(32),
                        "initiatorRedTick" to myProfile.isRedTickVerified,
                        "peerId" to peer.uid,
                        "peerName" to peer.displayName.take(60),
                        "peerHandle" to peer.handle.take(32),
                        "peerRedTick" to peer.isRedTickVerified,
                        "lastMessageText" to "Started a collaboration chat",
                        "lastSenderId" to uid,
                        "typingUserId" to "",
                        "unreadCountInitiator" to 0L,
                        "unreadCountPeer" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "conversations/$convId")
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        conversation: Conversation,
        messageType: String,
        text: String,
        stickerId: String = "",
        mediaPreset: String = "",
        watermarked: Boolean = false,
        orderId: String = ""
    ): Result<Unit> = runMutation(OperationType.CREATE, "conversations/${conversation.id}/messages") {
        val uid = requireUserId()
        val convRef = db.collection("conversations").document(conversation.id)
        val msgRef = convRef.collection("messages").document()
        val previewLabel = when (messageType) {
            "STICKER" -> "Sent sticker: $text"
            "REEL_DEMO" -> "Sent Reel Demo (CoCreate Preview)"
            "IMAGE_REF" -> "Shared reference photo"
            "ORDER_CARD" -> "Escrow Order Created: $text"
            else -> text.trim().take(300)
        }
        val batch = db.batch()
        batch.set(
            msgRef,
            mapOf(
                "memberUids" to conversation.memberUids,
                "senderId" to uid,
                "messageType" to messageType,
                "text" to text.trim().take(600),
                "stickerId" to stickerId.take(40),
                "mediaPreset" to mediaPreset.take(40),
                "watermarked" to watermarked,
                "orderId" to orderId.take(128),
                "readByPeer" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        val isInitiator = conversation.initiatorId == uid
        batch.update(
            convRef,
            mapOf(
                "lastMessageText" to previewLabel.take(300),
                "lastSenderId" to uid,
                "typingUserId" to "",
                "unreadCountInitiator" to if (isInitiator) 0L else conversation.unreadCountInitiator + 1L,
                "unreadCountPeer" to if (isInitiator) conversation.unreadCountPeer + 1L else 0L,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
    }

    suspend fun setTypingStatus(conversation: Conversation, isTyping: Boolean): Result<Unit> =
        runMutation(OperationType.UPDATE, "conversations/${conversation.id}") {
            val uid = requireUserId()
            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    "typingUserId" to if (isTyping) uid else "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun markConversationRead(conversation: Conversation): Result<Unit> =
        runMutation(OperationType.UPDATE, "conversations/${conversation.id}") {
            val uid = requireUserId()
            val isInitiator = conversation.initiatorId == uid
            val field = if (isInitiator) "unreadCountInitiator" else "unreadCountPeer"
            db.collection("conversations").document(conversation.id).update(
                mapOf(
                    field to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun unlockWatermarkedMessage(conversationId: String, messageId: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "conversations/$conversationId/messages/$messageId") {
            requireUserId()
            db.collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
                .update(mapOf("watermarked" to false, "readByPeer" to true))
                .await()
        }

    // ---- SAFE BUSINESS ESCROW & WALLET ----

    suspend fun createEscrowOrder(
        conversation: Conversation,
        creatorProfile: UserProfile,
        privateInfo: PrivateContactInfo,
        packageTitle: String,
        amountInr: Long
    ): Result<Unit> = runMutation(OperationType.CREATE, "orders") {
        val uid = requireUserId()
        require(amountInr >= 50L) { "Minimum escrow order amount is ₹50" }
        require(privateInfo.walletBalanceInr >= amountInr) { "Insufficient wallet balance. Deposit funds first." }

        val platformFee = calculatePlatformFee(amountInr)
        val editorPayout = amountInr - platformFee
        val editorUid = conversation.counterpartId(uid)
        val editorName = conversation.counterpartName(uid)
        val orderRef = db.collection("orders").document()
        val msgRef = db.collection("conversations").document(conversation.id).collection("messages").document()
        val txRef = db.collection("users").document(uid).collection("walletTransactions").document()

        val batch = db.batch()
        batch.set(
            orderRef,
            mapOf(
                "memberUids" to conversation.memberUids,
                "creatorUid" to uid,
                "creatorName" to creatorProfile.displayName.take(60),
                "editorUid" to editorUid,
                "editorName" to editorName.take(60),
                "conversationId" to conversation.id,
                "packageTitle" to packageTitle.trim().take(120),
                "amountInr" to amountInr,
                "platformFeeInr" to platformFee,
                "editorPayoutInr" to editorPayout,
                "status" to "PENDING",
                "revisionNote" to "",
                "escrowFunded" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            msgRef,
            mapOf(
                "memberUids" to conversation.memberUids,
                "senderId" to uid,
                "messageType" to "ORDER_CARD",
                "text" to "$packageTitle • ₹$amountInr secured in escrow",
                "stickerId" to "",
                "mediaPreset" to "",
                "watermarked" to false,
                "orderId" to orderRef.id,
                "readByPeer" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(
            db.collection("conversations").document(conversation.id),
            mapOf(
                "lastMessageText" to "Escrow Order: $packageTitle (₹$amountInr)",
                "lastSenderId" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(
            db.collection("users").document(uid).collection("private").document("info"),
            mapOf(
                "walletBalanceInr" to (privateInfo.walletBalanceInr - amountInr).coerceAtLeast(0L),
                "escrowLockedInr" to (privateInfo.escrowLockedInr + amountInr),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            txRef,
            mapOf(
                "userId" to uid,
                "txType" to "ESCROW_LOCK",
                "title" to "Escrow Funded: $packageTitle".take(120),
                "amountInr" to amountInr,
                "platformFeeInr" to platformFee,
                "method" to "Escrow",
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
    }

    suspend fun updateOrderStatus(
        order: EscrowOrder,
        newStatus: String,
        revisionNote: String,
        privateInfo: PrivateContactInfo?,
        watermarkedMessages: List<ChatMessage>
    ): Result<Unit> = runMutation(OperationType.UPDATE, "orders/${order.id}") {
        val uid = requireUserId()
        require(order.status != "COMPLETED") { "Completed orders are locked." }
        val batch = db.batch()
        batch.update(
            db.collection("orders").document(order.id),
            mapOf(
                "status" to newStatus,
                "revisionNote" to revisionNote.trim().take(240),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        if (newStatus == "COMPLETED" && privateInfo != null) {
            val newLocked = (privateInfo.escrowLockedInr - order.amountInr).coerceAtLeast(0L)
            batch.update(
                db.collection("users").document(uid).collection("private").document("info"),
                mapOf(
                    "escrowLockedInr" to newLocked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val txRef = db.collection("users").document(uid).collection("walletTransactions").document()
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "txType" to "PAYOUT_RELEASE",
                    "title" to "Released to ${order.editorName} (8% fee)".take(120),
                    "amountInr" to order.editorPayoutInr,
                    "platformFeeInr" to order.platformFeeInr,
                    "method" to "UPI/Escrow",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            // Unlock any watermarked preview demos inside the conversation upon payment release!
            watermarkedMessages.filter { it.watermarked }.forEach { msg ->
                batch.update(
                    db.collection("conversations").document(order.conversationId)
                        .collection("messages").document(msg.id),
                    mapOf("watermarked" to false, "readByPeer" to true)
                )
            }
        }
        batch.commit().await()
    }

    suspend fun depositFunds(privateInfo: PrivateContactInfo, amountInr: Long, method: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/${auth.currentUser?.uid}/private/info") {
            val uid = requireUserId()
            require(amountInr >= 50L) { "Minimum deposit is ₹50" }
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid).collection("private").document("info"),
                mapOf(
                    "walletBalanceInr" to privateInfo.walletBalanceInr + amountInr,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val txRef = db.collection("users").document(uid).collection("walletTransactions").document()
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "txType" to "DEPOSIT",
                    "title" to "Escrow Wallet Top-Up".take(120),
                    "amountInr" to amountInr,
                    "platformFeeInr" to 0L,
                    "method" to method.take(40),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
        }

    suspend fun withdrawFunds(privateInfo: PrivateContactInfo, amountInr: Long, method: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/${auth.currentUser?.uid}/private/info") {
            val uid = requireUserId()
            require(amountInr >= 50L) { "Minimum withdrawal is ₹50" }
            require(privateInfo.walletBalanceInr >= amountInr) { "Insufficient withdrawable balance" }
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid).collection("private").document("info"),
                mapOf(
                    "walletBalanceInr" to (privateInfo.walletBalanceInr - amountInr).coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val txRef = db.collection("users").document(uid).collection("walletTransactions").document()
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "txType" to "WITHDRAWAL",
                    "title" to "Withdrawal to $method".take(120),
                    "amountInr" to amountInr,
                    "platformFeeInr" to 0L,
                    "method" to method.take(40),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
        }

    private suspend fun runMutation(
        op: OperationType,
        path: String,
        block: suspend () -> Unit
    ): Result<Unit> = try {
        block()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }
}
