package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BrandProfile
import com.example.data.model.LoginFormat
import com.example.data.model.PhoneMode
import com.example.data.model.QrColorPresets
import com.example.data.model.QrDotStyle
import com.example.data.model.QrErrorLevel
import com.example.data.model.QrFormData
import com.example.data.model.QrType
import com.example.data.model.WifiSecurity
import com.example.ui.GeneratorUiState
import com.example.ui.components.QrPassPreviewCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.icon
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.io.File

@Composable
fun CreateScreen(
    state: GeneratorUiState,
    brandProfile: BrandProfile,
    onSelectType: (QrType) -> Unit,
    onUpdateForm: ((QrFormData) -> QrFormData) -> Unit,
    onFillFromCredentials: () -> Unit,
    onSelectColorPreset: (Long, Long) -> Unit,
    onSelectDotStyle: (QrDotStyle) -> Unit,
    onSelectErrorLevel: (QrErrorLevel) -> Unit,
    onToggleStampBrand: (Boolean) -> Unit,
    onToggleIncludeLogo: (Boolean) -> Unit,
    onToggleShowRawPayload: () -> Unit,
    onClearForm: () -> Unit,
    onSaveToVault: () -> Unit,
    onSavePng: () -> Unit,
    onShare: () -> Unit,
    onCopyPayload: () -> Unit,
    onExpandQr: () -> Unit,
    onOpenIdentityTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasLogo = !brandProfile.logoPath.isNullOrBlank() && File(brandProfile.logoPath).exists()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Brand studio top header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "QR Creds",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = if (state.editingId != null) "Editing saved credential pass"
                        else "Free, private QR passes with your credentials",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onOpenIdentityTab)
                        .testTag("identity_status_chip"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (brandProfile.hasAnyCredential) brandProfile.displayName.take(12) else "Set Brand",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // QR Type horizontal pill bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QrType.entries.forEach { type ->
                    val selected = state.selectedType == type
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectType(type) },
                        label = {
                            Text(
                                text = type.shortLabel,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = type.icon(),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                            selectedBorderColor = Color.Transparent,
                        ),
                        modifier = Modifier.testTag("type_chip_${type.name.lowercase()}"),
                    )
                }
            }
        }

        // Live QR Pass Preview Card
        item {
            QrPassPreviewCard(
                title = state.effectiveTitle,
                type = state.selectedType,
                payload = state.payload,
                foregroundHex = state.foregroundHex,
                backgroundHex = state.backgroundHex,
                dotStyle = state.dotStyle,
                errorLevel = state.errorLevel,
                brandProfile = brandProfile,
                stampBrand = state.stampBrand,
                includeLogo = state.includeLogo,
                hasLowContrast = state.hasLowContrast,
                onExpandClick = onExpandQr,
                modifier = Modifier.widthIn(max = 640.dp),
            )
        }

        // Primary action bar (Save to Vault, Save PNG, Share)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onSaveToVault,
                    enabled = state.payload.isNotBlank() && !state.isExporting,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1.25f)
                        .height(50.dp)
                        .testTag("save_qr_button"),
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (state.editingId != null) "Update" else "Save")
                }
                OutlinedButton(
                    onClick = onSavePng,
                    enabled = state.payload.isNotBlank() && !state.isExporting,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("download_png_button"),
                ) {
                    if (state.isExporting) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("PNG")
                }
                OutlinedButton(
                    onClick = onShare,
                    enabled = state.payload.isNotBlank() && !state.isExporting,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("share_qr_button"),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }
            }
        }

        // Credential / Payload Form Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SectionHeader(
                        title = "${state.selectedType.label} Details",
                        subtitle = "Updates your QR code live as you type",
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    onClick = onClearForm,
                                    modifier = Modifier.testTag("clear_form_button"),
                                ) {
                                    Icon(Icons.Outlined.Clear, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Clear")
                                }
                            }
                        },
                    )

                    if (state.selectedType in listOf(QrType.CONTACT, QrType.EMAIL, QrType.PHONE, QrType.URL, QrType.LOGIN, QrType.TEXT)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable(onClick = onFillFromCredentials)
                                .testTag("fill_from_credentials_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (brandProfile.hasAnyCredential) "Fill from \"${brandProfile.displayName}\""
                                    else "Fill from our credentials (set in Identity tab)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = state.form.title,
                        onValueChange = { v -> onUpdateForm { it.copy(title = v) } },
                        label = { Text("Pass Label (optional)") },
                        placeholder = { Text("e.g. Office Guest Wi-Fi") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_pass_title"),
                    )

                    when (state.selectedType) {
                        QrType.WIFI -> WifiFields(state.form, onUpdateForm)
                        QrType.CONTACT -> ContactFields(state.form, onUpdateForm)
                        QrType.LOGIN -> LoginFields(state.form, onUpdateForm)
                        QrType.URL -> UrlFields(state.form, onUpdateForm)
                        QrType.EMAIL -> EmailFields(state.form, onUpdateForm)
                        QrType.PHONE -> PhoneFields(state.form, onUpdateForm)
                        QrType.TEXT -> TextFields(state.form, onUpdateForm)
                    }

                    // Raw payload inspector
                    if (state.payload.isNotBlank()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable(onClick = onToggleShowRawPayload)
                                .testTag("toggle_raw_payload"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Code,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Inspect Encoded Payload",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                imageVector = if (state.showRawPayload) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        AnimatedVisibility(visible = state.showRawPayload) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Text(
                                        text = state.payload,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(
                                        onClick = onCopyPayload,
                                        modifier = Modifier.testTag("copy_payload_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ContentCopy,
                                            contentDescription = "Copy raw payload",
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Customization & Brand Stamp Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Design & Credential Stamp",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }

                    // Color Presets
                    Text(
                        text = "Color Palette",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        QrColorPresets.all.forEach { preset ->
                            val selected = state.foregroundHex == preset.foregroundHex &&
                                state.backgroundHex == preset.backgroundHex
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onSelectColorPreset(preset.foregroundHex, preset.backgroundHex)
                                    }
                                    .padding(4.dp)
                                    .testTag("color_preset_${preset.id}"),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(preset.backgroundColor)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                            shape = CircleShape,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(preset.foregroundColor),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Outlined.Check,
                                                contentDescription = null,
                                                tint = preset.backgroundColor,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    // Dot Style
                    Text(
                        text = "Module Shape",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QrDotStyle.entries.forEach { dotStyle ->
                            FilterChip(
                                selected = state.dotStyle == dotStyle,
                                onClick = { onSelectDotStyle(dotStyle) },
                                label = { Text(dotStyle.label) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dot_style_${dotStyle.name.lowercase()}"),
                            )
                        }
                    }

                    // Error Correction Level
                    Text(
                        text = "Error Correction (Higher survives damage & logos)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QrErrorLevel.entries.forEach { level ->
                            FilterChip(
                                selected = state.errorLevel == level,
                                onClick = { onSelectErrorLevel(level) },
                                label = { Text("${level.label} (${level.detail})") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ecc_${level.code.lowercase()}"),
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Brand Stamp Toggles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Stamp our credentials on card",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = if (brandProfile.hasAnyCredential) brandProfile.displayName
                                else "Configure name, email & website in Identity",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = state.stampBrand,
                            onCheckedChange = onToggleStampBrand,
                            modifier = Modifier.testTag("switch_stamp_brand"),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Embed logo inside QR code",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = if (hasLogo) "Auto-switches to ECC High (30%)"
                                else "Upload a logo in the Identity tab",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = state.includeLogo && hasLogo,
                            enabled = hasLogo,
                            onCheckedChange = onToggleIncludeLogo,
                            modifier = Modifier.testTag("switch_include_logo"),
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun WifiFields(
    form: QrFormData,
    onUpdateForm: ((QrFormData) -> QrFormData) -> Unit,
) {
    var showPassword by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = form.wifiSsid,
        onValueChange = { v -> onUpdateForm { it.copy(wifiSsid = v) } },
        label = { Text("Network Name (SSID)") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("input_wifi_ssid"),
    )

    Text(
        text = "Security Type",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        WifiSecurity.entries.forEach { sec ->
            FilterChip(
                selected = form.wifiSecurity == sec,
                onClick = { onUpdateForm { it.copy(wifiSecurity = sec) } },
                label = { Text(sec.label) },
            )
        }
    }

    AnimatedVisibility(visible = form.wifiSecurity != WifiSecurity.NONE) {
        OutlinedTextField(
            value = form.wifiPassword,
            onValueChange = { v -> onUpdateForm { it.copy(wifiPassword = v) } },
            label = { Text("Wi-Fi Password") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(
                        imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (showPassword) "Hide password" else "Show password",
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_wifi_password"),
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text("Hidden network", style = MaterialTheme.typography.bodyMedium)
        Switch(
            checked = form.wifiHidden,
            onCheckedChange = { v -> onUpdateForm { it.copy(wifiHidden = v) } },
        )
    }
}

@Composable
private fun ContactFields(
    form: QrFormData,
    onUpdateForm: ((QrFormData) -> QrFormData) -> Unit,
) {
    OutlinedTextField(
        value = form.contactName,
        onValueChange = { v -> onUpdateForm { it.copy(contactName = v) } },
        label = { Text("Full Name") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("input_contact_name"),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = form.contactOrg,
            onValueChange = { v -> onUpdateForm { it.copy(contactOrg = v) } },
            label = { Text("Organization") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = form.contactRole,
            onValueChange = { v -> onUpdateForm { it.copy(contactRole = v) } },
            label = { Text("Job Title") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.weight(1f),
        )
    }
    OutlinedTextField(
        value = form.contactPhone,
        onValueChange = { v -> onUpdateForm { it.copy(contactPhone = v) } },
        label = { Text("Phone Number") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = form.contactEmail,
        onValueChange = { v -> onUpdateForm { it.copy(contactEmail = v) } },
        label = { Text("Email Address") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = form.contactWebsite,
        onValueChange = { v -> onUpdateForm { it.copy(contactWebsite = v) } },
        label = { Text("Website") },
        placeholder = { Text("example.com") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = form.contactAddress,
        onValueChange = { v -> onUpdateForm { it.copy(contactAddress = v) } },
        label = { Text("Address / Location") },
        maxLines = 2,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun LoginFields(
    form: QrFormData,
    onUpdateForm: ((QrFormData) -> QrFormData) -> Unit,
) {
    var showPassword by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = "Stored 100% locally on your device. Only share login QR codes with trusted people.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(12.dp),
        )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        LoginFormat.entries.forEach { fmt ->
            FilterChip(
                selected = form.loginFormat == fmt,
                onClick = { onUpdateForm { it.copy(loginFormat = fmt) } },
                label = { Text(fmt.label) },
            )
        }
    }

    OutlinedTextField(
        value = form.loginService,
        onValueChange = { v -> onUpdateForm { it.copy(loginService = v) } },
        label = { Text("Service / Portal Name") },
        placeholder = { Text("e.g. Member Portal") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("input_login_service"),
    )
    OutlinedTextField(
        value = form.loginUsername,
        onValueChange = { v -> onUpdateForm { it.copy(loginUsername = v) } },
        label = { Text("Username / Email / ID") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("input_login_username"),
    )
    OutlinedTextField(
        value = form.loginPassword,
        onValueChange = { v -> onUpdateForm { it.copy(loginPassword = v) } },
        label = { Text("Password / Access Code") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = {
            IconButton(onClick = { showPassword = !showPassword }) {
                Icon(
                    imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = if (showPassword) "Hide password" else "Show password",
                )
            }
        },
        modifier = Modifier.fillMaxWidth().testTag("input_login_password"),
    )
    OutlinedTextField(
        value = form.loginUrl,
        onValueChange = { v -> onUpdateForm { it.copy(loginUrl = v) } },
        label = { Text("Portal URL (optional)") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = form.loginNotes,
        onValueChange = { v -> onUpdateForm { it.copy(loginNotes = v) } },
        label = { Text("Notes / Expiry (optional)") },
        maxLines = 3,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun UrlFields(
    form: QrFormData,
    onUpdateForm: ((QrFormData) -> QrFormData) -> Unit,
) {
    OutlinedTextField(
        value = form.url,
        onValueChange = { v -> onUpdateForm { it.copy(url = v) } },
        label = { Text("Website URL") },
        placeholder = { Text("https://yourdomain.com") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("input_url"),
    )
}

@Composable
private fun EmailFields(
    form: QrFormData,
    onUpdateForm: ((QrFormData) -> QrFormData) -> Unit,
) {
    OutlinedTextField(
        value = form.emailTo,
        onValueChange = { v -> onUpdateForm { it.copy(emailTo = v) } },
        label = { Text("Recipient Email") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("input_email_to"),
    )
    OutlinedTextField(
        value = form.emailSubject,
        onValueChange = { v -> onUpdateForm { it.copy(emailSubject = v) } },
        label = { Text("Subject (optional)") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = form.emailBody,
        onValueChange = { v -> onUpdateForm { it.copy(emailBody = v) } },
        label = { Text("Message (optional)") },
        minLines = 2,
        maxLines = 4,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun PhoneFields(
    form: QrFormData,
    onUpdateForm: ((QrFormData) -> QrFormData) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PhoneMode.entries.forEach { mode ->
            FilterChip(
                selected = form.phoneMode == mode,
                onClick = { onUpdateForm { it.copy(phoneMode = mode) } },
                label = { Text(mode.label) },
            )
        }
    }
    OutlinedTextField(
        value = form.phoneNumber,
        onValueChange = { v -> onUpdateForm { it.copy(phoneNumber = v) } },
        label = { Text("Phone Number") },
        placeholder = { Text("+1 555 0100") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("input_phone"),
    )
    AnimatedVisibility(visible = form.phoneMode == PhoneMode.SMS) {
        OutlinedTextField(
            value = form.smsMessage,
            onValueChange = { v -> onUpdateForm { it.copy(smsMessage = v) } },
            label = { Text("Pre-filled SMS Message") },
            minLines = 2,
            maxLines = 4,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun TextFields(
    form: QrFormData,
    onUpdateForm: ((QrFormData) -> QrFormData) -> Unit,
) {
    OutlinedTextField(
        value = form.plainText,
        onValueChange = { v -> onUpdateForm { it.copy(plainText = v) } },
        label = { Text("Text, Badge ID, or Custom Credentials") },
        minLines = 3,
        maxLines = 6,
        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.SansSerif),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("input_plain_text"),
    )
}
