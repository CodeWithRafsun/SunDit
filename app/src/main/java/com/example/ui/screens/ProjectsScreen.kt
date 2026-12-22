package com.example.ui.screens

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ProjectEntity
import com.example.ui.ProjectSortMode
import com.example.ui.components.EmptyStudioCard
import com.example.ui.components.ProjectThumbnailImage
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioError
import com.example.ui.theme.StudioMutedText
import com.example.ui.theme.StudioPrimary
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioText

@Composable
fun ProjectsScreen(
    projects: List<ProjectEntity>,
    sortMode: ProjectSortMode,
    isGridView: Boolean,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onSortChange: (ProjectSortMode) -> Unit,
    onToggleViewMode: () -> Unit,
    onNewProject: () -> Unit,
    onOpenProject: (String) -> Unit,
    onRenameProject: (String, String) -> Unit,
    onDuplicateProject: (String) -> Unit,
    onExportSundit: (String) -> Unit,
    onDeleteProject: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var renameTarget by remember { mutableStateOf<ProjectEntity?>(null) }
    var renameInput by remember { mutableStateOf("") }

    val filtered = remember(projects, searchQuery, sortMode) {
        val base = if (searchQuery.isBlank()) projects else projects.filter {
            it.name.contains(searchQuery, ignoreCase = true)
        }
        when (sortMode) {
            ProjectSortMode.RECENT -> base.sortedByDescending { it.updatedAt }
            ProjectSortMode.NAME -> base.sortedBy { it.name.lowercase() }
            ProjectSortMode.DATE -> base.sortedByDescending { it.createdAt }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(StudioBackground)
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Projects", style = MaterialTheme.typography.headlineLarge, color = StudioText)
                Text("${projects.size} saved offline · Auto-save active", style = MaterialTheme.typography.bodySmall, color = StudioMutedText)
            }
            IconButton(onClick = onToggleViewMode, modifier = Modifier.testTag("toggle_project_view_btn")) {
                Icon(
                    if (isGridView) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                    contentDescription = "Toggle view",
                    tint = StudioText,
                )
            }
            IconButton(onClick = onNewProject, modifier = Modifier.testTag("projects_new_btn")) {
                Icon(Icons.Rounded.Add, contentDescription = "New Project", tint = StudioPrimary)
            }
        }

        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Search projects…", color = StudioMutedText) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = StudioMutedText) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = StudioPrimary,
                unfocusedBorderColor = StudioBorder,
                focusedContainerColor = StudioSurface,
                unfocusedContainerColor = StudioSurface,
                focusedTextColor = StudioText,
                unfocusedTextColor = StudioText,
            ),
            modifier = Modifier.fillMaxWidth().testTag("projects_search_input"),
        )

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = null, tint = StudioMutedText, modifier = Modifier.size(18.dp))
            ProjectSortMode.entries.forEach { mode ->
                FilterChip(
                    selected = sortMode == mode,
                    onClick = { onSortChange(mode) },
                    label = { Text(mode.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = StudioPrimary.copy(alpha = 0.22f),
                        selectedLabelColor = StudioText,
                        labelColor = StudioMutedText,
                    ),
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        if (filtered.isEmpty()) {
            EmptyStudioCard(
                title = if (projects.isEmpty()) "No projects yet" else "No matching projects",
                subtitle = if (projects.isEmpty()) "Tap + to create a new canvas and start designing." else "Try a different search term.",
                icon = Icons.Rounded.FolderOpen,
                actionLabel = if (projects.isEmpty()) "New Project" else null,
                onAction = if (projects.isEmpty()) onNewProject else null,
            )
        } else if (isGridView) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 104.dp),
            ) {
                items(filtered, key = { it.id }) { proj ->
                    ProjectGridItem(
                        project = proj,
                        onOpen = { onOpenProject(proj.id) },
                        onRename = { renameTarget = proj; renameInput = proj.name },
                        onDuplicate = { onDuplicateProject(proj.id) },
                        onExportSundit = { onExportSundit(proj.id) },
                        onDelete = { onDeleteProject(proj.id) },
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 104.dp),
            ) {
                items(filtered, key = { it.id }) { proj ->
                    ProjectListItem(
                        project = proj,
                        onOpen = { onOpenProject(proj.id) },
                        onRename = { renameTarget = proj; renameInput = proj.name },
                        onDuplicate = { onDuplicateProject(proj.id) },
                        onExportSundit = { onExportSundit(proj.id) },
                        onDelete = { onDeleteProject(proj.id) },
                    )
                }
            }
        }
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = StudioSurface,
            title = { Text("Rename Project", color = StudioText) },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenameProject(target.id, renameInput)
                        renameTarget = null
                    }
                ) { Text("Save", color = StudioPrimary) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel", color = StudioMutedText) }
            },
        )
    }
}

