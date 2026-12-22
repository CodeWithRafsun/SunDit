package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Hexagon
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.AssetCategory
import com.example.engine.ShapeKind
import com.example.engine.StudioAsset
import com.example.engine.StudioTemplate
import com.example.engine.TemplateCatalog
import com.example.ui.components.templateDrawableRes
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioMutedText
import com.example.ui.theme.StudioPrimary
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioText

@Composable
fun TemplatesScreen(
    onOpenTemplate: (StudioTemplate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val categories = remember { listOf("All") + TemplateCatalog.templates.map { it.category }.distinct() }
    var selected by remember { mutableStateOf("All") }
    val filtered = remember(selected) {
        if (selected == "All") TemplateCatalog.templates else TemplateCatalog.templates.filter { it.category == selected }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground)
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        Text("Templates", style = MaterialTheme.typography.headlineLarge, color = StudioText)
        Text("Editable multi-layer studio layouts", style = MaterialTheme.typography.bodySmall, color = StudioMutedText)

        Spacer(Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(categories) { cat ->
                FilterChip(
                    selected = selected == cat,
                    onClick = { selected = cat },
                    label = { Text(cat) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = StudioPrimary.copy(alpha = 0.22f),
                        selectedLabelColor = StudioText,
                        labelColor = StudioMutedText,
                    ),
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 164.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 104.dp),
        ) {
            items(filtered, key = { it.id }) { tpl ->
                TemplatePreviewCard(template = tpl, onClick = { onOpenTemplate(tpl) })
            }
        }
    }
}

@Composable
fun AssetsScreen(
    hasActiveDocument: Boolean,
    onApplyAsset: (StudioAsset) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedCategory by remember { mutableStateOf(AssetCategory.ALL) }
    val items = remember(selectedCategory) {
        if (selectedCategory == AssetCategory.ALL) TemplateCatalog.assets
        else TemplateCatalog.assets.filter { it.category == selectedCategory }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground)
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        Text("Assets", style = MaterialTheme.typography.headlineLarge, color = StudioText)
        Text(
            if (hasActiveDocument) "Tap any asset to insert as a layer" else "Tap any asset to start a new canvas",
            style = MaterialTheme.typography.bodySmall,
            color = StudioMutedText,
        )

        Spacer(Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AssetCategory.entries) { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = StudioPrimary.copy(alpha = 0.22f),
                        selectedLabelColor = StudioText,
                        labelColor = StudioMutedText,
                    ),
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 148.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 104.dp),
        ) {
            items(items, key = { it.id }) { asset ->
                AssetCard(asset = asset, onClick = { onApplyAsset(asset) })
            }
        }
    }
}

@Composable
private fun AssetCard(asset: StudioAsset, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(StudioSurface)
            .border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(98.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(StudioBackground),
            contentAlignment = Alignment.Center,
        ) {
            when {
                asset.imageResKey != null -> {
                    val resId = templateDrawableRes(asset.imageResKey)
                    if (resId != null) {
                        Image(
                            painter = painterResource(resId),
                            contentDescription = asset.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                asset.gradient != null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(asset.gradient.startArgb), Color(asset.gradient.endArgb))
                                )
                            )
                    )
                }
                asset.stickerText != null -> {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(asset.previewColorHex))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(asset.stickerText, style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.ExtraBold)
                    }
                }
                asset.category == AssetCategory.FRAMES -> {
                    val shape = if (asset.shapeKind == ShapeKind.CIRCLE) CircleShape else RoundedCornerShape(10.dp)
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .border(3.dp, Color(asset.previewColorHex), shape)
                    )
                }
                else -> {
                    when (asset.shapeKind) {
                        ShapeKind.CIRCLE -> Box(Modifier.size(56.dp).clip(CircleShape).background(Color(asset.previewColorHex)))
                        ShapeKind.STAR -> Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(asset.previewColorHex), modifier = Modifier.size(54.dp))
                        ShapeKind.POLYGON -> Icon(Icons.Rounded.Hexagon, contentDescription = null, tint = Color(asset.previewColorHex), modifier = Modifier.size(54.dp))
                        else -> Box(Modifier.size(width = 64.dp, height = 46.dp).clip(RoundedCornerShape(12.dp)).background(Color(asset.previewColorHex)))
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(asset.title, style = MaterialTheme.typography.titleSmall, color = StudioText, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(asset.category.label, style = MaterialTheme.typography.bodySmall, color = StudioMutedText)
    }
}
