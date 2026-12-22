package com.example

import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppDestination
import com.example.ui.StudioViewModel
import com.example.ui.components.NewProjectDialog
import com.example.ui.editor.EditorScreen
import com.example.ui.editor.ExportDialog
import com.example.ui.screens.AssetsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TemplatesScreen
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioMutedText
import com.example.ui.theme.StudioPrimary
import com.example.ui.theme.StudioSecondaryBg
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioText
import com.example.ui.theme.SunDitStudioTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            SunDitStudioTheme {
                SunDitStudioApp()
            }
        }
    }
}

private data class NavTab(
    val dest: AppDestination,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val mainTabs = listOf(
    NavTab(AppDestination.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    NavTab(AppDestination.PROJECTS, "Projects", Icons.Rounded.Folder, Icons.Outlined.Folder),
    NavTab(AppDestination.TEMPLATES, "Templates", Icons.Rounded.AutoAwesomeMosaic, Icons.Outlined.AutoAwesomeMosaic),
    NavTab(AppDestination.ASSETS, "Assets", Icons.Rounded.Palette, Icons.Outlined.Palette),
    NavTab(AppDestination.SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings),
)

@Composable
fun SunDitStudioApp(
    viewModel: StudioViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val snackbarHostState = remember { SnackbarHostState() }
    var showNewProjectDialog by remember { mutableStateOf(false) }

    // Zero-permission Photo Picker for new photo project
    val pickImageAsProject = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        uri?.let { viewModel.importImageAsNewProject(it) }
    }

    // Zero-permission Photo Picker for inserting image as layer
    val pickImageAsLayer = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        uri?.let { viewModel.importImageAsLayer(it) }
    }

    // Document picker for .sundit native projects
    val pickSunditFile = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        uri?.let { viewModel.importSunditProject(it) }
    }

    // Document picker for custom TTF / OTF fonts
    val pickFontFile = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            val displayName = queryFileDisplayName(context, uri) ?: "custom_font.ttf"
            viewModel.importCustomFont(uri, displayName)
        }
    }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    // Android Back handling
    BackHandler(enabled = state.destination == AppDestination.EDITOR) {
        if (state.previewMode) {
            viewModel.togglePreviewMode()
        } else if (state.activePanel != com.example.ui.EditorPanel.NONE) {
            viewModel.setActivePanel(com.example.ui.EditorPanel.NONE)
        } else {
            viewModel.closeEditor()
        }
    }

    BackHandler(enabled = state.destination != AppDestination.HOME && state.destination != AppDestination.EDITOR) {
        viewModel.navigate(AppDestination.HOME)
    }

    Scaffold(
        containerColor = StudioBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = 72.dp),
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = StudioSurface,
                    contentColor = StudioText,
                    actionColor = StudioPrimary,
                )
            }
        },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(StudioBackground),
        ) {
            val useNavRail = maxWidth >= 760.dp

            if (state.destination == AppDestination.EDITOR) {
                EditorScreen(
                    state = state,
                    viewModel = viewModel,
                    onImportImageLayer = {
                        pickImageAsLayer.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onImportFont = {
                        pickFontFile.launch(arrayOf("*/*"))
                    },
                )
            } else if (useNavRail) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail(
                        containerColor = StudioSecondaryBg,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .border(width = 0.5.dp, color = StudioBorder),
                    ) {
                        mainTabs.forEach { tab ->
                            val selected = state.destination == tab.dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.navigate(tab.dest) },
                                icon = {
                                    Icon(
                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = StudioPrimary,
                                    selectedTextColor = StudioText,
                                    indicatorColor = StudioPrimary.copy(alpha = 0.18f),
                                    unselectedIconColor = StudioMutedText,
                                    unselectedTextColor = StudioMutedText,
                                ),
                                modifier = Modifier.testTag("nav_${tab.label.lowercase()}"),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.statusBars),
                    ) {
                        MainTabContent(
                            state = state,
                            projects = projects,
                            settings = settings,
                            viewModel = viewModel,
                            onShowNewProject = { showNewProjectDialog = true },
                            onImportImage = {
                                pickImageAsProject.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onImportSundit = { pickSunditFile.launch(arrayOf("*/*")) },
                            onImportFont = { pickFontFile.launch(arrayOf("*/*")) },
                        )
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.statusBars),
                    ) {
                        MainTabContent(
                            state = state,
                            projects = projects,
                            settings = settings,
                            viewModel = viewModel,
                            onShowNewProject = { showNewProjectDialog = true },
                            onImportImage = {
                                pickImageAsProject.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onImportSundit = { pickSunditFile.launch(arrayOf("*/*")) },
                            onImportFont = { pickFontFile.launch(arrayOf("*/*")) },
                        )
                    }
                    NavigationBar(
                        containerColor = StudioSecondaryBg,
                        modifier = Modifier
                            .align(androidx.compose.ui.Alignment.BottomCenter)
                            .border(width = 0.5.dp, color = StudioBorder),
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        mainTabs.forEach { tab ->
                            val selected = state.destination == tab.dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.navigate(tab.dest) },
                                icon = {
                                    Icon(
                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = StudioPrimary,
                                    selectedTextColor = StudioText,
                                    indicatorColor = StudioPrimary.copy(alpha = 0.18f),
                                    unselectedIconColor = StudioMutedText,
                                    unselectedTextColor = StudioMutedText,
                                ),
                                modifier = Modifier.testTag("nav_${tab.label.lowercase()}"),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNewProjectDialog) {
        NewProjectDialog(
            defaultPresetId = settings.defaultPresetId,
            onDismiss = { showNewProjectDialog = false },
            onCreate = { name, w, h, bg, transparent ->
                showNewProjectDialog = false
                viewModel.createNewProject(name, w, h, bg, transparent)
            },
        )
    }

    if (state.exportState.visible && state.document != null) {
        ExportDialog(
            document = state.document!!,
            exportState = state.exportState,
            onDismiss = { viewModel.closeExportDialog() },
            onUpdate = { viewModel.updateExportState(it) },
            onSave = { viewModel.runExport(shareAfter = false) },
            onShare = { viewModel.runExport(shareAfter = true) },
        )
    }
}

@Composable
private fun MainTabContent(
    state: com.example.ui.StudioUiState,
    projects: List<com.example.data.ProjectEntity>,
    settings: com.example.data.StudioSettings,
    viewModel: StudioViewModel,
    onShowNewProject: () -> Unit,
    onImportImage: () -> Unit,
    onImportSundit: () -> Unit,
    onImportFont: () -> Unit,
) {
    when (state.destination) {
        AppDestination.HOME -> HomeScreen(
            recentProjects = projects,
            onNewProject = onShowNewProject,
            onImportImage = onImportImage,
            onImportSundit = onImportSundit,
            onOpenProject = { viewModel.openProject(it) },
            onQuickPreset = { preset ->
                viewModel.createNewProject(preset.title, preset.width, preset.height)
            },
            onOpenTemplate = { viewModel.openTemplate(it) },
            onSeeAllProjects = { viewModel.navigate(AppDestination.PROJECTS) },
            onSeeAllTemplates = { viewModel.navigate(AppDestination.TEMPLATES) },
            onOpenAssets = { viewModel.navigate(AppDestination.ASSETS) },
        )

        AppDestination.PROJECTS -> ProjectsScreen(
            projects = projects,
            sortMode = state.sortMode,
            isGridView = state.isGridView,
            searchQuery = state.projectSearch,
            onSearchChange = { viewModel.setProjectSearch(it) },
            onSortChange = { viewModel.setProjectSort(it) },
            onToggleViewMode = { viewModel.toggleProjectViewMode() },
            onNewProject = onShowNewProject,
            onOpenProject = { viewModel.openProject(it) },
            onRenameProject = { id, name -> viewModel.renameProject(id, name) },
            onDuplicateProject = { viewModel.duplicateProject(it) },
            onExportSundit = { viewModel.exportProjectAsSundit(it) },
            onDeleteProject = { viewModel.deleteProject(it) },
        )

        AppDestination.TEMPLATES -> TemplatesScreen(
            onOpenTemplate = { viewModel.openTemplate(it) },
        )

        AppDestination.ASSETS -> AssetsScreen(
            hasActiveDocument = state.document != null,
            onApplyAsset = { viewModel.applyAsset(it) },
        )

        AppDestination.SETTINGS -> SettingsScreen(
            settings = settings,
            fontCount = state.fonts.size,
            cacheSizeMb = state.cacheSizeMb,
            onAutoSaveChange = { viewModel.setAutoSave(it) },
            onDefaultPresetChange = { viewModel.setDefaultPreset(it) },
            onCheckerAlphaChange = { viewModel.setCheckerAlpha(it) },
            onDefaultFormatChange = { viewModel.setDefaultExportFormat(it) },
            onDefaultQualityChange = { viewModel.setDefaultExportQuality(it) },
            onImportFont = onImportFont,
            onImportSundit = onImportSundit,
            onClearCache = { viewModel.clearCache() },
        )

        AppDestination.EDITOR -> Unit
    }
}

private fun queryFileDisplayName(context: android.content.Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()
}
