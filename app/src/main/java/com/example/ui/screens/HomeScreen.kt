package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ProjectEntity
import com.example.engine.CanvasPreset
import com.example.engine.StudioTemplate
import com.example.engine.TemplateCatalog
import com.example.ui.components.BrandMarkBadge
import com.example.ui.components.EmptyStudioCard
import com.example.ui.components.ProjectThumbnailImage
import com.example.ui.components.StudioGradientButton
import com.example.ui.components.formatRelativeTime
import com.example.ui.components.templateDrawableRes
import com.example.ui.theme.StudioAccent
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioMutedText
import com.example.ui.theme.StudioPrimary
import com.example.ui.theme.StudioSecondary
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioText

@Composable
fun HomeScreen(
    recentProjects: List<ProjectEntity>,
    onNewProject: () -> Unit,
    onImportImage: () -> Unit,
    onImportSundit: () -> Unit,
    onOpenProject: (String) -> Unit,
    onQuickPreset: (CanvasPreset) -> Unit,
    onOpenTemplate: (StudioTemplate) -> Unit,
    onSeeAllProjects: () -> Unit,
    onSeeAllTemplates: () -> Unit,
    onOpenAssets: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BrandMarkBadge(modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(StudioSurface)
                        .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                        .clickable(onClick = onImportSundit)
                        .padding(horizontal = 12.dp)
                        .testTag("home_import_sundit_btn"),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = "Import .sundit", tint = StudioPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(".sundit", style = MaterialTheme.typography.labelLarge, color = StudioText)
                    }
                }
            }
        }

        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, StudioBorder, RoundedCornerShape(24.dp)),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_studio_1797958416275),
                    contentDescription = "SunDit Studio hero artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    StudioBackground.copy(alpha = 0.94f),
                                    StudioBackground.copy(alpha = 0.72f),
                                    Color.Transparent,
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(StudioPrimary.copy(alpha = 0.22f))
                                .border(1.dp, StudioPrimary.copy(alpha = 0.45f), RoundedCornerShape(99.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "MOBILE PRO STUDIO",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioText,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Create Without\nLimits.",
                            style = MaterialTheme.typography.displayMedium,
                            color = StudioText,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Layers, masks, brushes, typography & live grading.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = StudioMutedText,
                            maxLines = 2,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StudioGradientButton(
                            text = "New Project",
                            icon = Icons.Rounded.Add,
                            onClick = onNewProject,
                            modifier = Modifier.testTag("home_new_project_btn"),
                        )
                        Box(
                            modifier = Modifier
                                .height(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(StudioSurface.copy(alpha = 0.9f))
                                .border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
                                .clickable(onClick = onImportImage)
                                .padding(horizontal = 16.dp)
                                .testTag("home_import_image_btn"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Image, contentDescription = null, tint = StudioText, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Import Photo", style = MaterialTheme.typography.labelLarge, color = StudioText)
                            }
                        }
                    }
                }
            }
        }

        // Continue Editing
        recentProjects.firstOrNull()?.let { latest ->
            item {
                SectionHeader(title = "Continue Editing", actionText = "Open", onAction = { onOpenProject(latest.id) })
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(StudioSurface)
                        .border(1.dp, StudioBorder, RoundedCornerShape(18.dp))
                        .clickable { onOpenProject(latest.id) }
                        .padding(12.dp)
                        .testTag("continue_editing_card"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ProjectThumbnailImage(
                        thumbnailPath = latest.thumbnailPath,
                        fallbackColorArgb = latest.backgroundArgb,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(latest.name, style = MaterialTheme.typography.titleMedium, color = StudioText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${latest.width} × ${latest.height}  ·  ${latest.layerCount} layers",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioMutedText,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text("Edited ${formatRelativeTime(latest.updatedAt)}", style = MaterialTheme.typography.bodySmall, color = StudioPrimary)
                    }
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Resume", tint = StudioPrimary)
                }
            }
        }

        // Quick Actions Strip
        item {
            SectionHeader(title = "Quick Actions")
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuickActionTile(
                    title = "Blank\nCanvas",
                    icon = Icons.Rounded.AspectRatio,
                    tint = StudioPrimary,
                    onClick = onNewProject,
                    modifier = Modifier.weight(1f),
                )
                QuickActionTile(
                    title = "Edit\nPhoto",
                    icon = Icons.Rounded.Image,
                    tint = StudioSecondary,
                    onClick = onImportImage,
                    modifier = Modifier.weight(1f),
                )
                QuickActionTile(
                    title = "Design\nAssets",
                    icon = Icons.Rounded.Palette,
                    tint = StudioAccent,
                    onClick = onOpenAssets,
                    modifier = Modifier.weight(1f),
                )
                QuickActionTile(
                    title = "All\nProjects",
                    icon = Icons.Rounded.FolderOpen,
                    tint = Color(0xFF2DD4BF),
                    onClick = onSeeAllProjects,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Canvas Presets
        item {
            SectionHeader(title = "Start From Size")
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(CanvasPreset.entries.filter { it != CanvasPreset.CUSTOM }) { preset ->
                    Column(
                        modifier = Modifier
                            .width(142.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(StudioSurface)
                            .border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
                            .clickable { onQuickPreset(preset) }
                            .padding(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .height(36.dp)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            val ratio = (preset.width.toFloat() / preset.height.toFloat()).coerceIn(0.45f, 2.2f)
                            val w = if (ratio >= 1f) 38.dp else (32f * ratio).dp
                            val h = if (ratio >= 1f) (38f / ratio).dp else 32.dp
                            Box(
                                modifier = Modifier
                                    .size(width = w, height = h)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(StudioPrimary.copy(alpha = 0.2f))
                                    .border(1.5.dp, StudioPrimary, RoundedCornerShape(4.dp))
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(preset.title, style = MaterialTheme.typography.titleSmall, color = StudioText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${preset.width} × ${preset.height}", style = MaterialTheme.typography.labelSmall, color = StudioMutedText)
                    }
                }
            }
        }

        // Design Templates
        item {
            SectionHeader(title = "Design Templates", actionText = "View All", onAction = onSeeAllTemplates)
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(TemplateCatalog.templates) { tpl ->
                    TemplatePreviewCard(template = tpl, onClick = { onOpenTemplate(tpl) }, modifier = Modifier.width(204.dp))
                }
            }
        }

        // Recent Projects
        item {
            SectionHeader(
                title = "Recent Projects",
                actionText = if (recentProjects.isNotEmpty()) "All (${recentProjects.size})" else null,
                onAction = onSeeAllProjects,
            )
            Spacer(Modifier.height(10.dp))
            if (recentProjects.isEmpty()) {
                EmptyStudioCard(
                    title = "Your studio is ready",
                    subtitle = "Create a canvas, import a photo, or open a template to start designing.",
                    icon = Icons.Rounded.AutoAwesome,
                    actionLabel = "Create First Project",
                    onAction = onNewProject,
                )
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(recentProjects.take(8), key = { it.id }) { proj ->
                        Column(
                            modifier = Modifier
                                .width(156.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(StudioSurface)
                                .border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
                                .clickable { onOpenProject(proj.id) }
                                .padding(10.dp),
                        ) {
                            ProjectThumbnailImage(
                                thumbnailPath = proj.thumbnailPath,
                                fallbackColorArgb = proj.backgroundArgb,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(112.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(proj.name, style = MaterialTheme.typography.titleSmall, color = StudioText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(formatRelativeTime(proj.updatedAt), style = MaterialTheme.typography.bodySmall, color = StudioMutedText)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = StudioText,
            modifier = Modifier.weight(1f),
        )
        if (actionText != null && onAction != null) {
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = actionText,
                    style = MaterialTheme.typography.labelLarge,
                    color = StudioPrimary,
                )
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(StudioSurface)
            .border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = StudioText,
            maxLines = 2,
            lineHeight = MaterialTheme.typography.labelMedium.lineHeight,
        )
    }
}

@Composable
fun TemplatePreviewCard(
    template: StudioTemplate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val resId = templateDrawableRes(template.previewResName)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(StudioSurface)
            .border(1.dp, StudioBorder, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp)
                .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                .background(StudioSurfaceElevated),
        ) {
            if (resId != null) {
                Image(
                    painter = painterResource(resId),
                    contentDescription = template.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, StudioBackground.copy(alpha = 0.72f))
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(Color(template.accentHex).copy(alpha = 0.85f))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(template.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = Color.White)
            }
        }
        Column(modifier = Modifier.padding(12.dp)) {
            Text(template.title, style = MaterialTheme.typography.titleSmall, color = StudioText, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text("${template.preset.width} × ${template.preset.height}", style = MaterialTheme.typography.labelSmall, color = StudioMutedText)
        }
    }
}
