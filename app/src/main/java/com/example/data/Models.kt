package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val RED_TICK_FOLLOWER_THRESHOLD = 500
const val PLATFORM_COMMISSION_PERCENT = 8

val ALL_NICHES = listOf(
    "All",
    "Gaming/Free Fire",
    "Reels/Shorts",
    "Vlogs",
    "Motion Graphics",
    "Podcasts"
)

val EDITABLE_NICHES = ALL_NICHES.filter { it != "All" }

@Keep
@IgnoreExtraProperties
data class ServicePackage(
    val title: String = "",
    val priceInr: Long = 0L,
    val deliveryHours: Long = 24L,
    val description: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "title" to title,
        "priceInr" to priceInr,
        "deliveryHours" to deliveryHours,
        "description" to description
    )
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val handle: String = "",
    val role: String = "CREATOR", // CREATOR, EDITOR, BOTH
    val bio: String = "",
    val niche: String = "Reels/Shorts",
    val avatarPreset: String = "cyber",
    val startingRateInr: Long = 300L,
    val deliveryHours: Long = 24L,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val contactVerified: Boolean = false,
    val redTickPro: Boolean = false,
    val showEmailPublic: Boolean = false,
    val showPhonePublic: Boolean = false,
    val showLocationPublic: Boolean = false,
    val publicEmail: String = "",
    val publicPhone: String = "",
    val publicLocation: String = "",
    val packages: List<ServicePackage> = emptyList(),
    val completedOrders: Long = 0L,
    val ratingTenths: Long = 50L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isRedTickVerified: Boolean
        get() = (followersCount >= RED_TICK_FOLLOWER_THRESHOLD && contactVerified) || redTickPro

    val roleLabel: String
        get() = when (role) {
            "EDITOR" -> "Video Editor"
            "BOTH" -> "Creator + Editor"
            else -> "Content Creator"
        }

    val ratingFormatted: String
        get() = String.format("%.1f", (ratingTenths.coerceIn(0L, 50L)) / 10.0)
}

