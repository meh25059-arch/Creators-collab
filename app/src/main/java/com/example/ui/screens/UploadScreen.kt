package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.VideoCall
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.EDITABLE_NICHES
import com.example.ui.components.PresetAsyncImage
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.PureWhite

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UploadScreen(
    isBusy: Boolean,
    onPublish: (
        postType: String,
        title: String,
        caption: String,
        niche: String,
        budgetInr: Long,
        deliveryHours: Long,
        thumbnailPreset: String,
        mediaLabel: String
    ) -> Unit
) {
    var postType by remember { mutableStateOf("REEL_DEMO") }
    var title by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var niche by remember { mutableStateOf("Reels/Shorts") }
    var budgetText by remember { mutableStateOf("300") }
    var deliveryText by remember { mutableStateOf("24") }
    var preset by remember { mutableStateOf("cyber") }
    var pickedMediaUri by remember { mutableStateOf<Uri?>(null) }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        pickedMediaUri = uri
    }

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteBlack)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Create Drop", style = MaterialTheme.typography.headlineLarge, color = PureWhite)
        Text(
            "Upload a Reel Demo to attract creators or post a funded Hiring Request.",
            style = MaterialTheme.typography.bodyMedium,
            color = MutedSilver
        )

        // Post Type Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TypeChip(
                icon = Icons.Rounded.VideoCall,
                label = "Reel Demo",
                selected = postType == "REEL_DEMO",
                tag = "upload_type_reel",
                modifier = Modifier.weight(1f),
                onClick = { postType = "REEL_DEMO" }
            )
            TypeChip(
                icon = Icons.Rounded.WorkOutline,
                label = "Hiring Brief",
                selected = postType == "HIRING_REQUEST",
                tag = "upload_type_hiring",
                modifier = Modifier.weight(1f),
                onClick = { postType = "HIRING_REQUEST" }
            )
        }

        // Cover Frame Picker
        Text("VISUAL COVER FRAME", style = MaterialTheme.typography.labelMedium, color = MutedSilver)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("cyber" to "Noir", "graded" to "Grade", "raw" to "LOG", "studio" to "Suite").forEach { (key, label) ->
                val selected = preset == key
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .border(if (selected) 2.dp else 1.dp, if (selected) PureWhite else HairlineBorder, RoundedCornerShape(12.dp))
                        .clickable { preset = key }
                ) {
                    PresetAsyncImage(
                        preset = key,
                        contentDescription = "$label cover frame",
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        color = MatteBlack.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(4.dp)
                    ) {
                        Text(label, style = MaterialTheme.typography.labelSmall, color = PureWhite, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                    }
                }
            }
        }

        OutlinedButton(
            onClick = {
                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
            },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("upload_pick_media_button")
        ) {
            Icon(
                imageVector = if (pickedMediaUri != null) Icons.Rounded.CheckCircle else Icons.Rounded.AddPhotoAlternate,
                contentDescription = null,
                tint = PureWhite,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (pickedMediaUri != null) "Clip / Photo Attached (Ready)" else "Attach Reel Video or Photo",
                color = PureWhite
            )
        }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it.take(100) },
            label = { Text(if (postType == "REEL_DEMO") "Demo Title" else "Brief Headline") },
            placeholder = { Text(if (postType == "REEL_DEMO") "e.g. Fast-cut Free Fire montage" else "e.g. Need 5 Reels edited this week", color = MutedSilver) },
            singleLine = true,
            colors = fieldColors,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("upload_title_input")
        )

        OutlinedTextField(
            value = caption,
            onValueChange = { caption = it.take(300) },
            label = { Text("Style Notes / Requirements") },
            minLines = 3,
            colors = fieldColors,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Text("CATEGORY", style = MaterialTheme.typography.labelMedium, color = MutedSilver)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EDITABLE_NICHES.forEach { n ->
                val selected = n == niche
                Surface(
                    color = if (selected) PureWhite else CharcoalSurface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, if (selected) PureWhite else HairlineBorder),
                    modifier = Modifier
                        .height(48.dp)
                        .clickable { niche = n }
                ) {
                    Box(Modifier.padding(horizontal = 14.dp), Alignment.Center) {
                        Text(n, style = MaterialTheme.typography.labelLarge, color = if (selected) MatteBlack else PureWhite)
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = budgetText,
                onValueChange = { budgetText = it.filter(Char::isDigit).take(6) },
                label = { Text(if (postType == "REEL_DEMO") "Rate (₹)" else "Budget (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = deliveryText,
                onValueChange = { deliveryText = it.filter(Char::isDigit).take(3) },
                label = { Text("Delivery (hrs)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
        }

        Button(
            onClick = {
                val budget = budgetText.toLongOrNull()?.coerceIn(0L, 500000L) ?: 300L
                val hrs = deliveryText.toLongOrNull()?.coerceIn(1L, 720L) ?: 24L
                val label = if (pickedMediaUri != null) {
                    "MEDIA ATTACHED • ${hrs}h"
                } else if (postType == "HIRING_REQUEST") {
                    "OPEN BRIEF • ESCROW READY"
                } else {
                    "9:16 REEL DEMO • ${hrs}h"
                }
                onPublish(postType, title, caption, niche, budget, hrs, preset, label)
            },
            enabled = !isBusy && title.trim().length >= 2,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = MatteBlack),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("upload_publish_button")
        ) {
            if (isBusy) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), color = MatteBlack, strokeWidth = 2.dp)
            } else {
                Text(
                    text = if (postType == "REEL_DEMO") "Publish Reel Demo" else "Post Hiring Request",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun TypeChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(52.dp)
            .testTag(tag)
            .clickable { onClick() },
        color = if (selected) PureWhite else CharcoalSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (selected) PureWhite else HairlineBorder)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = if (selected) MatteBlack else PureWhite, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.titleMedium, color = if (selected) MatteBlack else PureWhite)
        }
    }
}
