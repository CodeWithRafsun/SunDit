package com.example.ui.components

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.engine.CanvasPreset
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioMutedText
import com.example.ui.theme.StudioPrimary
import com.example.ui.theme.StudioSecondaryBg
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioText

@Composable
fun NewProjectDialog(
    defaultPresetId: String,
    onDismiss: () -> Unit,
    onCreate: (name: String, width: Int, height: Int, bgArgb: Long, transparent: Boolean) -> Unit,
) {
    val initialPreset = remember(defaultPresetId) {
        CanvasPreset.entries.firstOrNull { it.id == defaultPresetId } ?: CanvasPreset.INSTAGRAM_POST
    }
    var selectedPreset by remember { mutableStateOf(initialPreset) }
    var name by remember { mutableStateOf("Untitled Design") }
    var widthText by remember { mutableStateOf(initialPreset.width.toString()) }
    var heightText by remember { mutableStateOf(initialPreset.height.toString()) }
    var isTransparent by remember { mutableStateOf(false) }
    var bgColor by remember { mutableLongStateOf(0xFF101220L) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 680.dp)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, StudioBorder, RoundedCornerShape(24.dp)),
            color = StudioSecondaryBg,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "New Canvas",
                        style = MaterialTheme.typography.headlineMedium,
                        color = StudioText,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_new_project_btn")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = StudioMutedText)
                    }
                }
                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Project Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = StudioPrimary,
                        unfocusedBorderColor = StudioBorder,
                        focusedTextColor = StudioText,
                        unfocusedTextColor = StudioText,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("new_project_name_input"),
                )

                Spacer(Modifier.height(16.dp))
                Text("Canvas Presets", style = MaterialTheme.typography.labelLarge, color = StudioMutedText)
                Spacer(Modifier.height(8.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(210.dp),
                ) {
                    items(CanvasPreset.entries) { preset ->
                        val active = preset == selectedPreset
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) StudioPrimary.copy(alpha = 0.16f) else StudioSurface)
                                .border(
                                    width = if (active) 1.5.dp else 1.dp,
                                    color = if (active) StudioPrimary else StudioBorder,
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .clickable {
                                    selectedPreset = preset
                                    widthText = preset.width.toString()
                                    heightText = preset.height.toString()
                                }
                                .padding(12.dp),
                        ) {
                            Text(
                                text = preset.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = StudioText,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "${preset.width} × ${preset.height}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) StudioPrimary else StudioMutedText,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = widthText,
                        onValueChange = { widthText = it.filter(Char::isDigit).take(4) },
                        label = { Text("Width (px)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = heightText,
                        onValueChange = { heightText = it.filter(Char::isDigit).take(4) },
                        label = { Text("Height (px)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Transparent Background",
                        style = MaterialTheme.typography.bodyMedium,
                        color = StudioText,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(checked = isTransparent, onCheckedChange = { isTransparent = it })
                }

                if (!isTransparent) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(0xFF0A0B12L, 0xFF101220L, 0xFFFFFFFFL, 0xFF3D7BFAL, 0xFF8B5CF6L, 0xFFEE3FB3L).forEach { c ->
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(c))
                                    .border(
                                        width = if (bgColor == c) 2.dp else 1.dp,
                                        color = if (bgColor == c) StudioPrimary else StudioBorder,
                                        shape = CircleShape,
                                    )
                                    .clickable { bgColor = c },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (bgColor == c) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        tint = if (c == 0xFFFFFFFFL) Color.Black else Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))
                StudioGradientButton(
                    text = "Create Canvas",
                    icon = Icons.Rounded.Add,
                    onClick = {
                        val w = widthText.toIntOrNull()?.coerceIn(64, 4096) ?: 1080
                        val h = heightText.toIntOrNull()?.coerceIn(64, 4096) ?: 1080
                        onCreate(name.trim().ifBlank { "Untitled Design" }, w, h, bgColor, isTransparent)
                    },
                    modifier = Modifier.fillMaxWidth().testTag("confirm_create_project_btn"),
                )
            }
        }
    }
}
