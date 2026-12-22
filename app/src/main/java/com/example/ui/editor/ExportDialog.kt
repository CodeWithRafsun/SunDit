package com.example.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.ExportFormat
import com.example.engine.StudioDocument
import com.example.ui.ExportDialogState
import com.example.ui.components.StudioGradientButton
import com.example.ui.components.StudioSliderRow
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioMutedText
import com.example.ui.theme.StudioPrimary
import com.example.ui.theme.StudioSecondaryBg
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioText

@Composable
fun ExportDialog(
    document: StudioDocument,
    exportState: ExportDialogState,
    onDismiss: () -> Unit,
    onUpdate: ((ExportDialogState) -> ExportDialogState) -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
) {
    val targetW = (document.width * exportState.scaleFactor).toInt()
    val targetH = (document.height * exportState.scaleFactor).toInt()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, StudioBorder, RoundedCornerShape(24.dp)),
            color = StudioSecondaryBg,
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Export Project", style = MaterialTheme.typography.headlineMedium, color = StudioText)
                        Text("${targetW} × ${targetH} px", style = MaterialTheme.typography.labelSmall, color = StudioPrimary)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = StudioMutedText)
                    }
                }
                Spacer(Modifier.height(14.dp))

                Text("Format", style = MaterialTheme.typography.labelLarge, color = StudioMutedText)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ExportFormat.entries) { fmt ->
                        FilterChip(
                            selected = exportState.format == fmt,
                            onClick = { onUpdate { it.copy(format = fmt) } },
                            label = { Text(fmt.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudioPrimary.copy(alpha = 0.25f),
                                selectedLabelColor = StudioText,
                            ),
                        )
                    }
                }

                if (exportState.format in listOf(ExportFormat.JPG, ExportFormat.WEBP)) {
                    Spacer(Modifier.height(10.dp))
                    StudioSliderRow(
                        label = "Compression Quality",
                        value = exportState.quality.toFloat(),
                        valueRange = 40f..100f,
                        onValueChange = { q -> onUpdate { it.copy(quality = q.toInt()) } },
                        valueFormatter = { "${it.toInt()}%" },
                    )
                }

                if (exportState.format != ExportFormat.SUNDIT) {
                    Spacer(Modifier.height(10.dp))
                    Text("Resolution Scale", style = MaterialTheme.typography.labelLarge, color = StudioMutedText)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0.5f to "0.5x", 1f to "1x", 1.5f to "1.5x", 2f to "2x").forEach { (factor, label) ->
                            FilterChip(
                                selected = exportState.scaleFactor == factor,
                                onClick = { onUpdate { it.copy(scaleFactor = factor) } },
                                label = { Text(label) },
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Transparent Background", style = MaterialTheme.typography.bodyMedium, color = StudioText, modifier = Modifier.weight(1f))
                        Switch(
                            checked = exportState.transparentBg,
                            onCheckedChange = { tr -> onUpdate { it.copy(transparentBg = tr) } },
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Export Current Layer Only", style = MaterialTheme.typography.bodyMedium, color = StudioText, modifier = Modifier.weight(1f))
                        Switch(
                            checked = exportState.currentLayerOnly,
                            onCheckedChange = { only -> onUpdate { it.copy(currentLayerOnly = only) } },
                        )
                    }
                } else {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Saves a portable .sundit file preserving all layers, masks, editable text, vector shapes, blend modes, and embedded bitmaps.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioMutedText,
                    )
                }

                Spacer(Modifier.height(18.dp))
                if (exportState.isExporting) {
                    Box(modifier = Modifier.fillMaxWidth().height(50.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = StudioPrimary)
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StudioGradientButton(
                            text = "Save",
                            icon = Icons.Rounded.Download,
                            onClick = onSave,
                            modifier = Modifier.weight(1f).testTag("confirm_export_save_btn"),
                        )
                        Box(
                            modifier = Modifier
                                .height(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(StudioSurface)
                                .border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
                                .clickable(onClick = onShare)
                                .padding(horizontal = 18.dp)
                                .testTag("confirm_export_share_btn"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share", tint = StudioText, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share", style = MaterialTheme.typography.labelLarge, color = StudioText, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
