package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.CrimsonRedTick
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.PureWhite
import kotlin.math.roundToInt

fun drawableForPreset(preset: String): Int = when (preset) {
    "cyber" -> R.drawable.img_hero_reel_cyber
    "graded" -> R.drawable.img_reel_graded
    "raw" -> R.drawable.img_reel_raw
    "studio" -> R.drawable.img_auth_banner
    else -> R.drawable.img_reel_graded
}

/**
 * Signature CoCreate Glowing Red Tick (#FF2A54) awarded at 500+ verified followers
 * or via Pro Fast-Track early visibility tier.
 */
@Composable
fun GlowingRedTick(
    modifier: Modifier = Modifier,
    size: Dp = 18.dp
) {
    val transition = rememberInfiniteTransition(label = "red_tick_glow")
    val glowAlpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )
    Box(
        modifier = modifier
            .size(size + 6.dp)
            .semantics { contentDescription = "Verified Red Tick" },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        CrimsonRedTick.copy(alpha = glowAlpha),
                        Color.Transparent
                    )
                )
            )
        }
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(CrimsonRedTick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = PureWhite,
                modifier = Modifier.size(size * 0.68f)
            )
        }
    }
}

@Composable
fun UsernameWithTick(
    name: String,
    isRedTickVerified: Boolean,
    modifier: Modifier = Modifier,
    textColor: Color = PureWhite
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.titleMedium,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (isRedTickVerified) {
            GlowingRedTick(size = 15.dp)
        }
    }
}

@Composable
fun PresetAsyncImage(
    preset: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    colorFilter: ColorFilter? = null
) {
    val resId = drawableForPreset(preset)
    val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null
    AsyncImage(
        model = resId,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = ContentScale.Crop,
        colorFilter = colorFilter,
        modifier = modifier
    )
}

