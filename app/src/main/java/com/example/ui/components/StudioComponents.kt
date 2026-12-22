package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.CheckerDark
import com.example.ui.theme.CheckerLight
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioMutedText
import com.example.ui.theme.StudioPrimary
import com.example.ui.theme.StudioSecondary
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioText
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun studioGradientBrush(): Brush = Brush.linearGradient(
    colors = listOf(StudioPrimary, StudioSecondary, StudioAccent),
)

fun templateDrawableRes(name: String?): Int? = when (name) {
    "img_hero_studio" -> R.drawable.img_hero_studio_1797958416275
    "img_template_editorial" -> R.drawable.img_template_editorial_1797958411179
    "img_template_minimal" -> R.drawable.img_template_minimal_1797958412537
    "img_template_poster" -> R.drawable.img_template_poster_1797958412869
    else -> null
}

@Composable
fun ProjectThumbnailImage(
    thumbnailPath: String?,
    fallbackColorArgb: Long,
    modifier: Modifier = Modifier,
) {
    val bmp = remember(thumbnailPath) {
        if (thumbnailPath != null) {
            val f = File(thumbnailPath)
            if (f.exists()) runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull() else null
        } else null
    }
    Box(modifier = modifier.background(StudioSurfaceElevated)) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Project thumbnail",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            CheckerboardBackground(modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(fallbackColorArgb).copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Layers,
                    contentDescription = null,
                    tint = StudioText.copy(alpha = 0.5f),
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }
}

@Composable
fun CheckerboardBackground(modifier: Modifier = Modifier, tileSizeDp: Float = 8f) {
    Canvas(modifier = modifier) {
        val tile = tileSizeDp.dp.toPx()
        drawRect(CheckerDark)
        var y = 0f
        var row = 0
        while (y < size.height) {
            var x = if (row % 2 == 0) 0f else tile
            while (x < size.width) {
                drawRect(CheckerLight, topLeft = Offset(x, y), size = Size(tile, tile))
                x += tile * 2
            }
            y += tile
            row++
        }
    }
}

@Composable
fun StudioGradientButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(studioGradientBrush())
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = StudioText, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = StudioText,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun StudioSliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit = {},
    valueFormatter: (Float) -> String = { "${it.toInt()}" },
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = StudioText,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = valueFormatter(value),
                style = MaterialTheme.typography.labelSmall,
                color = StudioPrimary,
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = StudioText,
                activeTrackColor = StudioPrimary,
                inactiveTrackColor = StudioBorder,
            ),
            modifier = Modifier.height(34.dp),
        )
    }
}

@Composable
fun BrandMarkBadge(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(id = R.drawable.app_icon_sundit_1797958410461),
            contentDescription = "SunDit Studio mark",
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, StudioBorder, RoundedCornerShape(10.dp)),
            contentScale = ContentScale.Crop,
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = "SunDit Studio",
                style = MaterialTheme.typography.titleMedium,
                color = StudioText,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                text = "Create Without Limits.",
                style = MaterialTheme.typography.bodySmall,
                color = StudioMutedText,
            )
        }
    }
}

@Composable
fun EmptyStudioCard(
    title: String,
    subtitle: String,
    icon: ImageVector = Icons.Rounded.AutoAwesome,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(StudioSurface)
            .border(1.dp, StudioBorder, RoundedCornerShape(20.dp))
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(StudioPrimary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = StudioPrimary, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = StudioText)
        Spacer(Modifier.height(4.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = StudioMutedText)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            StudioGradientButton(text = actionLabel, icon = icon, onClick = onAction)
        }
    }
}

fun formatRelativeTime(timestamp: Long): String {
    val diff = System.currentTimeMillis() - timestamp
    val minutes = diff / 60_000L
    val hours = minutes / 60L
    val days = hours / 24L
    return when {
        minutes < 1 -> "Just now"
        minutes < 60 -> "${minutes}m ago"
        hours < 24 -> "${hours}h ago"
        days < 7 -> "${days}d ago"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(timestamp))
    }
}

val StudioSwatchPalette = listOf(
    0xFFFFFFFFL, 0xFF0A0B12L, 0xFF101220L, 0xFF292D3AL,
    0xFF3D7BFAL, 0xFF8B5CF6L, 0xFFEE3FB3L, 0xFF2DD4BFL,
    0xFFF43F5EL, 0xFFFBBF24L, 0xFFFF7A45L, 0xFF38BDF8L,
    0xFFA3E635L, 0xFFD946EFL, 0xFF64748BL, 0xFF1E293BL,
)
