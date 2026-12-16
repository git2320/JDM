package com.git2320.JDM.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun JdmCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 3.dp
        ) {
            content()
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 3.dp
        ) {
            content()
        }
    }
}

@Composable
fun CircleIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    iconSize: Dp = 22.dp,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.size(size),
        shape = CircleShape,
        color = containerColor,
        contentColor = tint,
        shadowElevation = 0.dp
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) tint else tint.copy(alpha = 0.4f),
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@Composable
fun ToggleMark(checked: Boolean, modifier: Modifier = Modifier) {
    if (checked) {
        Box(
            modifier = modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Check,
                contentDescription = "On",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
        }
    } else {
        Box(
            modifier = modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
        )
    }
}

@Composable
fun EditMark(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(22.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Default.Edit,
            contentDescription = "Edit",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(13.dp)
        )
    }
}

@Composable
fun SettingRow(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = { EditMark() }
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        trailing()
    }
}

@Composable
fun PlatformIcon(name: String, size: Dp = 46.dp) {
    val color: Color
    var icon: ImageVector? = null
    var label = ""
    when (name) {
        "YouTube" -> { color = Color(0xFFC9272B); icon = Icons.Default.PlayArrow }
        "Facebook" -> { color = Color(0xFF2A4B9B); label = "f" }
        "Instagram" -> { color = Color(0xFF9A2AA6); icon = Icons.Default.CameraAlt }
        "WhatsApp" -> { color = Color(0xFF0E8F5F); icon = Icons.Default.Phone }
        "YT Music" -> { color = Color(0xFFC9272B); icon = Icons.Default.PlayArrow }
        "SoundCloud" -> { color = Color(0xFFE28A2B); icon = Icons.Default.GraphicEq }
        "Pinterest" -> { color = Color(0xFFD23A2E); label = "P" }
        "TikTok" -> { color = Color(0xFFD9A520); icon = Icons.Default.MusicNote }
        "Dailymotion" -> { color = Color(0xFF2A6FB5); label = "d" }
        "Reddit" -> { color = Color(0xFFE1482B); label = "r" }
        "X.com" -> { color = Color(0xFF2F5AA8); label = "X" }
        "TED Talks" -> { color = Color(0xFF1D8A7A); label = "TED" }
        "Internet" -> { color = Color(0xFF7CB342); icon = Icons.Default.Language }
        else -> { color = Color(0xFF6B7280); label = name.take(1) }
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .background(color),
        contentAlignment = Alignment.Center
    ) {
        val vector = icon
        if (vector != null) {
            Icon(
                imageVector = vector,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(size * 0.58f)
            )
        } else {
            Text(
                text = label,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (label.length >= 3) (size.value * 0.28f).sp else (size.value * 0.5f).sp
            )
        }
    }
}

@Composable
fun EmptyDownloadsIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawOval(
            color = Color(0xFFE1E4EA),
            topLeft = Offset(w * 0.18f, h * 0.12f),
            size = Size(w * 0.64f, h * 0.76f)
        )
        val docLeft = w * 0.30f
        val docTop = h * 0.14f
        val docW = w * 0.34f
        val docH = h * 0.68f
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(docLeft, docTop),
            size = Size(docW, docH),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
        )
        drawRoundRect(
            color = Color(0xFF1CB7C9),
            topLeft = Offset(docLeft, docTop),
            size = Size(docW, docH),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
            style = Stroke(width = 2.5.dp.toPx())
        )
        drawRoundRect(
            color = Color(0xFF1CB7C9),
            topLeft = Offset(docLeft + docW * 0.28f, docTop - h * 0.04f),
            size = Size(docW * 0.55f, h * 0.10f),
            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
        )
        drawRoundRect(
            color = Color(0xFF1CB7C9),
            topLeft = Offset(docLeft - w * 0.025f, docTop + docH - h * 0.09f),
            size = Size(docW * 0.78f, h * 0.11f),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
        )
        for (i in 0..1) {
            val y = docTop + h * (0.30f + i * 0.12f)
            drawLine(
                color = Color(0xFFA9D6DC),
                start = Offset(docLeft + docW * 0.20f, y),
                end = Offset(docLeft + docW * 0.70f, y),
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        val cx = docLeft + docW * 0.90f
        val cy = docTop + docH * 0.42f
        val r = w * 0.085f
        drawCircle(color = Color.White, radius = r, center = Offset(cx, cy))
        drawCircle(
            color = Color(0xFFF59A1B),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = 3.5.dp.toPx())
        )
        drawLine(
            color = Color(0xFFF59A1B),
            start = Offset(cx + r * 0.72f, cy + r * 0.72f),
            end = Offset(cx + r * 1.55f, cy + r * 1.55f),
            strokeWidth = 4.5.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HowToDownloadSheet(onDismiss: () -> Unit) {
    var selected by remember { mutableIntStateOf(0) }
    val platforms = listOf("YouTube", "Instagram", "Facebook", "Internet")
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.outline) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Select Video Sharing Platform",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                platforms.forEachIndexed { index, name ->
                    val isSelected = selected == index
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selected = index }
                            .padding(6.dp)
                    ) {
                        PlatformIcon(name = name, size = 46.dp)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = name,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Copy a link from ${platforms[selected]}, paste it into the Home search bar and choose a quality.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text("Okay", fontSize = 17.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}
