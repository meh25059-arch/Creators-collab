package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.CoCreateRepository
import com.example.data.signOutUser
import com.example.ui.components.CoCreateBottomBar
import com.example.ui.components.CoCreateTab
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatWorkspaceScreen
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.GuestCoCreateApp
import com.example.ui.screens.HomeFeedScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileDetailSheet
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.UploadScreen
import com.example.ui.theme.CoCreateTheme
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.PureWhite
import com.example.viewmodel.CoCreateViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK)
        )
        setContent {
            CoCreateTheme {
                CoCreateRoot()
            }
        }
    }
}

@Composable
private fun CoCreateRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isGuestMode by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) isGuestMode = false
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    when {
        user != null -> {
            key(user.uid) {
                AuthenticatedApp(
                    currentUserId = user.uid,
                    googleDisplayName = user.displayName.orEmpty()
                )
            }
        }
        isGuestMode -> {
            GuestCoCreateApp(onRequestSignIn = { isGuestMode = false })
        }
        else -> {
            AuthScreen(
                onAuthSuccess = {
                    isGuestMode = false
                    currentUser = Firebase.auth.currentUser
                },
                onBrowseAsGuest = { isGuestMode = true }
            )
        }
    }
}

@Composable
private fun AuthenticatedApp(
    currentUserId: String,
    googleDisplayName: String
) {
    val vm: CoCreateViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                CoCreateViewModel(CoCreateRepository(db), currentUserId)
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val profileState by vm.myProfile.collectAsStateWithLifecycle()
    val privateState by vm.privateInfo.collectAsStateWithLifecycle()
    val followingIds by vm.followingIds.collectAsStateWithLifecycle()
    val directoryUsers by vm.directoryUsers.collectAsStateWithLifecycle()
    val feedReels by vm.feedReels.collectAsStateWithLifecycle()
    val conversations by vm.conversations.collectAsStateWithLifecycle()
    val orders by vm.orders.collectAsStateWithLifecycle()
    val activeMessages by vm.activeMessages.collectAsStateWithLifecycle()
    val activeConvId by vm.activeConversationId.collectAsStateWithLifecycle()
    val walletTx by vm.walletTransactions.collectAsStateWithLifecycle()
    val filters by vm.filters.collectAsStateWithLifecycle()
    val selectedProfile by vm.selectedProfile.collectAsStateWithLifecycle()
    val likedReelIds by vm.likedReelIds.collectAsStateWithLifecycle()
    val snackbarMessage by vm.snackbarMessage.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.consumeSnackbar()
        }
    }

    when (val pState = profileState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize().background(MatteBlack),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = PureWhite)
            }
        }
        is UiState.Success -> {
            val myProfile = pState.data
            if (myProfile == null) {
                OnboardingScreen(
                    initialDisplayName = googleDisplayName,
                    isBusy = isBusy,
                    onComplete = { name, handle, role, niche, bio, phone, loc, rate ->
                        vm.createProfile(name, handle, role, niche, bio, phone, loc, rate)
                    }
                )
            } else {
                // Dedicated full-screen 1-on-1 Chat Workspace
                val activeConv = conversations.firstOrNull { it.id == activeConvId }
                if (activeConv != null) {
                    val privateInfo = (privateState as? UiState.Success)?.data
                    Box(modifier = Modifier.fillMaxSize()) {
                        ChatWorkspaceScreen(
                            currentUserId = currentUserId,
                            walletBalanceInr = privateInfo?.walletBalanceInr ?: 0L,
                            conversation = activeConv,
                            messages = activeMessages,
                            orders = orders,
                            onBack = { vm.setActiveConversation(null) },
                            onSendMessage = { type, text, sticker, preset, wm ->
                                vm.sendChatMessage(activeConv, type, text, sticker, preset, wm)
                            },
                            onTypingChange = { typing -> vm.updateTyping(activeConv, typing) },
                            onCreateOrder = { title, amt, done ->
                                vm.createEscrowOrder(activeConv, title, amt, done)
                            },
                            onAdvanceOrder = { order, next, note ->
                                vm.advanceOrderStatus(order, next, note)
                            },
                            onUnlockWatermark = { msgId ->
                                vm.unlockMessageWatermark(activeConv.id, msgId)
                            }
                        )
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .windowInsetsPadding(WindowInsets.statusBars)
                        )
                    }
                } else {
                    val navController = rememberNavController()
                    val backStack by navController.currentBackStackEntryAsState()
                    val currentRoute = backStack?.destination?.route ?: CoCreateTab.HOME.route
                    val unreadTotal = conversations.sumOf { it.unreadCountFor(currentUserId) }

                    Scaffold(
                        containerColor = MatteBlack,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        bottomBar = {
                            CoCreateBottomBar(
                                currentRoute = currentRoute,
                                unreadChatsCount = unreadTotal,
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
                        NavHost(
                            navController = navController,
                            startDestination = CoCreateTab.HOME.route,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MatteBlack)
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .padding(bottom = innerPadding.calculateBottomPadding())
                        ) {
                            composable(CoCreateTab.HOME.route) {
                                HomeFeedScreen(
                                    reels = feedReels,
                                    topEditors = directoryUsers.filter { it.uid != currentUserId },
                                    followingIds = followingIds,
                                    likedReelIds = likedReelIds,
                                    onToggleLike = { vm.toggleReelLike(it) },
                                    onOpenEditor = { vm.openProfileSheet(it) },
                                    onMessageAuthor = { author ->
                                        vm.startChatWith(author) { }
                                    },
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
                                    users = directoryUsers,
                                    currentUserId = currentUserId,
                                    filters = filters,
                                    followingIds = followingIds,
                                    onUpdateFilters = { vm.updateFilters(it) },
                                    onOpenProfile = { vm.openProfileSheet(it) }
                                )
                            }
                            composable(CoCreateTab.UPLOAD.route) {
                                UploadScreen(
                                    isBusy = isBusy,
                                    onPublish = { type, title, caption, niche, budget, hrs, preset, label ->
                                        vm.publishPost(type, title, caption, niche, budget, hrs, preset, label) {
                                            navController.navigate(CoCreateTab.HOME.route) {
                                                popUpTo(CoCreateTab.HOME.route) { inclusive = false }
                                                launchSingleTop = true
                                            }
                                        }
                                    }
                                )
                            }
                            composable(CoCreateTab.CHATS.route) {
                                ChatsScreen(
                                    currentUserId = currentUserId,
                                    conversations = conversations,
                                    orders = orders,
                                    suggestedEditors = directoryUsers,
                                    onOpenConversation = { conv -> vm.setActiveConversation(conv.id) },
                                    onStartChatWith = { peer -> vm.startChatWith(peer) { } }
                                )
                            }
                            composable(CoCreateTab.PROFILE.route) {
                                ProfileScreen(
                                    profile = myProfile,
                                    privateInfo = (privateState as? UiState.Success)?.data,
                                    transactions = walletTx,
                                    onUpdatePrivacy = { e, p, l -> vm.updatePrivacy(e, p, l) },
                                    onSaveContact = { phone, loc, upi -> vm.saveContactDetails(phone, loc, upi) },
                                    onToggleProFastTrack = { vm.toggleProFastTrack(it) },
                                    onAddPackage = { t, pr, h, d -> vm.addServicePackage(t, pr, h, d) },
                                    onDeposit = { amt, method -> vm.deposit(amt, method) },
                                    onWithdraw = { amt, method -> vm.withdraw(amt, method) },
                                    onSignOut = {
                                        signOutUser(credentialManager, scope)
                                    }
                                )
                            }
                        }
                    }

                    // Portfolio Detail Sheet (with Before/After slider, Rate Cards, Follow & Chat)
                    val sheetProfile = selectedProfile
                    if (sheetProfile != null) {
                        ProfileDetailSheet(
                            profile = sheetProfile,
                            isFollowing = sheetProfile.uid in followingIds,
                            onDismiss = { vm.openProfileSheet(null) },
                            onToggleFollow = { vm.toggleFollow(sheetProfile) },
                            onStartChat = {
                                vm.openProfileSheet(null)
                                vm.startChatWith(sheetProfile) { }
                            }
                        )
                    }
                }
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MatteBlack)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.foundation.layout.Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)
                ) {
                    androidx.compose.material3.Text(
                        text = "Unable to load profile",
                        style = androidx.compose.material3.MaterialTheme.typography.headlineMedium,
                        color = PureWhite
                    )
                    androidx.compose.material3.Text(
                        text = pState.message,
                        style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                        color = com.example.ui.theme.MutedSilver
                    )
                    androidx.compose.material3.Button(
                        onClick = { signOutUser(credentialManager, scope) },
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = PureWhite,
                            contentColor = MatteBlack
                        )
                    ) {
                        androidx.compose.material3.Text("Sign Out & Retry")
                    }
                }
            }
        }
    }
}
