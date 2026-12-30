package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ALL_NICHES
import com.example.data.UserProfile
import com.example.ui.components.AvatarBadge
import com.example.ui.components.BeforeAfterSlider
import com.example.ui.components.GlowingRedTick
import com.example.ui.components.RolePill
import com.example.ui.components.UsernameWithTick
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CrimsonRedTick
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.PureWhite
import com.example.viewmodel.DiscoverFilters

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DiscoverScreen(
    users: List<UserProfile>,
    currentUserId: String,
    filters: DiscoverFilters,
    followingIds: Set<String>,
    onUpdateFilters: ((DiscoverFilters) -> DiscoverFilters) -> Unit,
    onOpenProfile: (UserProfile) -> Unit
) {
    var showFilterSheet by remember { mutableStateOf(false) }

    val filteredEditors = remember(users, filters, currentUserId) {
        users.filter { u ->
            u.uid != currentUserId &&
                (filters.niche == "All" || u.niche.equals(filters.niche, ignoreCase = true)) &&
                u.startingRateInr <= filters.maxBudgetInr &&
                u.deliveryHours <= filters.maxDeliveryHours &&
                (!filters.redTickOnly || u.isRedTickVerified) &&
                (filters.query.isBlank() ||
                    u.displayName.contains(filters.query, ignoreCase = true) ||
                    u.handle.contains(filters.query, ignoreCase = true) ||
                    u.niche.contains(filters.query, ignoreCase = true) ||
                    u.bio.contains(filters.query, ignoreCase = true))
        }.sortedByDescending { if (it.isRedTickVerified) 1_000_000L + it.followersCount else it.followersCount }
    }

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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Discover & Hire",
                            style = MaterialTheme.typography.headlineLarge,
                            color = PureWhite
                        )
                        Text(
                            text = "Filter editors by niche, rate card, speed & Red Tick",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSilver
                        )
                    }
                    Surface(
                        color = if (filters.redTickOnly || filters.maxBudgetInr < 5000L) PureWhite else CharcoalSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("discover_filter_button")
                            .clickable { showFilterSheet = true }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.FilterList,
                                contentDescription = "Filter editors",
                                tint = if (filters.redTickOnly || filters.maxBudgetInr < 5000L) MatteBlack else PureWhite
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = filters.query,
                    onValueChange = { q -> onUpdateFilters { it.copy(query = q) } },
                    placeholder = { Text("Search editors, niches, styles...", color = MutedSilver) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = MutedSilver) },
                    trailingIcon = {
                        if (filters.query.isNotEmpty()) {
                            IconButton(onClick = { onUpdateFilters { it.copy(query = "") } }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = PureWhite)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PureWhite,
                        unfocusedBorderColor = HairlineBorder,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite,
                        focusedContainerColor = CharcoalSurface,
                        unfocusedContainerColor = CharcoalSurface,
                        cursorColor = PureWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("discover_search_input")
                )
            }
        }

        // Niche chips
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(ALL_NICHES) { niche ->
                    val selected = filters.niche == niche
                    Surface(
                        color = if (selected) PureWhite else CharcoalSurface,
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, if (selected) PureWhite else HairlineBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .clickable { onUpdateFilters { it.copy(niche = niche) } }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = niche,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MatteBlack else PureWhite
                            )
                        }
                    }
                }
            }
        }

        // Red Tick Quick Toggle Strip
        item {
            Surface(
                color = CharcoalSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clickable { onUpdateFilters { it.copy(redTickOnly = !it.redTickOnly) } }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlowingRedTick(size = 16.dp)
                        Column {
                            Text(
                                text = "Red Tick Verified Only",
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite
                            )
                            Text(
                                text = "500+ followers & verified contact or Pro",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSilver
                            )
                        }
                    }
                    Switch(
                        checked = filters.redTickOnly,
                        onCheckedChange = { checked -> onUpdateFilters { it.copy(redTickOnly = checked) } },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = PureWhite,
                            checkedTrackColor = CrimsonRedTick,
                            uncheckedThumbColor = MutedSilver,
                            uncheckedTrackColor = MatteBlack,
                            uncheckedBorderColor = HairlineBorder
                        )
                    )
                }
            }
        }

        if (filteredEditors.isEmpty()) {
            item {
                Surface(
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("No editors match your filters", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        Text("Try clearing your search or raising the budget ceiling.", style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                    }
                }
            }
        } else {
            items(filteredEditors, key = { it.uid }) { editor ->
                EditorDiscoveryCard(
                    editor = editor,
                    isFollowing = editor.uid in followingIds,
                    onClick = { onOpenProfile(editor) },
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }
    }

    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CharcoalSurface,
            contentColor = PureWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Text("Refine Discovery", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                Column {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text("Max Starting Rate", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        Text("₹${filters.maxBudgetInr}", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                    }
                    Slider(
                        value = filters.maxBudgetInr.toFloat(),
                        onValueChange = { v -> onUpdateFilters { it.copy(maxBudgetInr = v.toLong()) } },
                        valueRange = 200f..5000f,
                        colors = SliderDefaults.colors(
                            thumbColor = PureWhite,
                            activeTrackColor = PureWhite,
                            inactiveTrackColor = HairlineBorder
                        )
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Delivery Speed", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(24L to "24h Express", 48L to "Within 48h", 168L to "Any Speed").forEach { (hrs, label) ->
                            val selected = filters.maxDeliveryHours == hrs
                            Surface(
                                color = if (selected) PureWhite else GraphiteElevated,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (selected) PureWhite else HairlineBorder),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clickable { onUpdateFilters { it.copy(maxDeliveryHours = hrs) } }
                            ) {
                                Box(Modifier.padding(horizontal = 14.dp), Alignment.Center) {
                                    Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) MatteBlack else PureWhite)
                                }
                            }
                        }
                    }
                }
                Button(
                    onClick = { showFilterSheet = false },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = MatteBlack),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Apply Filters", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun EditorDiscoveryCard(
    editor: UserProfile,
    isFollowing: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("editor_card_${editor.uid}")
            .clickable { onClick() },
        color = CharcoalSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AvatarBadge(
                    name = editor.displayName,
                    preset = editor.avatarPreset,
                    size = 52.dp,
                    showRedRing = editor.isRedTickVerified
                )
                Column(modifier = Modifier.weight(1f)) {
                    UsernameWithTick(
                        name = editor.displayName,
                        isRedTickVerified = editor.isRedTickVerified
                    )
                    Text(
                        text = "@${editor.handle} • ${editor.niche}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSilver
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        RolePill(editor.role)
                        if (isFollowing) {
                            Text("FOLLOWING", style = MaterialTheme.typography.labelSmall, color = PureWhite)
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("₹${editor.startingRateInr}", style = MaterialTheme.typography.titleLarge, color = PureWhite, fontWeight = FontWeight.Bold)
                    Text("starting", style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                }
            }

            if (editor.bio.isNotBlank()) {
                Text(
                    text = editor.bio,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSilver,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = PureWhite, modifier = Modifier.size(14.dp))
                        Text(editor.ratingFormatted, style = MaterialTheme.typography.labelMedium, color = PureWhite)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MutedSilver, modifier = Modifier.size(14.dp))
                        Text("${editor.deliveryHours}h", style = MaterialTheme.typography.labelMedium, color = MutedSilver)
                    }
                    Text("${editor.followersCount} followers", style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                }
                Text("View Portfolio →", style = MaterialTheme.typography.labelLarge, color = PureWhite)
            }
        }
    }
}

