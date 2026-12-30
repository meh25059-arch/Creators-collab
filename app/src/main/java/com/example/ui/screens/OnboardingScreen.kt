package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.EDITABLE_NICHES
import com.example.ui.components.CoCreateWordmark
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.PureWhite

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialDisplayName: String,
    isBusy: Boolean,
    onComplete: (
        displayName: String,
        handle: String,
        role: String,
        niche: String,
        bio: String,
        phone: String,
        location: String,
        startingRateInr: Long
    ) -> Unit
) {
    var displayName by remember { mutableStateOf(initialDisplayName.ifBlank { "" }) }
    var handle by remember {
        mutableStateOf(
            initialDisplayName.lowercase().replace(Regex("[^a-z0-9]"), "_").take(18)
        )
    }
    var selectedRole by remember { mutableStateOf("EDITOR") }
    var selectedNiche by remember { mutableStateOf("Reels/Shorts") }
    var bio by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var rateText by remember { mutableStateOf("300") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = PureWhite,
        unfocusedBorderColor = HairlineBorder,
        focusedTextColor = PureWhite,
        unfocusedTextColor = PureWhite,
        focusedLabelColor = PureWhite,
        unfocusedLabelColor = MutedSilver,
        focusedContainerColor = CharcoalSurface,
        unfocusedContainerColor = CharcoalSurface,
        cursorColor = PureWhite
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteBlack)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CoCreateWordmark()
            Text(
                text = "Set up your studio profile",
                style = MaterialTheme.typography.headlineLarge,
                color = PureWhite
            )
            Text(
                text = "Choose how you collaborate. Contact details stay strictly private unless you toggle them public later.",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSilver
            )

            // Dual Role Cards
            Text(
                text = "PRIMARY ROLE",
                style = MaterialTheme.typography.labelMedium,
                color = MutedSilver
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                RoleOptionCard(
                    icon = Icons.Rounded.Videocam,
                    title = "Content Creator",
                    description = "Post hiring requests, compare editor reels & fund safe escrow.",
                    selected = selectedRole == "CREATOR",
                    tag = "role_creator",
                    onClick = { selectedRole = "CREATOR" }
                )
                RoleOptionCard(
                    icon = Icons.Rounded.MovieCreation,
                    title = "Video Editor",
                    description = "Showcase vertical demos, list rate cards & earn via UPI/Bank.",
                    selected = selectedRole == "EDITOR",
                    tag = "role_editor",
                    onClick = { selectedRole = "EDITOR" }
                )
                RoleOptionCard(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Collaborate Across Both",
                    description = "Hire editors for your channel and take editing briefs.",
                    selected = selectedRole == "BOTH",
                    tag = "role_both",
                    onClick = { selectedRole = "BOTH" }
                )
            }

            // Identity inputs
            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it.take(60) },
                label = { Text("Display Name") },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_name_input")
            )
            OutlinedTextField(
                value = handle,
                onValueChange = { handle = it.lowercase().replace(Regex("[^a-z0-9_]"), "").take(32) },
                label = { Text("Username Handle (without @)") },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_handle_input")
            )

            // Niche picker
            Text(
                text = "PRIMARY NICHE",
                style = MaterialTheme.typography.labelMedium,
                color = MutedSilver
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EDITABLE_NICHES.forEach { niche ->
                    val selected = niche == selectedNiche
                    Surface(
                        color = if (selected) PureWhite else CharcoalSurface,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, if (selected) PureWhite else HairlineBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .clickable { selectedNiche = niche }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp)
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

            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it.take(240) },
                label = { Text("Short Bio (Style, software, turnaround)") },
                minLines = 2,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (selectedRole != "CREATOR") {
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it.filter(Char::isDigit).take(6) },
                    label = { Text("Starting Rate (INR per Reel)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Text(
                text = "PRIVATE CONTACT DETAILS (HIDDEN BY DEFAULT)",
                style = MaterialTheme.typography.labelMedium,
                color = MutedSilver
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.take(24) },
                label = { Text("Phone Number (Optional • Private)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = location,
                onValueChange = { location = it.take(120) },
                label = { Text("City / Location (Optional • Private)") },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = {
                    val rate = rateText.toLongOrNull()?.coerceIn(0L, 500000L) ?: 300L
                    onComplete(
                        displayName.ifBlank { "Creator" },
                        handle.ifBlank { "creator" },
                        selectedRole,
                        selectedNiche,
                        bio,
                        phone,
                        location,
                        rate
                    )
                },
                enabled = !isBusy && displayName.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PureWhite,
                    contentColor = MatteBlack
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("onboarding_submit_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = MatteBlack, strokeWidth = 2.dp)
                } else {
                    Text(
                        text = "Enter CoCreate",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun RoleOptionCard(
    icon: ImageVector,
    title: String,
    description: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) GraphiteElevated else CharcoalSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) PureWhite else HairlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(if (selected) PureWhite else MatteBlack, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (selected) MatteBlack else PureWhite,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSilver
                )
            }
        }
    }
}
