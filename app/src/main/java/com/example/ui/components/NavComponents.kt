package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.PureWhite

enum class CoCreateTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    HOME("home", "Feed", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    DISCOVER("discover", "Hire", Icons.Filled.Search, Icons.Outlined.Search, "nav_discover"),
    UPLOAD("upload", "Post", Icons.Filled.Add, Icons.Filled.Add, "nav_upload"),
    CHATS("chats", "Chats", Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_chats"),
    PROFILE("profile", "Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
}

@Composable
fun CoCreateBottomBar(
    currentRoute: String,
    unreadChatsCount: Long,
    onTabSelected: (CoCreateTab) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MatteBlack)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        HorizontalDivider(color = HairlineBorder, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CoCreateTab.entries.forEach { tab ->
                val selected = currentRoute == tab.route
                if (tab == CoCreateTab.UPLOAD) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .testTag(tab.tag)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) PureWhite else MatteBlack)
                            .border(1.5.dp, PureWhite, RoundedCornerShape(14.dp))
                            .clickable { onTabSelected(tab) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Post Reel Demo or Hiring Request",
                            tint = if (selected) MatteBlack else PureWhite,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .height(48.dp)
                            .weight(1f)
                            .testTag(tab.tag)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onTabSelected(tab) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                tint = if (selected) PureWhite else MutedSilver,
                                modifier = Modifier.size(22.dp)
                            )
                            if (tab == CoCreateTab.CHATS && unreadChatsCount > 0L) {
                                LiveNotificationDot(size = 8.dp)
                            }
                        }
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) PureWhite else MutedSilver,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
        }
    }
}