@Composable
fun AvatarBadge(
    name: String,
    preset: String,
    size: Dp = 44.dp,
    showRedRing: Boolean = false
) {
    val borderColor = if (showRedRing) CrimsonRedTick else HairlineBorder
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(GraphiteElevated)
            .border(if (showRedRing) 1.5.dp else 1.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (preset == "monogram") {
            Text(
                text = name.take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = PureWhite,
                fontWeight = FontWeight.Bold
            )
        } else {
            PresetAsyncImage(
                preset = preset,
                contentDescription = "$name avatar",
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun RolePill(role: String) {
    val label = when (role) {
        "EDITOR" -> "EDITOR"
        "BOTH" -> "CREATOR + EDITOR"
        else -> "CREATOR"
    }
    Surface(
        color = GraphiteElevated,
        shape = RoundedCornerShape(6.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, HairlineBorder)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MutedSilver,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

/**
 * Interactive split-screen Before (RAW S-Log3 flat profile) vs. After (Final Graded Cut) slider.
 * Uses a real-time ColorMatrix on the identical frame so pixel comparison stays razor sharp.
 */
@Composable
fun BeforeAfterSlider(
    preset: String = "graded",
    modifier: Modifier = Modifier
) {
    var splitFraction by remember { mutableFloatStateOf(0.5f) }
    val rawLogMatrix = remember {
        ColorMatrix().apply {
            setToSaturation(0.22f)
            val wash = ColorMatrix(
                floatArrayOf(
                    0.78f, 0f, 0f, 0f, 38f,
                    0f, 0.78f, 0f, 0f, 40f,
                    0f, 0f, 0.80f, 0f, 36f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            timesAssign(wash)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "BEFORE / AFTER GRADE",
                style = MaterialTheme.typography.labelMedium,
                color = MutedSilver
            )
            Text(
                text = "DRAG TO COMPARE",
                style = MaterialTheme.typography.labelSmall,
                color = PureWhite
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
                .background(CharcoalSurface)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        splitFraction = (change.position.x / w).coerceIn(0.08f, 0.92f)
                    }
                }
        ) {
            val widthPx = constraints.maxWidth.toFloat()

            // Full Final Graded output ("AFTER") on the right / base layer
            PresetAsyncImage(
                preset = preset,
                contentDescription = "Final edited and color-graded frame",
                modifier = Modifier.fillMaxSize()
            )

            // Clipped RAW ungraded LOG layer ("BEFORE") on the left
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        clipRect(right = size.width * splitFraction) {
                            this@drawWithContent.drawContent()
                        }
                    }
            ) {
                PresetAsyncImage(
                    preset = preset,
                    contentDescription = "Raw ungraded LOG footage",
                    colorFilter = ColorFilter.colorMatrix(rawLogMatrix),
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Crisp vertical divider line
            Box(
                modifier = Modifier
                    .offset { IntOffset((widthPx * splitFraction).roundToInt() - 2, 0) }
                    .width(2.dp)
                    .fillMaxHeight()
                    .background(PureWhite)
            )

            // Tactile draggable circular handle
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset { IntOffset((widthPx * splitFraction).roundToInt() - 20.dp.roundToPx(), 0) }
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(PureWhite)
                    .border(2.dp, MatteBlack, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CompareArrows,
                    contentDescription = "Drag to compare raw and edited output",
                    tint = MatteBlack,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Labels
            Surface(
                color = MatteBlack.copy(alpha = 0.78f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            ) {
                Text(
                    text = "RAW LOG",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSilver,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Surface(
                color = PureWhite,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            ) {
                Text(
                    text = "FINAL CUT",
                    style = MaterialTheme.typography.labelSmall,
                    color = MatteBlack,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

/**
 * Watermark protection overlay applied automatically to preview reels/cuts inside chat
 * until the Creator approves and releases escrow payment.
 */
@Composable
fun WatermarkPreviewOverlay(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    if (!visible) return
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MatteBlack.copy(alpha = 0.24f))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            rotate(degrees = -22f) {
                val stepY = 58.dp.toPx()
                var y = -size.height * 0.4f
                while (y < size.height * 1.4f) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.08f),
                        start = Offset(-size.width * 0.3f, y),
                        end = Offset(size.width * 1.3f, y),
                        strokeWidth = 1.dp.toPx()
                    )
                    y += stepY
                }
            }
        }
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                color = MatteBlack.copy(alpha = 0.72f),
                shape = RoundedCornerShape(8.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, PureWhite.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = "Protected Preview",
                        tint = PureWhite,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "CoCreate Preview",
                        style = MaterialTheme.typography.labelMedium,
                        color = PureWhite,
                        letterSpacing = 1.sp
                    )
                }
            }
            Text(
                text = "LOCKED UNTIL PAYMENT",
                style = MaterialTheme.typography.labelSmall,
                color = PureWhite.copy(alpha = 0.8f)
            )
        }
    }
}

fun stickerIcon(stickerId: String): ImageVector = when (stickerId) {
    "fire_edit" -> Icons.Rounded.LocalFireDepartment
    "slow_mo" -> Icons.Rounded.Speed
    "color_op" -> Icons.Rounded.Palette
    "final_cut" -> Icons.Rounded.MovieFilter
    "payment_sent" -> Icons.Rounded.Payments
    "sfx_hit" -> Icons.Rounded.Bolt
    else -> Icons.Rounded.Code
}

@Composable
fun StickerStampCard(
    stickerId: String,
    label: String,
    shortCode: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = GraphiteElevated,
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, PureWhite)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(PureWhite),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = stickerIcon(stickerId),
                    contentDescription = label,
                    tint = MatteBlack,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column {
                Text(
                    text = shortCode,
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSilver
                )
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun LiveNotificationDot(modifier: Modifier = Modifier, size: Dp = 8.dp) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(CrimsonRedTick)
            .border(1.dp, MatteBlack, CircleShape)
    )
}

@Composable
fun CoCreateWordmark(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = "CoCreate",
            style = MaterialTheme.typography.headlineMedium,
            color = PureWhite,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.width(2.dp))
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(CrimsonRedTick)
                .border(2.dp, CrimsonGlow, CircleShape)
        )
    }
}
