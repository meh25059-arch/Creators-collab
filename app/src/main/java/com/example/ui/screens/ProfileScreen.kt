package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.data.PrivateContactInfo
import com.example.data.RED_TICK_FOLLOWER_THRESHOLD
import com.example.data.UserProfile
import com.example.data.WalletTransaction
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    profile: UserProfile,
    privateInfo: PrivateContactInfo?,
    transactions: List<WalletTransaction>,
    onUpdatePrivacy: (emailPublic: Boolean, phonePublic: Boolean, locationPublic: Boolean) -> Unit,
    onSaveContact: (phone: String, location: String, upiId: String) -> Unit,
    onToggleProFastTrack: (Boolean) -> Unit,
    onAddPackage: (title: String, priceInr: Long, deliveryHours: Long, description: String) -> Unit,
    onDeposit: (Long, String) -> Unit,
    onWithdraw: (Long, String) -> Unit,
    onSignOut: () -> Unit
) {
    var showWalletSheet by remember { mutableStateOf<String?>(null) } // "DEPOSIT" or "WITHDRAW"
    var showPackageSheet by remember { mutableStateOf(false) }
    var editPhone by remember(privateInfo?.phone) { mutableStateOf(privateInfo?.phone.orEmpty()) }
    var editLocation by remember(privateInfo?.exactLocation) { mutableStateOf(privateInfo?.exactLocation.orEmpty()) }
    var editUpi by remember(privateInfo?.upiId) { mutableStateOf(privateInfo?.upiId.orEmpty()) }

    val progress = (profile.followersCount.toFloat() / RED_TICK_FOLLOWER_THRESHOLD.toFloat()).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteBlack),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Profile Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    AvatarBadge(
                        name = profile.displayName,
                        preset = profile.avatarPreset,
                        size = 64.dp,
                        showRedRing = profile.isRedTickVerified
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        UsernameWithTick(
                            name = profile.displayName,
                            isRedTickVerified = profile.isRedTickVerified
                        )
                        Text("@${profile.handle} • ${profile.niche}", style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                        RolePill(profile.role)
                    }
                }
                IconButton(onClick = onSignOut, modifier = Modifier.testTag("sign_out_button")) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Sign out", tint = PureWhite)
                }
            }
        }

        // Followers / Following Stats
        item {
            Surface(
                color = CharcoalSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatColumn("${profile.followersCount}", "Followers")
                    StatColumn("${profile.followingCount}", "Following")
                    StatColumn("${profile.completedOrders}", "Orders")
                    StatColumn(if (profile.isRedTickVerified) "ON" else "OFF", "Red Tick")
                }
            }
        }

        // Automated 500-Follower Red Tick Milestone Card
        item {
            Surface(
                color = CharcoalSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, if (profile.isRedTickVerified) CrimsonRedTick else HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlowingRedTick(size = 18.dp)
                            Text("Red Tick Verification", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        }
                        Text(
                            text = if (profile.isRedTickVerified) "ACTIVE" else "${profile.followersCount}/500",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (profile.isRedTickVerified) CrimsonRedTick else MutedSilver,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { if (profile.isRedTickVerified) 1f else progress },
                        color = CrimsonRedTick,
                        trackColor = GraphiteElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                    Text(
                        text = "Automatically unlocks at 500+ followers with verified email/phone. Optional Pro Fast-Track grants early badge visibility.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSilver
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Pro Fast-Track Tier", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text("₹199/mo • Early Red Tick visibility", style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                        }
                        Switch(
                            checked = profile.redTickPro,
                            onCheckedChange = onToggleProFastTrack,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PureWhite,
                                checkedTrackColor = CrimsonRedTick,
                                uncheckedThumbColor = MutedSilver,
                                uncheckedTrackColor = MatteBlack,
                                uncheckedBorderColor = HairlineBorder
                            ),
                            modifier = Modifier.testTag("pro_fast_track_switch")
                        )
                    }
                }
            }
        }

        // Escrow Wallet Card
        item {
            Surface(
                color = CharcoalSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = PureWhite, modifier = Modifier.size(20.dp))
                        Text("ESCROW WALLET (8% FEE)", style = MaterialTheme.typography.labelMedium, color = MutedSilver)
                    }
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Column {
                            Text("Withdrawable Balance", style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                            Text("₹${privateInfo?.walletBalanceInr ?: 0L}", style = MaterialTheme.typography.headlineLarge, color = PureWhite)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Locked in Escrow", style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                            Text("₹${privateInfo?.escrowLockedInr ?: 0L}", style = MaterialTheme.typography.titleLarge, color = MutedSilver)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { showWalletSheet = "DEPOSIT" },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = MatteBlack),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("wallet_deposit_button")
                        ) {
                            Text("Deposit", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { showWalletSheet = "WITHDRAW" },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, PureWhite),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("wallet_withdraw_button")
                        ) {
                            Text("Withdraw UPI", color = PureWhite)
                        }
                    }
                }
            }
        }

        // Before vs After Portfolio Preview
        item {
            BeforeAfterSlider(preset = if (profile.avatarPreset == "cyber") "cyber" else "graded")
        }

        // Rate Cards & Packages
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text("MY RATE CARDS", style = MaterialTheme.typography.labelMedium, color = MutedSilver)
                    OutlinedButton(
                        onClick = { showPackageSheet = true },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.height(48.dp).testTag("add_package_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add", color = PureWhite)
                    }
                }
                if (profile.packages.isEmpty()) {
                    Text("No service packages added yet.", style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                } else {
                    profile.packages.forEach { pkg ->
                        Surface(
                            color = CharcoalSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(pkg.title, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                    Text("${pkg.deliveryHours}h • ${pkg.description}", style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                                }
                                Text("₹${pkg.priceInr}", style = MaterialTheme.typography.titleLarge, color = PureWhite, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Privacy Controls (strictly private by default)
        item {
            Surface(
                color = CharcoalSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                        Text("PRIVACY CONTROLS", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                    }
                    Text(
                        "Personal contact details stay strictly private unless you flip a toggle public.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSilver
                    )
                    PrivacySwitchRow(
                        label = "Show Email Publicly",
                        subtitle = privateInfo?.email?.ifBlank { "Not set" } ?: "Private",
                        checked = profile.showEmailPublic,
                        onChange = { onUpdatePrivacy(it, profile.showPhonePublic, profile.showLocationPublic) }
                    )
                    PrivacySwitchRow(
                        label = "Show Phone Publicly",
                        subtitle = privateInfo?.phone?.ifBlank { "Not set" } ?: "Private",
                        checked = profile.showPhonePublic,
                        onChange = { onUpdatePrivacy(profile.showEmailPublic, it, profile.showLocationPublic) }
                    )
                    PrivacySwitchRow(
                        label = "Show Exact Location Publicly",
                        subtitle = privateInfo?.exactLocation?.ifBlank { "Not set" } ?: "Private",
                        checked = profile.showLocationPublic,
                        onChange = { onUpdatePrivacy(profile.showEmailPublic, profile.showPhonePublic, it) }
                    )

                    HorizontalDivider(color = HairlineBorder, modifier = Modifier.padding(vertical = 4.dp))
                    OutlinedTextField(
                        value = editPhone,
                        onValueChange = { editPhone = it.take(24) },
                        label = { Text("Private Phone") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PureWhite,
                            unfocusedBorderColor = HairlineBorder,
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editLocation,
                        onValueChange = { editLocation = it.take(120) },
                        label = { Text("Private Exact Location") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PureWhite,
                            unfocusedBorderColor = HairlineBorder,
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editUpi,
                        onValueChange = { editUpi = it.take(80) },
                        label = { Text("Payout UPI ID (for withdrawals)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PureWhite,
                            unfocusedBorderColor = HairlineBorder,
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onSaveContact(editPhone, editLocation, editUpi) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = MatteBlack),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Save Private Details", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Recent Wallet Ledger
        if (transactions.isNotEmpty()) {
            item {
                Text("ESCROW LEDGER", style = MaterialTheme.typography.labelMedium, color = MutedSilver)
            }
            items(transactions.take(8), key = { it.id }) { tx ->
                val isPositive = tx.txType == "DEPOSIT" || tx.txType == "PAYOUT_RELEASE"
                Surface(
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(tx.title, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text("${tx.method} • ${tx.txType.replace('_', ' ')}", style = MaterialTheme.typography.labelSmall, color = MutedSilver)
                        }
                        Text(
                            text = "${if (isPositive) "+" else "-"}₹${tx.amountInr}",
                            style = MaterialTheme.typography.labelMedium,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }

    // Wallet Deposit / Withdraw Sheet
    if (showWalletSheet != null) {
        val isDeposit = showWalletSheet == "DEPOSIT"
        var amtText by remember { mutableStateOf("500") }
        var method by remember { mutableStateOf("UPI") }
        ModalBottomSheet(
            onDismissRequest = { showWalletSheet = null },
            containerColor = CharcoalSurface,
            contentColor = PureWhite
        ) {
            Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(if (isDeposit) "Deposit to Escrow Wallet" else "Withdraw Balance", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                OutlinedTextField(
                    value = amtText,
                    onValueChange = { amtText = it.filter(Char::isDigit).take(6) },
                    label = { Text("Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PureWhite,
                        unfocusedBorderColor = HairlineBorder,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("UPI", "Bank").forEach { m ->
                        val sel = method == m
                        Surface(
                            color = if (sel) PureWhite else GraphiteElevated,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                TextButtonLabel(m, sel) { method = m }
                            }
                        }
                    }
                }
                Button(
                    onClick = {
                        val amt = amtText.toLongOrNull() ?: 0L
                        if (isDeposit) onDeposit(amt, method) else onWithdraw(amt, method)
                        showWalletSheet = null
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = MatteBlack),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text(if (isDeposit) "Confirm Deposit" else "Confirm Withdrawal", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // Add Service Package Sheet
    if (showPackageSheet) {
        var title by remember { mutableStateOf("") }
        var price by remember { mutableStateOf("300") }
        var hours by remember { mutableStateOf("24") }
        var desc by remember { mutableStateOf("") }
        ModalBottomSheet(
            onDismissRequest = { showPackageSheet = false },
            containerColor = CharcoalSurface,
            contentColor = PureWhite
        ) {
            Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Add Rate Card Package", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                OutlinedTextField(value = title, onValueChange = { title = it.take(80) }, label = { Text("Package Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = price, onValueChange = { price = it.filter(Char::isDigit).take(6) }, label = { Text("Price (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = hours, onValueChange = { hours = it.filter(Char::isDigit).take(3) }, label = { Text("Delivery hrs") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = desc, onValueChange = { desc = it.take(160) }, label = { Text("Included deliverables") }, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        onAddPackage(title, price.toLongOrNull() ?: 300L, hours.toLongOrNull() ?: 24L, desc)
                        showPackageSheet = false
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = MatteBlack),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Save Package", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PrivacySwitchRow(
    label: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleMedium, color = PureWhite)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MutedSilver)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MatteBlack,
                checkedTrackColor = PureWhite,
                uncheckedThumbColor = MutedSilver,
                uncheckedTrackColor = MatteBlack,
                uncheckedBorderColor = HairlineBorder
            )
        )
    }
}

@Composable
private fun TextButtonLabel(text: String, selected: Boolean, onClick: () -> Unit) {
    androidx.compose.material3.TextButton(onClick = onClick, modifier = Modifier.fillMaxSize()) {
        Text(text, color = if (selected) MatteBlack else PureWhite, fontWeight = FontWeight.Bold)
    }
}
