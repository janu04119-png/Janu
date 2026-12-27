package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.BrandProfile
import com.example.data.model.QrDotStyle
import com.example.data.model.QrErrorLevel
import com.example.data.model.QrType

@Entity(tableName = "qr_codes")
data class SavedQrEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val type: String,
    val payload: String,
    val subtitle: String,
    val foregroundHex: Long,
    val backgroundHex: Long,
    val dotStyle: String,
    val errorLevel: String,
    val stampBrand: Boolean,
    val includeLogo: Boolean,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val qrType: QrType
        get() = runCatching { QrType.valueOf(type) }.getOrDefault(QrType.TEXT)

    val resolvedDotStyle: QrDotStyle
        get() = runCatching { QrDotStyle.valueOf(dotStyle) }.getOrDefault(QrDotStyle.ROUNDED)

    val resolvedErrorLevel: QrErrorLevel
        get() = runCatching { QrErrorLevel.valueOf(errorLevel) }.getOrDefault(QrErrorLevel.M)
}

@Entity(tableName = "brand_profile")
data class BrandProfileEntity(
    @PrimaryKey val id: Int = 1,
    val organization: String = "",
    val ownerName: String = "",
    val tagline: String = "",
    val email: String = "",
    val phone: String = "",
    val website: String = "",
    val address: String = "",
    val logoPath: String? = null,
    val defaultStampEnabled: Boolean = true,
    val defaultForegroundHex: Long = 0xFF0F172A,
    val defaultBackgroundHex: Long = 0xFFFFFFFF,
    val defaultDotStyle: String = QrDotStyle.ROUNDED.name,
) {
    fun toDomain(): BrandProfile = BrandProfile(
        organization = organization,
        ownerName = ownerName,
        tagline = tagline,
        email = email,
        phone = phone,
        website = website,
        address = address,
        logoPath = logoPath,
        defaultStampEnabled = defaultStampEnabled,
        defaultForegroundHex = defaultForegroundHex,
        defaultBackgroundHex = defaultBackgroundHex,
        defaultDotStyle = runCatching { QrDotStyle.valueOf(defaultDotStyle) }
            .getOrDefault(QrDotStyle.ROUNDED),
    )

    companion object {
        fun fromDomain(profile: BrandProfile): BrandProfileEntity = BrandProfileEntity(
            id = 1,
            organization = profile.organization,
            ownerName = profile.ownerName,
            tagline = profile.tagline,
            email = profile.email,
            phone = profile.phone,
            website = profile.website,
            address = profile.address,
            logoPath = profile.logoPath,
            defaultStampEnabled = profile.defaultStampEnabled,
            defaultForegroundHex = profile.defaultForegroundHex,
            defaultBackgroundHex = profile.defaultBackgroundHex,
            defaultDotStyle = profile.defaultDotStyle.name,
        )
    }
}