@Composable
private fun ProjectGridItem(
    project: ProjectEntity,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onExportSundit: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(StudioSurface)
            .border(1.dp, StudioBorder, RoundedCornerShape(18.dp))
            .clickable(onClick = onOpen),
    ) {
        ProjectThumbnailImage(
            thumbnailPath = project.thumbnailPath,
            fallbackColorArgb = project.backgroundArgb,
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(project.name, style = MaterialTheme.typography.titleSmall, color = StudioText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${project.width}×${project.height} · ${formatRelativeTime(project.updatedAt)}", style = MaterialTheme.typography.labelSmall, color = StudioMutedText, maxLines = 1)
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Options", tint = StudioMutedText)
                }
                ProjectOverflowMenu(
                    expanded = menuOpen,
                    onDismiss = { menuOpen = false },
                    onRename = onRename,
                    onDuplicate = onDuplicate,
                    onExportSundit = onExportSundit,
                    onDelete = onDelete,
                )
            }
        }
    }
}

@Composable
private fun ProjectListItem(
    project: ProjectEntity,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onExportSundit: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(StudioSurface)
            .border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onOpen)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProjectThumbnailImage(
            thumbnailPath = project.thumbnailPath,
            fallbackColorArgb = project.backgroundArgb,
            modifier = Modifier
                .size(62.dp)
                .clip(RoundedCornerShape(10.dp)),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(project.name, style = MaterialTheme.typography.titleMedium, color = StudioText, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${project.width} × ${project.height}  ·  ${project.layerCount} layers", style = MaterialTheme.typography.labelSmall, color = StudioMutedText)
            Text("Updated ${formatRelativeTime(project.updatedAt)}", style = MaterialTheme.typography.bodySmall, color = StudioPrimary)
        }
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "Options", tint = StudioMutedText)
            }
            ProjectOverflowMenu(
                expanded = menuOpen,
                onDismiss = { menuOpen = false },
                onRename = onRename,
                onDuplicate = onDuplicate,
                onExportSundit = onExportSundit,
                onDelete = onDelete,
            )
        }
    }
}

@Composable
private fun ProjectOverflowMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onExportSundit: () -> Unit,
    onDelete: () -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        containerColor = StudioSurface,
    ) {
        DropdownMenuItem(
            text = { Text("Rename", color = StudioText) },
            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, tint = StudioText) },
            onClick = { onDismiss(); onRename() },
        )
        DropdownMenuItem(
            text = { Text("Duplicate", color = StudioText) },
            leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = StudioText) },
            onClick = { onDismiss(); onDuplicate() },
        )
        DropdownMenuItem(
            text = { Text("Export .sundit", color = StudioText) },
            leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null, tint = StudioPrimary) },
            onClick = { onDismiss(); onExportSundit() },
        )
        DropdownMenuItem(
            text = { Text("Delete", color = StudioError) },
            leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = StudioError) },
            onClick = { onDismiss(); onDelete() },
        )
    }
}
