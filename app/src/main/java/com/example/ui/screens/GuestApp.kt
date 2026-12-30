package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.ShowcaseDirectory
import com.example.data.UserProfile
import com.example.ui.components.CoCreateBottomBar
import com.example.ui.components.CoCreateTab
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.PureWhite
import com.example.viewmodel.DiscoverFilters
import kotlinx.coroutines.launch

/**
 * Local-only Guest Mode allowing anyone to explore CoCreate's Feed, Discovery filters,
 * Before/After slider, and Rate Cards without creating an account or making any
 * unauthenticated Firestore requests.
 */
@Composable
fun GuestCoCreateApp(
    onRequestSignIn: () -> Unit
) {
    BackHandler { onRequestSignIn() }

    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: CoCreateTab.HOME.route

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var filters by remember { mutableStateOf(DiscoverFilters()) }
    var likedReelIds by remember { mutableStateOf(setOf<String>()) }
    var selectedProfile by remember { mutableStateOf<UserProfile?>(null) }

    fun promptSignIn(reason: String) {
        scope.launch {
            snackbarHostState.showSnackbar("$reason — sign in with Google to continue.")
        }
    }

    Scaffold(
        containerColor = MatteBlack,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            CoCreateBottomBar(
                currentRoute = currentRoute,
                unreadChatsCount = 0L,
                onTabSelected = { tab ->
                    navController.navigate(tab.route) {
                        popUpTo(CoCreateTab.HOME.route) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MatteBlack)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            // Subtle monochrome guest banner with instant sign-in
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CharcoalSurface)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "GUEST PREVIEW MODE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSilver
                )
                Surface(
                    color = PureWhite,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(32.dp)
                        .testTag("guest_banner_sign_in")
                        .clickable { onRequestSignIn() }
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Text(
                            text = "Sign In",
                            style = MaterialTheme.typography.labelSmall,
                            color = MatteBlack,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            HorizontalDivider(color = HairlineBorder)

            NavHost(
                navController = navController,
                startDestination = CoCreateTab.HOME.route,
                modifier = Modifier.weight(1f)
            ) {
                composable(CoCreateTab.HOME.route) {
                    HomeFeedScreen(
                        reels = ShowcaseDirectory.reels,
                        topEditors = ShowcaseDirectory.editors,
                        followingIds = emptySet(),
                        likedReelIds = likedReelIds,
                        onToggleLike = { reel ->
                            likedReelIds = if (reel.id in likedReelIds) likedReelIds - reel.id else likedReelIds + reel.id
                        },
                        onOpenEditor = { selectedProfile = it },
                        onMessageAuthor = { promptSignIn("Chat & hire requires an account") },
                        onNavigateDiscover = {
                            navController.navigate(CoCreateTab.DISCOVER.route) {
                                popUpTo(CoCreateTab.HOME.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
                composable(CoCreateTab.DISCOVER.route) {
                    DiscoverScreen(
                        users = ShowcaseDirectory.editors,
                        currentUserId = "",
                        filters = filters,
                        followingIds = emptySet(),
                        onUpdateFilters = { transform -> filters = transform(filters) },
                        onOpenProfile = { selectedProfile = it }
                    )
                }
                composable(CoCreateTab.UPLOAD.route) {
                    GuestSignInPrompt(
                        title = "Post Reel Demos & Hiring Briefs",
                        subtitle = "Sign in with Google to upload your portfolio reels or post funded hiring requests.",
                        onSignIn = onRequestSignIn
                    )
                }
                composable(CoCreateTab.CHATS.route) {
                    GuestSignInPrompt(
                        title = "1-on-1 Chat, Stickers & Escrow",
                        subtitle = "Sign in with Google to message editors, send watermarked demos, and lock escrow payments.",
                        onSignIn = onRequestSignIn
                    )
                }
                composable(CoCreateTab.PROFILE.route) {
                    GuestSignInPrompt(
                        title = "Your Studio Profile & Wallet",
                        subtitle = "Sign in with Google to track your 500-follower Red Tick milestone, privacy toggles, and UPI wallet.",
                        onSignIn = onRequestSignIn
                    )
                }
            }
        }
    }

    val sheetProfile = selectedProfile
    if (sheetProfile != null) {
        ProfileDetailSheet(
            profile = sheetProfile,
            isFollowing = false,
            onDismiss = { selectedProfile = null },
            onToggleFollow = {
                selectedProfile = null
                promptSignIn("Following editors requires an account")
            },
            onStartChat = {
                selectedProfile = null
                promptSignIn("Chat & hire requires an account")
            }
        )
    }
}

@Composable
private fun GuestSignInPrompt(
    title: String,
    subtitle: String,
    onSignIn: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteBlack)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = CharcoalSurface,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(MatteBlack, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = PureWhite, modifier = Modifier.size(24.dp))
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = PureWhite,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSilver,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onSignIn,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = MatteBlack),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("guest_prompt_sign_in_button")
                ) {
                    Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Continue with Google", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