@Keep
@IgnoreExtraProperties
data class PrivateContactInfo(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val phone: String = "",
    val exactLocation: String = "",
    val upiId: String = "",
    val walletBalanceInr: Long = 0L,
    val escrowLockedInr: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReelPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorRole: String = "EDITOR",
    val authorRedTick: Boolean = false,
    val postType: String = "REEL_DEMO", // REEL_DEMO, HIRING_REQUEST
    val title: String = "",
    val caption: String = "",
    val niche: String = "Reels/Shorts",
    val budgetInr: Long = 300L,
    val deliveryHours: Long = 24L,
    val thumbnailPreset: String = "cyber",
    val mediaLabel: String = "",
    val likesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val initiatorId: String = "",
    val initiatorName: String = "",
    val initiatorHandle: String = "",
    val initiatorRedTick: Boolean = false,
    val peerId: String = "",
    val peerName: String = "",
    val peerHandle: String = "",
    val peerRedTick: Boolean = false,
    val lastMessageText: String = "",
    val lastSenderId: String = "",
    val typingUserId: String = "",
    val unreadCountInitiator: Long = 0L,
    val unreadCountPeer: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun counterpartName(currentUid: String): String =
        if (initiatorId == currentUid) peerName else initiatorName

    fun counterpartHandle(currentUid: String): String =
        if (initiatorId == currentUid) peerHandle else initiatorHandle

    fun counterpartId(currentUid: String): String =
        if (initiatorId == currentUid) peerId else initiatorId

    fun counterpartRedTick(currentUid: String): Boolean =
        if (initiatorId == currentUid) peerRedTick else initiatorRedTick

    fun unreadCountFor(currentUid: String): Long =
        if (initiatorId == currentUid) unreadCountInitiator else unreadCountPeer
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val senderId: String = "",
    val messageType: String = "TEXT", // TEXT, REEL_DEMO, IMAGE_REF, STICKER, ORDER_CARD
    val text: String = "",
    val stickerId: String = "",
    val mediaPreset: String = "",
    val watermarked: Boolean = false,
    val orderId: String = "",
    val readByPeer: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EscrowOrder(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val creatorUid: String = "",
    val creatorName: String = "",
    val editorUid: String = "",
    val editorName: String = "",
    val conversationId: String = "",
    val packageTitle: String = "",
    val amountInr: Long = 0L,
    val platformFeeInr: Long = 0L,
    val editorPayoutInr: Long = 0L,
    val status: String = "PENDING", // PENDING, IN_PROGRESS, REVISION_REQUESTED, COMPLETED
    val revisionNote: String = "",
    val escrowFunded: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val txType: String = "DEPOSIT", // DEPOSIT, ESCROW_LOCK, PAYOUT_RELEASE, WITHDRAWAL
    val title: String = "",
    val amountInr: Long = 0L,
    val platformFeeInr: Long = 0L,
    val method: String = "UPI",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class CreatorSticker(
    val id: String,
    val label: String,
    val shortCode: String
)

val CREATOR_STICKERS = listOf(
    CreatorSticker("fire_edit", "Fire Edit", "FIRE"),
    CreatorSticker("slow_mo", "Add Slow-Mo", "0.25X"),
    CreatorSticker("color_op", "Color Grading OP", "LUT"),
    CreatorSticker("final_cut", "Send Final Cut", "4K"),
    CreatorSticker("payment_sent", "Payment Sent", "PAID"),
    CreatorSticker("sfx_hit", "Need Beat Sync", "BPM")
)

fun calculatePlatformFee(amountInr: Long): Long =
    (amountInr * PLATFORM_COMMISSION_PERCENT) / 100L

/**
 * Curated editorial showcase profiles used alongside real Firestore user profiles so
 * Creators and Editors always see a rich monochrome discovery grid on first launch.
 * All follows, chats, watermarked demos, escrow orders, and wallet mutations write to real Firestore.
 */
object ShowcaseDirectory {
    val editors: List<UserProfile> = listOf(
        UserProfile(
            id = "showcase_kabeer",
            uid = "showcase_kabeer",
            displayName = "Kabeer Malhotra",
            handle = "kabeer_cuts",
            role = "EDITOR",
            bio = "High-retention Free Fire montages, velocity curves & crisp sound design. 48h turnaround guaranteed.",
            niche = "Gaming/Free Fire",
            avatarPreset = "cyber",
            startingRateInr = 300L,
            deliveryHours = 24L,
            followersCount = 1284L,
            followingCount = 142L,
            contactVerified = true,
            redTickPro = false,
            completedOrders = 86L,
            ratingTenths = 49L,
            packages = listOf(
                ServicePackage("1 Trending Reel Edit", 300L, 24L, "Velocity ramps, SFX hits, kinetic captions"),
                ServicePackage("5 Reels Bundle", 1200L, 72L, "Consistent pacing + custom monochrome LUT"),
                ServicePackage("Full Montage (3 min)", 900L, 48L, "Synced frag movie + thumbnail frame")
            )
        ),
        UserProfile(
            id = "showcase_ananya",
            uid = "showcase_ananya",
            displayName = "Ananya Iyer",
            handle = "ananya_grades",
            role = "EDITOR",
            bio = "DaVinci Resolve colorist & viral Reels/Shorts editor crafting brutalist monochrome & moody film looks.",
            niche = "Reels/Shorts",
            avatarPreset = "graded",
            startingRateInr = 450L,
            deliveryHours = 24L,
            followersCount = 842L,
            followingCount = 96L,
            contactVerified = true,
            redTickPro = false,
            completedOrders = 64L,
            ratingTenths = 50L,
            packages = listOf(
                ServicePackage("1 Signature Reel Grade", 450L, 24L, "LOG-to-cinema color grade + film grain"),
                ServicePackage("5 Reels Bundle", 1800L, 96L, "Color pipeline + retention hook edits"),
                ServicePackage("Channel Brand LUT Pack", 750L, 12L, "Custom .cube preset tailored to your rig")
            )
        ),
        UserProfile(
            id = "showcase_rohan",
            uid = "showcase_rohan",
            displayName = "Rohan Kulkarni",
            handle = "rohan_motion",
            role = "BOTH",
            bio = "After Effects 3D camera tracking, kinetic typography, and minimalist SaaS/Creator motion promos.",
            niche = "Motion Graphics",
            avatarPreset = "studio",
            startingRateInr = 700L,
            deliveryHours = 48L,
            followersCount = 615L,
            followingCount = 210L,
            contactVerified = true,
            redTickPro = true,
            completedOrders = 41L,
            ratingTenths = 48L,
            packages = listOf(
                ServicePackage("Motion Hook Intro (15s)", 700L, 48L, "3D typography + whip-pan transitions"),
                ServicePackage("Creator Promo Reel", 1500L, 72L, "Full kinetic edit + custom UI overlays")
            )
        ),
        UserProfile(
            id = "showcase_meera",
            uid = "showcase_meera",
            displayName = "Meera Nair",
            handle = "meera_vlogs",
            role = "EDITOR",
            bio = "Cinematic travel & daily vlog storytelling with clean J/L-cuts, ambient foley, and crisp subtitles.",
            niche = "Vlogs",
            avatarPreset = "raw",
            startingRateInr = 550L,
            deliveryHours = 36L,
            followersCount = 342L,
            followingCount = 118L,
            contactVerified = true,
            redTickPro = false,
            completedOrders = 29L,
            ratingTenths = 49L,
            packages = listOf(
                ServicePackage("10-Min Story Vlog", 550L, 36L, "Tight narrative cut + soundscape mix"),
                ServicePackage("Vlog + 3 Teaser Shorts", 1100L, 72L, "Main cut plus vertical repurposing")
            )
        ),
        UserProfile(
            id = "showcase_dev",
            uid = "showcase_dev",
            displayName = "Devansh Rao",
            handle = "dev_pods",
            role = "EDITOR",
            bio = "Multi-cam podcast clipping, crisp audio mastering, and viral split-screen Shorts with zero fluff.",
            niche = "Podcasts",
            avatarPreset = "studio",
            startingRateInr = 350L,
            deliveryHours = 18L,
            followersCount = 528L,
            followingCount = 63L,
            contactVerified = true,
            redTickPro = false,
            completedOrders = 53L,
            ratingTenths = 48L,
            packages = listOf(
                ServicePackage("3 Podcast Viral Clips", 350L, 18L, "Auto-framing + bold dynamic captions"),
                ServicePackage("10 Clips Monthly Drop", 1200L, 96L, "Full clip selection + mastered audio")
            )
        )
    )

    val reels: List<ReelPost> = listOf(
        ReelPost(
            id = "showcase_reel_1",
            authorId = "showcase_kabeer",
            authorName = "Kabeer Malhotra",
            authorHandle = "kabeer_cuts",
            authorRole = "EDITOR",
            authorRedTick = true,
            postType = "REEL_DEMO",
            title = "Free Fire Night-Arch Velocity Edit",
            caption = "120fps optical flow ramps paired with heavy bass risers and monochrome spotlight flashes.",
            niche = "Gaming/Free Fire",
            budgetInr = 300L,
            deliveryHours = 24L,
            thumbnailPreset = "cyber",
            mediaLabel = "0:28 • 1080×1920 • 60fps",
            likesCount = 412L
        ),
        ReelPost(
            id = "showcase_reel_2",
            authorId = "showcase_ananya",
            authorName = "Ananya Iyer",
            authorHandle = "ananya_grades",
            authorRole = "EDITOR",
            authorRedTick = true,
            postType = "REEL_DEMO",
            title = "S-Log3 Loft Camera → Noir Cinema Grade",
            caption = "Swipe the Before/After slider on my profile to inspect shadow roll-off and halation.",
            niche = "Reels/Shorts",
            budgetInr = 450L,
            deliveryHours = 24L,
            thumbnailPreset = "graded",
            mediaLabel = "0:19 • 4K LOG Grade",
            likesCount = 629L
        ),
        ReelPost(
            id = "showcase_reel_3",
            authorId = "showcase_rohan",
            authorName = "Rohan Kulkarni",
            authorHandle = "rohan_motion",
            authorRole = "BOTH",
            authorRedTick = true,
            postType = "HIRING_REQUEST",
            title = "Need Second Editor for 8 Tech Reels / Month",
            caption = "Looking for a fast Premiere or Resolve editor who loves clean monochrome motion graphics.",
            niche = "Motion Graphics",
            budgetInr = 2400L,
            deliveryHours = 48L,
            thumbnailPreset = "studio",
            mediaLabel = "OPEN BRIEF • ESCROW READY",
            likesCount = 148L
        ),
        ReelPost(
            id = "showcase_reel_4",
            authorId = "showcase_meera",
            authorName = "Meera Nair",
            authorHandle = "meera_vlogs",
            authorRole = "EDITOR",
            authorRedTick = false,
            postType = "REEL_DEMO",
            title = "Flat Daylight Raw Cut Study",
            caption = "Story-first rough cut pacing before audio mastering and final monochrome LUT.",
            niche = "Vlogs",
            budgetInr = 550L,
            deliveryHours = 36L,
            thumbnailPreset = "raw",
            mediaLabel = "0:42 • Story Cut",
            likesCount = 215L
        )
    )
}
