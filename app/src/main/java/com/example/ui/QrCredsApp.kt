package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.components.FullScreenQrDialog
import com.example.ui.screens.CreateScreen
import com.example.ui.screens.IdentityScreen
import com.example.ui.screens.SavedScreen

private data class NavItem(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val navItems = listOf(
    NavItem(AppTab.CREATE, R.string.tab_create, Icons.Filled.QrCode2, Icons.Outlined.QrCode2, "nav_create"),
    NavItem(AppTab.SAVED, R.string.tab_saved, Icons.Filled.Bookmarks, Icons.Outlined.Bookmarks, "nav_saved"),
    NavItem(AppTab.IDENTITY, R.string.tab_identity, Icons.Filled.VerifiedUser, Icons.Outlined.VerifiedUser, "nav_identity"),
)

@Composable
fun QrCredsApp(viewModel: QrViewModel = viewModel()) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val generatorState by viewModel.generatorState.collectAsStateWithLifecycle()
    val savedItems by viewModel.savedQrCodes.collectAsStateWithLifecycle()
    val brandProfile by viewModel.brandProfile.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val savedTypeFilter by viewModel.savedTypeFilter.collectAsStateWithLifecycle()
    val fullScreenPreview by viewModel.fullScreenPreview.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Back button from secondary tabs returns cleanly to Create
    BackHandler(enabled = currentTab != AppTab.CREATE) {
        viewModel.selectTab(AppTab.CREATE)
    }

    fullScreenPreview?.let { preview ->
        FullScreenQrDialog(
            preview = preview,
            brandProfile = brandProfile,
            onDismiss = viewModel::closeFullScreen,
            onShare = { viewModel.shareExport(preview) },
            onSavePng = { viewModel.saveExportToGallery(preview) },
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                    ) {
                        navItems.forEach { item ->
                            val selected = currentTab == item.tab
                            val label = stringResource(item.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                label = { Text(label) },
                                icon = {
                                    if (item.tab == AppTab.SAVED && savedItems.isNotEmpty()) {
                                        BadgedBox(
                                            badge = {
                                                Badge { Text(savedItems.size.coerceAtMost(99).toString()) }
                                            },
                                        ) {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = label,
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = label,
                                        )
                                    }
                                },
                                modifier = Modifier.testTag(item.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        navItems.forEach { item ->
                            val selected = currentTab == item.tab
                            val label = stringResource(item.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                label = { Text(label) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                modifier = Modifier.testTag(item.testTag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentTab) {
                        AppTab.CREATE -> CreateScreen(
                            state = generatorState,
                            brandProfile = brandProfile,
                            onSelectType = viewModel::selectType,
                            onUpdateForm = viewModel::updateForm,
                            onFillFromCredentials = viewModel::fillFromBrandCredentials,
                            onSelectColorPreset = viewModel::selectColorPreset,
                            onSelectDotStyle = viewModel::selectDotStyle,
                            onSelectErrorLevel = viewModel::selectErrorLevel,
                            onToggleStampBrand = viewModel::toggleStampBrand,
                            onToggleIncludeLogo = viewModel::toggleIncludeLogo,
                            onToggleShowRawPayload = viewModel::toggleShowRawPayload,
                            onClearForm = viewModel::clearCurrentForm,
                            onSaveToVault = viewModel::saveCurrentQr,
                            onSavePng = viewModel::saveCurrentToGallery,
                            onShare = viewModel::shareCurrent,
                            onCopyPayload = { viewModel.copyPayload(generatorState.payload) },
                            onExpandQr = viewModel::openFullScreenCurrent,
                            onOpenIdentityTab = { viewModel.selectTab(AppTab.IDENTITY) },
                        )

                        AppTab.SAVED -> SavedScreen(
                            items = savedItems,
                            brandProfile = brandProfile,
                            searchQuery = searchQuery,
                            activeFilter = savedTypeFilter,
                            onSearchChange = viewModel::updateSearchQuery,
                            onFilterChange = viewModel::setSavedTypeFilter,
                            onOpenFullScreen = viewModel::openFullScreenSaved,
                            onEdit = viewModel::loadSavedIntoEditor,
                            onShare = viewModel::shareExport,
                            onDelete = viewModel::deleteSavedQr,
                            onCreateNew = { viewModel.selectTab(AppTab.CREATE) },
                        )

                        AppTab.IDENTITY -> IdentityScreen(
                            brandProfile = brandProfile,
                            onSaveProfile = viewModel::saveBrandProfile,
                            onApplyDefaults = viewModel::applyBrandStyleDefaults,
                            onPickLogo = viewModel::updateBrandLogo,
                            onRemoveLogo = viewModel::removeBrandLogo,
                        )
                    }
                }
            }
        }
    }
}
