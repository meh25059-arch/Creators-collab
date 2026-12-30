package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.Shield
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CREATOR_STICKERS
import com.example.data.ChatMessage
import com.example.data.Conversation
import com.example.data.EscrowOrder
import com.example.data.PLATFORM_COMMISSION_PERCENT
import com.example.data.calculatePlatformFee
import com.example.ui.components.AvatarBadge
import com.example.ui.components.PresetAsyncImage
import com.example.ui.components.StickerStampCard
import com.example.ui.components.UsernameWithTick
import com.example.ui.components.WatermarkPreviewOverlay
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CrimsonRedTick
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.PureWhite

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChatWorkspaceScreen(
    currentUserId: String,
    walletBalanceInr: Long,
    conversation: Conversation,
    messages: List<ChatMessage>,
    orders: List<EscrowOrder>,
    onBack: () -> Unit,
    onSendMessage: (messageType: String, text: String, stickerId: String, mediaPreset: String, watermarked: Boolean) -> Unit,
    onTypingChange: (Boolean) -> Unit,
    onCreateOrder: (packageTitle: String, amountInr: Long, onDone: () -> Unit) -> Unit,
    onAdvanceOrder: (order: EscrowOrder, newStatus: String, note: String) -> Unit,
    onUnlockWatermark: (messageId: String) -> Unit
) {
    BackHandler { onBack() }

    var inputText by remember { mutableStateOf("") }
    var showStickerTray by remember { mutableStateOf(false) }
    var showHireSheet by remember { mutableStateOf(false) }
    var revisionDialogOrder by remember { mutableStateOf<EscrowOrder?>(null) }

    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onSendMessage("IMAGE_REF", "Reference clip / photo shared for review", "", "raw", false)
        }
    }

    val counterpartName = conversation.counterpartName(currentUserId)
    val counterpartTick = conversation.counterpartRedTick(currentUserId)
    val peerIsTyping = conversation.typingUserId.isNotBlank() && conversation.typingUserId != currentUserId
    val ordersById = remember(orders) { orders.associateBy { it.id } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteBlack)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding()
    ) {
        // Header with In-Chat Hire Now Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = PureWhite)
            }
            AvatarBadge(name = counterpartName, preset = if (counterpartTick) "cyber" else "graded", size = 38.dp, showRedRing = counterpartTick)
            Column(modifier = Modifier.weight(1f)) {
                UsernameWithTick(name = counterpartName, isRedTickVerified = counterpartTick)
                Text(
                    text = if (peerIsTyping) "typing..." else "Escrow protected • Watermark on",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (peerIsTyping) PureWhite else MutedSilver
                )
            }
            Button(
                onClick = { showHireSheet = true },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = MatteBlack),
                contentPadding = PaddingValues(horizontal = 12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("chat_hire_now_button")
            ) {
                Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("Hire Now", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
        }
        HorizontalDivider(color = HairlineBorder)

        // Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            contentPadding = PaddingValues(vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Surface(
                        color = CharcoalSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Collaboration workspace ready", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text(
                                "Send a Reel Demo (auto-watermarked until payment release), attach reference photos, drop editing stickers, or tap Hire Now to lock funds in CoCreate Escrow.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSilver
                            )
                        }
                    }
                }
            }
            items(messages, key = { it.id }) { msg ->
                val isMine = msg.senderId == currentUserId
                val linkedOrder = if (msg.orderId.isNotBlank()) ordersById[msg.orderId] else null

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    when (msg.messageType) {
                        "STICKER" -> {
                            val sticker = CREATOR_STICKERS.firstOrNull { it.id == msg.stickerId }
                            Column(horizontalAlignment = if (isMine) Alignment.End else Alignment.Start) {
                                StickerStampCard(
                                    stickerId = msg.stickerId,
                                    label = sticker?.label ?: msg.text,
                                    shortCode = sticker?.shortCode ?: "EDIT"
                                )
                                ReadReceiptRow(isMine = isMine, readByPeer = msg.readByPeer)
                            }
                        }
                        "REEL_DEMO", "IMAGE_REF" -> {
                            val isDemo = msg.messageType == "REEL_DEMO"
                            Surface(
                                color = CharcoalSurface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, if (isMine) PureWhite else HairlineBorder),
                                modifier = Modifier.widthIn(max = 260.dp)
                            ) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(if (isDemo) 4f / 4.2f else 4f / 3f)
                                            .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                                    ) {
                                        PresetAsyncImage(
                                            preset = msg.mediaPreset.ifBlank { if (isDemo) "cyber" else "raw" },
                                            contentDescription = msg.text,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        WatermarkPreviewOverlay(visible = msg.watermarked)
                                    }
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = if (isDemo) "REEL DEMO" else "REFERENCE MEDIA",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MutedSilver
                                        )
                                        Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                                        if (msg.watermarked) {
                                            OutlinedButton(
                                                onClick = { onUnlockWatermark(msg.id) },
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, PureWhite),
                                                contentPadding = PaddingValues(horizontal = 10.dp),
                                                modifier = Modifier.height(48.dp).fillMaxWidth()
                                            ) {
                                                Icon(Icons.Outlined.LockOpen, contentDescription = null, tint = PureWhite, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Approve & Unlock", style = MaterialTheme.typography.labelLarge, color = PureWhite)
                                            }
                                        }
                                        ReadReceiptRow(isMine = isMine, readByPeer = msg.readByPeer)
                                    }
                                }
                            }
                        }
                        "ORDER_CARD" -> {
                            OrderStatusCard(
                                messageText = msg.text,
                                order = linkedOrder,
                                onAdvance = { next ->
                                    linkedOrder?.let { onAdvanceOrder(it, next, "") }
                                },
                                onRequestRevision = {
                                    revisionDialogOrder = linkedOrder
                                }
                            )
                        }
                        else -> {
                            Surface(
                                color = if (isMine) PureWhite else CharcoalSurface,
                                shape = RoundedCornerShape(16.dp),
                                border = if (isMine) null else BorderStroke(1.dp, HairlineBorder),
                                modifier = Modifier.widthIn(max = 280.dp)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)) {
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (isMine) MatteBlack else PureWhite
                                    )
                                    ReadReceiptRow(
                                        isMine = isMine,
                                        readByPeer = msg.readByPeer,
                                        darkBg = !isMine
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Custom Creator Stickers Tray
        AnimatedVisibility(visible = showStickerTray) {
            Surface(
                color = CharcoalSurface,
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, HairlineBorder)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text("CREATOR STICKERS", style = MaterialTheme.typography.labelMedium, color = MutedSilver)
                        Text(
                            "Send Reel Demo (Watermarked)",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite,
                            modifier = Modifier
                                .clickable {
                                    onSendMessage("REEL_DEMO", "Edited cut preview — watermark lifts on payment release", "", "cyber", true)
                                    showStickerTray = false
                                }
                                .padding(4.dp)
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CREATOR_STICKERS.forEach { sticker ->
                            StickerStampCard(
                                stickerId = sticker.id,
                                label = sticker.label,
                                shortCode = sticker.shortCode,
                                modifier = Modifier
                                    .testTag("sticker_${sticker.id}")
                                    .clickable {
                                        onSendMessage("STICKER", sticker.label, sticker.id, "", false)
                                        showStickerTray = false
                                    }
                            )
                        }
                    }
                }
            }
        }

        // Quick Composer Bar
        HorizontalDivider(color = HairlineBorder)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MatteBlack)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { showStickerTray = !showStickerTray },
                modifier = Modifier.testTag("chat_sticker_toggle")
            ) {
                Icon(Icons.Rounded.Mood, contentDescription = "Editing stickers", tint = if (showStickerTray) CrimsonRedTick else PureWhite)
            }
            IconButton(
                onClick = {
                    onSendMessage("REEL_DEMO", "Preview v1 • 9:16 velocity edit", "", "graded", true)
                },
                modifier = Modifier.testTag("chat_send_demo_button")
            ) {
                Icon(Icons.Rounded.MovieFilter, contentDescription = "Send watermarked reel demo", tint = PureWhite)
            }
            IconButton(
                onClick = {
                    mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                },
                modifier = Modifier.testTag("chat_attach_photo_button")
            ) {
                Icon(Icons.Outlined.Image, contentDescription = "Attach reference photo", tint = PureWhite)
            }

            OutlinedTextField(
                value = inputText,
                onValueChange = {
                    inputText = it.take(600)
                    onTypingChange(it.isNotEmpty())
                },
                placeholder = { Text("Message...", color = MutedSilver) },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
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
                    .weight(1f)
                    .testTag("chat_message_input")
            )

            IconButton(
                onClick = {
                    val trimmed = inputText.trim()
                    if (trimmed.isNotEmpty()) {
                        onSendMessage("TEXT", trimmed, "", "", false)
                        inputText = ""
                        onTypingChange(false)
                    }
                },
                modifier = Modifier.testTag("chat_send_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send message", tint = PureWhite)
            }
        }
    }

    // In-Chat Hire Now Escrow Sheet
    if (showHireSheet) {
        var pkgTitle by remember { mutableStateOf("1 Trending Reel Edit") }
        var amountText by remember { mutableStateOf("300") }
        val amount = amountText.toLongOrNull() ?: 0L
        val fee = calculatePlatformFee(amount)
        val net = (amount - fee).coerceAtLeast(0L)

        ModalBottomSheet(
            onDismissRequest = { showHireSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CharcoalSurface,
            contentColor = PureWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Start Escrow Order", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                Text(
                    "Funds stay locked in CoCreate Escrow until you approve the final unwatermarked cut. Wallet available: ₹$walletBalanceInr",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSilver
                )
                OutlinedTextField(
                    value = pkgTitle,
                    onValueChange = { pkgTitle = it.take(120) },
                    label = { Text("Package / Scope") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PureWhite,
                        unfocusedBorderColor = HairlineBorder,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite,
                        cursorColor = PureWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit).take(6) },
                    label = { Text("Project Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PureWhite,
                        unfocusedBorderColor = HairlineBorder,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite,
                        cursorColor = PureWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Surface(
                    color = MatteBlack,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                            Text("Escrow Deposit", style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                            Text("₹$amount", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                        }
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                            Text("Platform Commission ($PLATFORM_COMMISSION_PERCENT%)", style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                            Text("-₹$fee", style = MaterialTheme.typography.labelMedium, color = MutedSilver)
                        }
                        HorizontalDivider(color = HairlineBorder, modifier = Modifier.padding(vertical = 4.dp))
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                            Text("Editor Payout (on release)", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text("₹$net", style = MaterialTheme.typography.titleMedium, color = PureWhite, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Button(
                    onClick = {
                        onCreateOrder(pkgTitle, amount) { showHireSheet = false }
                    },
                    enabled = amount >= 50L && pkgTitle.trim().length >= 2 && walletBalanceInr >= amount,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = MatteBlack),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("confirm_escrow_order_button")
                ) {
                    Text(
                        text = if (walletBalanceInr < amount) "Top Up Wallet First" else "Lock ₹$amount in Escrow",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }

    // Revision Note Sheet
    val targetRev = revisionDialogOrder
    if (targetRev != null) {
        var note by remember { mutableStateOf("") }
        ModalBottomSheet(
            onDismissRequest = { revisionDialogOrder = null },
            containerColor = CharcoalSurface,
            contentColor = PureWhite
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Request Revision", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(240) },
                    label = { Text("Timestamps or tweak notes") },
                    minLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PureWhite,
                        unfocusedBorderColor = HairlineBorder,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onAdvanceOrder(targetRev, "REVISION_REQUESTED", note)
                        revisionDialogOrder = null
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = MatteBlack),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Send Revision Request", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ReadReceiptRow(isMine: Boolean, readByPeer: Boolean, darkBg: Boolean = true) {
    if (!isMine) return
    Row(
        modifier = Modifier.padding(top = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.DoneAll,
            contentDescription = if (readByPeer) "Read" else "Delivered",
            tint = if (readByPeer) CrimsonRedTick else if (darkBg) MutedSilver else MatteBlack.copy(alpha = 0.6f),
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = if (readByPeer) "Read" else "Sent",
            style = MaterialTheme.typography.labelSmall,
            color = if (darkBg) MutedSilver else MatteBlack.copy(alpha = 0.6f)
        )
    }
}

@Composable
private fun OrderStatusCard(
    messageText: String,
    order: EscrowOrder?,
    onAdvance: (String) -> Unit,
    onRequestRevision: () -> Unit
) {
    val stages = listOf("PENDING", "IN_PROGRESS", "REVISION_REQUESTED", "COMPLETED")
    val currentStatus = order?.status ?: "PENDING"
    val currentIdx = stages.indexOf(currentStatus).coerceAtLeast(0)

    Surface(
        color = CharcoalSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, if (currentStatus == "COMPLETED") PureWhite else HairlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                    Text("ESCROW ORDER CARD", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                }
                Surface(color = PureWhite, shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = currentStatus.replace('_', ' '),
                        style = MaterialTheme.typography.labelSmall,
                        color = MatteBlack,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(order?.packageTitle ?: messageText, style = MaterialTheme.typography.titleMedium, color = PureWhite)
            if (order != null) {
                Text(
                    "Escrow: ₹${order.amountInr} • Fee (8%): ₹${order.platformFeeInr} • Editor Net: ₹${order.editorPayoutInr}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSilver
                )
                if (order.revisionNote.isNotBlank()) {
                    Surface(color = GraphiteElevated, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Text("Revision: ${order.revisionNote}", style = MaterialTheme.typography.bodyMedium, color = PureWhite, modifier = Modifier.padding(8.dp))
                    }
                }
            }

            // Progress stepper bar
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                stages.forEachIndexed { idx, _ ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (idx <= currentIdx) PureWhite else HairlineBorder)
                    )
                }
            }

            if (order != null && currentStatus != "COMPLETED") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (currentStatus == "PENDING") {
                        OutlinedButton(
                            onClick = { onAdvance("IN_PROGRESS") },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, PureWhite),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Start Work", color = PureWhite, style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        OutlinedButton(
                            onClick = onRequestRevision,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Revision", color = PureWhite, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Button(
                        onClick = { onAdvance("COMPLETED") },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = MatteBlack),
                        modifier = Modifier.weight(1.2f).height(48.dp)
                    ) {
                        Text("Approve & Pay", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                }
            } else if (currentStatus == "COMPLETED") {
                Text(
                    "Funds released & watermark previews unlocked.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSilver
                )
            }
        }
    }
}
