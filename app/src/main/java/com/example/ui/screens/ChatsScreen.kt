package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Conversation
import com.example.data.EscrowOrder
import com.example.data.UserProfile
import com.example.ui.components.AvatarBadge
import com.example.ui.components.LiveNotificationDot
import com.example.ui.components.UsernameWithTick
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.PureWhite

@Composable
fun ChatsScreen(
    currentUserId: String,
    conversations: List<Conversation>,
    orders: List<EscrowOrder>,
    suggestedEditors: List<UserProfile>,
    onOpenConversation: (Conversation) -> Unit,
    onStartChatWith: (UserProfile) -> Unit
) {
    val activeOrdersCount = orders.count { it.status != "COMPLETED" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteBlack),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Chats & Orders", style = MaterialTheme.typography.headlineLarge, color = PureWhite)
                    if (activeOrdersCount > 0) {
                        Surface(
                            color = CharcoalSurface,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, PureWhite)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                LiveNotificationDot(size = 7.dp)
                                Text("$activeOrdersCount ACTIVE", style = MaterialTheme.typography.labelSmall, color = PureWhite)
                            }
                        }
                    }
                }
                Text(
                    "Direct messages, stickers, watermarked demos & escrow cards",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSilver
                )
            }
        }

        // Quick-start collaboration row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "START A COLLAB",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSilver,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(suggestedEditors.filter { it.uid != currentUserId }.take(6), key = { it.uid }) { peer ->
                        Column(
                            modifier = Modifier
                                .clickable { onStartChatWith(peer) }
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AvatarBadge(
                                name = peer.displayName,
                                preset = peer.avatarPreset,
                                size = 54.dp,
                                showRedRing = peer.isRedTickVerified
                            )
                            Text(
                                text = peer.displayName.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        if (conversations.isEmpty()) {
            item {
                Surface(
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = null,
                            tint = MutedSilver,
                            modifier = Modifier.size(32.dp)
                        )
                        Text("No messages yet", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        Text(
                            "Tap an editor above to share reference clips, send stickers, or start an escrow order.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSilver
                        )
                    }
                }
            }
        } else {
            items(conversations, key = { it.id }) { conv ->
                val unread = conv.unreadCountFor(currentUserId)
                val counterpartName = conv.counterpartName(currentUserId)
                val counterpartTick = conv.counterpartRedTick(currentUserId)
                val isTyping = conv.typingUserId.isNotBlank() && conv.typingUserId != currentUserId
                val convOrder = orders.firstOrNull { it.conversationId == conv.id && it.status != "COMPLETED" }

                Surface(
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, if (unread > 0L) PureWhite else HairlineBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .testTag("conversation_row_${conv.id}")
                        .clickable { onOpenConversation(conv) }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            AvatarBadge(
                                name = counterpartName,
                                preset = if (counterpartTick) "cyber" else "graded",
                                size = 48.dp,
                                showRedRing = counterpartTick
                            )
                            if (unread > 0L) {
                                LiveNotificationDot(size = 10.dp)
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UsernameWithTick(
                                    name = counterpartName,
                                    isRedTickVerified = counterpartTick,
                                    modifier = Modifier.weight(1f)
                                )
                                if (convOrder != null) {
                                    Surface(
                                        color = PureWhite,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = convOrder.status.replace('_', ' '),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MatteBlack,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (isTyping) "typing..." else conv.lastMessageText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isTyping || unread > 0L) PureWhite else MutedSilver,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
