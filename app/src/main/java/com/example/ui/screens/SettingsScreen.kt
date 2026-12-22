package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.StudioSettings
import com.example.engine.CanvasPreset
import com.example.engine.ExportFormat
import com.example.ui.components.StudioSliderRow
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioMutedText
import com.example.ui.theme.StudioPrimary
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioText
import java.util.Locale

@Composable
fun SettingsScreen(
    settings: StudioSettings,
    fontCount: Int,
    cacheSizeMb: Double,
    onAutoSaveChange: (Boolean) -> Unit,
    onDefaultPresetChange: (CanvasPreset) -> Unit,
    onCheckerAlphaChange: (Float) -> Unit,
    onDefaultFormatChange: (ExportFormat) -> Unit,
    onDefaultQualityChange: (Int) -> Unit,
    onImportFont: () -> Unit,
    onImportSundit: () -> Unit,
    onClearCache: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text("Settings", style = MaterialTheme.typography.headlineLarge, color = StudioText)
            Text("Studio defaults, fonts, storage & native files", style = MaterialTheme.typography.bodySmall, color = StudioMutedText)
        }

        item {
            SettingsCard(title = "Editor Preferences") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Automatic Project Saving", style = MaterialTheme.typography.titleSmall, color = StudioText)
                        Text("Saves local .sundit changes automatically", style = MaterialTheme.typography.bodySmall, color = StudioMutedText)
                    }
                    Switch(checked = settings.autoSaveEnabled, onCheckedChange = onAutoSaveChange, modifier = Modifier.testTag("settings_autosave_switch"))
                }
                Spacer(Modifier.height(12.dp))
                Text("Default Canvas Preset", style = MaterialTheme.typography.titleSmall, color = StudioText)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CanvasPreset.entries.filter { it != CanvasPreset.CUSTOM }) { preset ->
                        FilterChip(
                            selected = settings.defaultPresetId == preset.id,
                            onClick = { onDefaultPresetChange(preset) },
                            label = { Text(preset.title) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudioPrimary.copy(alpha = 0.22f),
                                selectedLabelColor = StudioText,
                                labelColor = StudioMutedText,
                            ),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                StudioSliderRow(
                    label = "Transparency Checker Opacity",
                    value = settings.checkerAlpha * 100f,
                    valueRange = 25f..100f,
                    onValueChange = { onCheckerAlphaChange(it / 100f) },
                    valueFormatter = { "${it.toInt()}%" },
                )
            }
        }

        item {
            SettingsCard(title = "Export Defaults") {
                Text("Preferred Format", style = MaterialTheme.typography.titleSmall, color = StudioText)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ExportFormat.entries) { fmt ->
                        FilterChip(
                            selected = settings.defaultExportFormat == fmt,
                            onClick = { onDefaultFormatChange(fmt) },
                            label = { Text(fmt.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudioPrimary.copy(alpha = 0.22f),
                                selectedLabelColor = StudioText,
                                labelColor = StudioMutedText,
                            ),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                StudioSliderRow(
                    label = "Default Quality (JPG/WEBP)",
                    value = settings.defaultExportQuality.toFloat(),
                    valueRange = 50f..100f,
                    onValueChange = { onDefaultQualityChange(it.toInt()) },
                    valueFormatter = { "${it.toInt()}%" },
                )
            }
        }

        item {
            SettingsCard(title = "Fonts & Project Import") {
                SettingsActionRow(
                    title = "Import Custom Font (.ttf / .otf)",
                    subtitle = "$fontCount fonts currently available",
                    icon = Icons.Rounded.FontDownload,
                    onClick = onImportFont,
                )
                Spacer(Modifier.height(10.dp))
                SettingsActionRow(
                    title = "Import .sundit Project",
                    subtitle = "Open a portable native project file",
                    icon = Icons.Rounded.UploadFile,
                    onClick = onImportSundit,
                )
                Spacer(Modifier.height(10.dp))
                SettingsActionRow(
                    title = "Clear Export Cache",
                    subtitle = String.format(Locale.US, "%.2f MB temporary exports", cacheSizeMb),
                    icon = Icons.Rounded.DeleteSweep,
                    onClick = onClearCache,
                )
            }
        }

        item {
            SettingsCard(title = "About SunDit Studio") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = StudioPrimary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("SunDit Studio v1.0 · API 36", style = MaterialTheme.typography.titleSmall, color = StudioText)
                        Text("Offline native Android engine · .sundit format v1", style = MaterialTheme.typography.bodySmall, color = StudioMutedText)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(StudioSurface)
            .border(1.dp, StudioBorder, RoundedCornerShape(18.dp))
            .padding(16.dp),
    ) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = StudioPrimary)
        Spacer(Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(StudioBackground.copy(alpha = 0.65f))
            .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = StudioPrimary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = StudioText)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = StudioMutedText)
        }
    }
}
