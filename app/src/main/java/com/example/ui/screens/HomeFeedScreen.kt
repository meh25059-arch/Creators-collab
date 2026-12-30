package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ReelPost
import com.example.data.UserProfile
import com.example.ui.components.AvatarBadge
import com.example.ui.components.CoCreateWordmark
import com.example.ui.components.GlowingRedTick
import com.example.ui.components.PresetAsyncImage
import com.example.ui.components.RolePill
import com.example.ui.components.UsernameWithTick
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CrimsonRedTick
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.PureWhite

@Composable
fun HomeFeedScreen(
    reels: List<ReelPost>,
    topEditors: List<UserProfile>,
    followingIds: Set<String>,
    likedReelIds: Set<String>,
    onToggleLike: (ReelPost) -> Unit,
    onOpenEditor: (UserProfile) -> Unit,
    onMessageAuthor: (UserProfile) -> Unit,
    onNavigateDiscover: () -> Unit
) {
    var filterTab by remember { mutableStateOf("ALL") }
    val filteredReels = remember(reels, filterTab) {
        when (filterTab) {
            "REELS" -> reels.filter { it.postType == "REEL_DEMO" }
            "HIRING" -> reels.filter { it.postType == "HIRING_REQUEST" }
            else -> reels
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteBlack),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Minimalist Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoCreateWordmark()
                Surface(
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier
                        .height(48.dp)
                        .clickable { onNavigateDiscover() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GlowingRedTick(size = 12.dp)
                        Text(
                            text = "Explore Editors",
                            style = MaterialTheme.typography.labelLarge,
                            color = PureWhite
                        )
                    }
                }
            }
        }

        // Top Red Tick Editors Horizontal Rail
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "TOP VERIFIED EDITORS",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSilver,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(topEditors.take(8), key = { it.uid }) { editor ->
                        Surface(
                            color = CharcoalSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier
                                .width(156.dp)
                                .clickable { onOpenEditor(editor) }
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AvatarBadge(
                                        name = editor.displayName,
                                        preset = editor.avatarPreset,
                                        size = 38.dp,
                                        showRedRing = editor.isRedTickVerified
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "₹${editor.startingRateInr}+",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = PureWhite,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${editor.deliveryHours}h avg",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MutedSilver
                                        )
                                    }
                                }
                                UsernameWithTick(
                                    name = editor.displayName.substringBefore(" "),
                                    isRedTickVerified = editor.isRedTickVerified
                                )
                                Text(
                                    text = editor.niche,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSilver,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Feed Segment Filter
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("ALL" to "All Drops", "REELS" to "Reel Demos", "HIRING" to "Hiring Briefs").forEach { (key, label) ->
                    val selected = filterTab == key
                    Surface(
                        color = if (selected) PureWhite else CharcoalSurface,
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, if (selected) PureWhite else HairlineBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("feed_tab_${key.lowercase()}")
                            .clickable { filterTab = key }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MatteBlack else PureWhite
                            )
                        }
                    }
                }
            }
        }

        // Vertical Reel Showcase Cards
        items(filteredReels, key = { it.id }) { reel ->
            val liked = reel.id in likedReelIds
            val authorProfile = topEditors.firstOrNull { it.uid == reel.authorId }
                ?: UserProfile(
                    id = reel.authorId,
                    uid = reel.authorId,
                    displayName = reel.authorName,
                    handle = reel.authorHandle,
                    role = reel.authorRole,
                    niche = reel.niche,
                    avatarPreset = reel.thumbnailPreset,
                    startingRateInr = reel.budgetInr,
                    deliveryHours = reel.deliveryHours,
                    contactVerified = reel.authorRedTick,
                    redTickPro = reel.authorRedTick
                )

            ReelFeedCard(
                reel = reel,
                liked = liked,
                isFollowing = reel.authorId in followingIds,
                onToggleLike = { onToggleLike(reel) },
                onOpenAuthor = { onOpenEditor(authorProfile) },
                onMessageAuthor = { onMessageAuthor(authorProfile) },
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }
    }
}

@Composable
private fun ReelFeedCard(
    reel: ReelPost,
    liked: Boolean,
    isFollowing: Boolean,
    onToggleLike: () -> Unit,
    onOpenAuthor: () -> Unit,
    onMessageAuthor: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isHiring = reel.postType == "HIRING_REQUEST"
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = CharcoalSurface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Author Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenAuthor() }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AvatarBadge(
                    name = reel.authorName,
                    preset = reel.thumbnailPreset,
                    size = 40.dp,
                    showRedRing = reel.authorRedTick
                )
                Column(modifier = Modifier.weight(1f)) {
                    UsernameWithTick(
                        name = reel.authorName,
                        isRedTickVerified = reel.authorRedTick
                    )
                    Text(
                        text = "@${reel.authorHandle} • ${reel.niche}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSilver,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isFollowing) {
                    Surface(
                        color = GraphiteElevated,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, HairlineBorder)
                    ) {
                        Text(
                            text = "FOLLOWING",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSilver,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                } else {
                    RolePill(role = reel.authorRole)
                }
            }

            // Reel / Brief Artwork Frame
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(if (isHiring) 16f / 9f else 4f / 4.2f)
                    .background(MatteBlack)
                    .clickable { onOpenAuthor() }
            ) {
                PresetAsyncImage(
                    preset = reel.thumbnailPreset,
                    contentDescription = reel.title,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, MatteBlack.copy(alpha = 0.88f)),
                                startY = 140f
                            )
                        )
                )
                Surface(
                    color = if (isHiring) PureWhite else MatteBlack.copy(alpha = 0.80f),
                    shape = RoundedCornerShape(8.dp),
                    border = if (isHiring) null else BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isHiring) Icons.Rounded.WorkOutline else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = if (isHiring) MatteBlack else PureWhite,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (isHiring) "HIRING BRIEF" else "REEL DEMO",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isHiring) MatteBlack else PureWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (!isHiring) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MatteBlack.copy(alpha = 0.65f))
                            .border(1.5.dp, PureWhite, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Inspect reel demo",
                            tint = PureWhite,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                // Bottom Overlay Title & Spec
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (reel.mediaLabel.isNotBlank()) {
                        Text(
                            text = reel.mediaLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSilver
                        )
                    }
                    Text(
                        text = reel.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = PureWhite,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Caption + Spec Bar
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (reel.caption.isNotBlank()) {
                    Text(
                        text = reel.caption,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSilver,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onToggleLike,
                                modifier = Modifier.testTag("like_reel_${reel.id}")
                            ) {
                                Icon(
                                    imageVector = if (liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = "Like reel",
                                    tint = if (liked) CrimsonRedTick else PureWhite,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Text(
                                text = "${reel.likesCount + if (liked) 1L else 0L}",
                                style = MaterialTheme.typography.labelMedium,
                                color = PureWhite
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MutedSilver,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${reel.deliveryHours}h • ₹${reel.budgetInr}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MutedSilver
                            )
                        }
                    }

                    Button(
                        onClick = onMessageAuthor,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PureWhite,
                            contentColor = MatteBlack
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("hire_reel_${reel.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isHiring) "Apply" else "Chat & Hire",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}