/**
 * Full-detail Editor/Creator Portfolio Sheet with interactive Before vs. After Slider,
 * Rate Cards & Packages, Real-time Follow Toggle, and Chat/Hire trigger.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileDetailSheet(
    profile: UserProfile,
    isFollowing: Boolean,
    onDismiss: () -> Unit,
    onToggleFollow: () -> Unit,
    onStartChat: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MatteBlack,
        contentColor = PureWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AvatarBadge(
                    name = profile.displayName,
                    preset = profile.avatarPreset,
                    size = 64.dp,
                    showRedRing = profile.isRedTickVerified
                )
                Column(modifier = Modifier.weight(1f)) {
                    UsernameWithTick(
                        name = profile.displayName,
                        isRedTickVerified = profile.isRedTickVerified
                    )
                    Text("@${profile.handle} • ${profile.niche}", style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RolePill(profile.role)
                        if (profile.isRedTickVerified) {
                            Text("RED TICK", style = MaterialTheme.typography.labelSmall, color = CrimsonRedTick, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Stats
            Surface(
                color = CharcoalSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatColumn(value = "${profile.followersCount}", label = "Followers")
                    StatColumn(value = "${profile.followingCount}", label = "Following")
                    StatColumn(value = "${profile.completedOrders}", label = "Orders")
                    StatColumn(value = profile.ratingFormatted, label = "Rating")
                }
            }

            if (profile.bio.isNotBlank()) {
                Text(profile.bio, style = MaterialTheme.typography.bodyLarge, color = PureWhite)
            }

            // Privacy-respecting public contact info
            if (profile.showEmailPublic && profile.publicEmail.isNotBlank() ||
                profile.showPhonePublic && profile.publicPhone.isNotBlank() ||
                profile.showLocationPublic && profile.publicLocation.isNotBlank()
            ) {
                Surface(
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("PUBLIC CONTACT", style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                        if (profile.showEmailPublic && profile.publicEmail.isNotBlank()) {
                            Text(profile.publicEmail, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                        }
                        if (profile.showPhonePublic && profile.publicPhone.isNotBlank()) {
                            Text(profile.publicPhone, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                        }
                        if (profile.showLocationPublic && profile.publicLocation.isNotBlank()) {
                            Text(profile.publicLocation, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                        }
                    }
                }
            }

            // Interactive Before vs After Comparison Slider
            BeforeAfterSlider(preset = if (profile.avatarPreset == "cyber") "cyber" else "graded")

            // Rate Cards & Service Packages
            if (profile.packages.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("RATE CARDS & PACKAGES", style = MaterialTheme.typography.labelMedium, color = MutedSilver)
                    profile.packages.forEach { pkg ->
                        Surface(
                            color = CharcoalSurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(pkg.title, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                    if (pkg.description.isNotBlank()) {
                                        Text(pkg.description, style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                                    }
                                    Text("${pkg.deliveryHours}h Delivery • Escrow Protected", style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text("₹${pkg.priceInr}", style = MaterialTheme.typography.titleLarge, color = PureWhite, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = HairlineBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onToggleFollow,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, PureWhite),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("sheet_follow_button")
                ) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isFollowing) "Following" else "Follow", color = PureWhite)
                }
                Button(
                    onClick = onStartChat,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = MatteBlack),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(50.dp)
                        .testTag("sheet_chat_hire_button")
                ) {
                    Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Message & Hire", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun StatColumn(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = PureWhite, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MutedSilver)
    }
}
