package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.BrandProfile
import com.example.data.model.QrDotStyle
import com.example.data.model.QrErrorLevel
import com.example.data.model.QrType
import com.example.qr.QrCodeRenderer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

fun QrType.icon(): ImageVector = when (this) {
    QrType.WIFI -> Icons.Outlined.Wifi
    QrType.CONTACT -> Icons.Outlined.Badge
    QrType.LOGIN -> Icons.Outlined.Key
    QrType.URL -> Icons.Outlined.Language
    QrType.EMAIL -> Icons.Outlined.Email
    QrType.PHONE -> Icons.Outlined.Phone
    QrType.TEXT -> Icons.Outlined.TextFields
}

@Composable
fun rememberQrBitmap(
    content: String,
    sizePx: Int,
    foregroundHex: Long,
    backgroundHex: Long,
    dotStyle: QrDotStyle,
    errorLevel: QrErrorLevel,
    logoPath: String?,
): Bitmap? {
    val logoStamp = logoPath?.let { path ->
        val f = File(path)
        if (f.exists()) "${path}_${f.lastModified()}" else null
    }
    val bitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = content,
        key2 = "$sizePx|$foregroundHex|$backgroundHex|${dotStyle.name}|${errorLevel.name}|$logoStamp",
    ) {
        value = if (content.isBlank()) {
            null
        } else {
            withContext(Dispatchers.Default) {
                QrCodeRenderer.generateQrBitmap(
                    content = content,
                    sizePx = sizePx,
                    foregroundColor = foregroundHex.toInt(),
                    backgroundColor = backgroundHex.toInt(),
                    dotStyle = dotStyle,
                    errorLevel = errorLevel,
                    logoPath = logoPath,
                    quietZoneModules = 3,
                )
            }
        }
    }
    return bitmap
}

@Composable
fun QrPassPreviewCard(
    title: String,
    type: QrType,
    payload: String,
    foregroundHex: Long,
    backgroundHex: Long,
    dotStyle: QrDotStyle,
    errorLevel: QrErrorLevel,
    brandProfile: BrandProfile,
    stampBrand: Boolean,
    includeLogo: Boolean,
    hasLowContrast: Boolean,
    onExpandClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val effectiveLogoPath = if (includeLogo) brandProfile.logoPath else null
    val qrBitmap = rememberQrBitmap(
        content = payload,
        sizePx = 720,
        foregroundHex = foregroundHex,
        backgroundHex = backgroundHex,
        dotStyle = dotStyle,
        errorLevel = errorLevel,
        logoPath = effectiveLogoPath,
    )
    val accentColor = Color(foregroundHex.toInt())
    val expandDescription = stringResource(R.string.cd_expand_qr)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("qr_preview_card"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Crisp top accent strip matching the active QR ink color
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .background(accentColor),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Header pill row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = type.icon(),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = type.shortLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            val activeEc = if (!effectiveLogoPath.isNullOrBlank() && File(effectiveLogoPath).exists()) "H" else errorLevel.code
                            Text(
                                text = "ECC $activeEc",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = title.ifBlank { type.label },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(16.dp))

                // Interactive QR Frame
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            if (payload.isNotBlank()) Color(backgroundHex.toInt())
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        )
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(18.dp),
                        )
                        .clickable(enabled = payload.isNotBlank(), onClick = onExpandClick)
                        .semantics {
                            contentDescription = if (payload.isNotBlank()) expandDescription else "Empty QR code placeholder"
                        }
                        .testTag("qr_preview_image"),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = qrBitmap,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "qr_bitmap_transition",
                    ) { bmp ->
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = stringResource(R.string.cd_qr_preview),
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit,
                            )
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(20.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.QrCode2,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.size(64.dp),
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "Enter your details below\nto generate instantly",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }

                    if (qrBitmap != null) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
                                .size(30.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Fullscreen,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                if (hasLowContrast) {
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = WarningAmberContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = WarningAmber,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Low contrast may reduce scanning reliability.",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarningAmber,
                            )
                        }
                    }
                }

                if (stampBrand && brandProfile.hasAnyCredential) {
                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (!brandProfile.logoPath.isNullOrBlank() && File(brandProfile.logoPath).exists()) {
                            AsyncImage(
                                model = File(brandProfile.logoPath),
                                contentDescription = stringResource(R.string.cd_brand_logo),
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop,
                            )
                            Spacer(Modifier.width(10.dp))
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Column(horizontalAlignment = Alignment.Start) {
                            Text(
                                text = brandProfile.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (brandProfile.displaySubtitle.isNotBlank()) {
                                Text(
                                    text = brandProfile.displaySubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                } else {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (payload.isNotBlank()) "Tap QR to scan full-screen  •  100% Free & Offline"
                        else "Free, private & watermark-free",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun MiniQrThumbnail(
    payload: String,
    foregroundHex: Long,
    backgroundHex: Long,
    dotStyle: QrDotStyle,
    errorLevel: QrErrorLevel,
    logoPath: String?,
    size: Dp = 64.dp,
    modifier: Modifier = Modifier,
) {
    val bmp = rememberQrBitmap(
        content = payload,
        sizePx = 240,
        foregroundHex = foregroundHex,
        backgroundHex = backgroundHex,
        dotStyle = dotStyle,
        errorLevel = errorLevel,
        logoPath = logoPath,
    )
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(backgroundHex.toInt()))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = stringResource(R.string.cd_qr_preview),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.QrCode2,
                contentDescription = null,
                tint = Color(foregroundHex.toInt()).copy(alpha = 0.4f),
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        trailing?.invoke()
    }
}
