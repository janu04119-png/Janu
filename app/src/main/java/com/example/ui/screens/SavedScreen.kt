package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.SavedQrEntity
import com.example.data.model.BrandProfile
import com.example.data.model.QrType
import com.example.ui.FullScreenPreviewData
import com.example.ui.components.MiniQrThumbnail
import com.example.ui.components.icon
import java.text.DateFormat
import java.util.Date

@Composable
fun SavedScreen(
    items: List<SavedQrEntity>,
    brandProfile: BrandProfile,
    searchQuery: String,
    activeFilter: QrType?,
    onSearchChange: (String) -> Unit,
    onFilterChange: (QrType?) -> Unit,
    onOpenFullScreen: (SavedQrEntity) -> Unit,
    onEdit: (SavedQrEntity) -> Unit,
    onShare: (FullScreenPreviewData) -> Unit,
    onDelete: (SavedQrEntity) -> Unit,
    onCreateNew: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pendingDelete by remember { mutableStateOf<SavedQrEntity?>(null) }

    val filtered = remember(items, searchQuery, activeFilter) {
        val q = searchQuery.trim()
        items.filter { item ->
            val matchesType = activeFilter == null || item.qrType == activeFilter
            val matchesSearch = q.isEmpty() ||
                item.title.contains(q, ignoreCase = true) ||
                item.subtitle.contains(q, ignoreCase = true) ||
                item.qrType.label.contains(q, ignoreCase = true)
            matchesType && matchesSearch
        }
    }

    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete saved QR code?") },
            text = { Text("Remove \"${pendingDelete?.title}\" from your offline vault. This cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDelete?.let(onDelete)
                        pendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_qr"),
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
            ) {
                Text(
                    text = "Saved Vault",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "${items.size} offline QR credential ${if (items.size == 1) "pass" else "passes"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (items.isNotEmpty()) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search saved QR codes...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Outlined.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .testTag("saved_search_input"),
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = activeFilter == null,
                        onClick = { onFilterChange(null) },
                        label = { Text("All (${items.size})") },
                    )
                    QrType.entries.forEach { type ->
                        val count = items.count { it.qrType == type }
                        if (count > 0) {
                            FilterChip(
                                selected = activeFilter == type,
                                onClick = { onFilterChange(type) },
                                label = { Text("${type.shortLabel} ($count)") },
                                leadingIcon = {
                                    Icon(type.icon(), contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                            )
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_empty_vault_1798345814944)
                } else {
                    null
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .padding(top = 8.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        AsyncImage(
                            model = R.drawable.img_empty_vault_1798345814944,
                            contentDescription = stringResource(R.string.cd_empty_vault),
                            placeholder = previewPainter,
                            error = previewPainter,
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .aspectRatio(4f / 3f)
                                .clip(RoundedCornerShape(18.dp)),
                            contentScale = ContentScale.Crop,
                        )
                        Spacer(Modifier.height(18.dp))
                        Text(
                            text = if (items.isEmpty()) "Your offline QR vault is empty"
                            else "No matching passes found",
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (items.isEmpty()) {
                                "Create Wi-Fi, Contact, Login, or Website QR passes stamped with your credentials and save them here for instant access."
                            } else {
                                "Try clearing your search or switching category filters."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(18.dp))
                        if (items.isEmpty()) {
                            Button(
                                onClick = onCreateNew,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("empty_create_qr_button"),
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Create First QR Code")
                            }
                        } else {
                            TextButton(onClick = {
                                onSearchChange("")
                                onFilterChange(null)
                            }) {
                                Text("Clear Filters")
                            }
                        }
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                SavedQrCard(
                    item = item,
                    logoPath = if (item.includeLogo) brandProfile.logoPath else null,
                    onClick = { onOpenFullScreen(item) },
                    onEdit = { onEdit(item) },
                    onShare = {
                        onShare(
                            FullScreenPreviewData(
                                title = item.title,
                                type = item.qrType,
                                payload = item.payload,
                                foregroundHex = item.foregroundHex,
                                backgroundHex = item.backgroundHex,
                                dotStyle = item.resolvedDotStyle,
                                errorLevel = item.resolvedErrorLevel,
                                stampBrand = item.stampBrand,
                                includeLogo = item.includeLogo,
                            ),
                        )
                    },
                    onDelete = { pendingDelete = item },
                    modifier = Modifier.widthIn(max = 640.dp),
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun SavedQrCard(
    item: SavedQrEntity,
    logoPath: String?,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dateText = remember(item.updatedAt) {
        DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(item.updatedAt))
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("saved_qr_card_${item.id}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                MiniQrThumbnail(
                    payload = item.payload,
                    foregroundHex = item.foregroundHex,
                    backgroundHex = item.backgroundHex,
                    dotStyle = item.resolvedDotStyle,
                    errorLevel = item.resolvedErrorLevel,
                    logoPath = logoPath,
                    size = 68.dp,
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        ) {
                            Text(
                                text = item.qrType.shortLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        if (item.stampBrand) {
                            Text(
                                text = "Branded",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onClick) {
                    Icon(Icons.Outlined.Fullscreen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Scan View")
                }
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_saved_${item.id}")) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit QR code", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onShare, modifier = Modifier.testTag("share_saved_${item.id}")) {
                        Icon(Icons.Outlined.Share, contentDescription = "Share QR code", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_saved_${item.id}")) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete QR code",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}
