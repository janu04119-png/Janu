package com.example.data.repository

import com.example.data.local.BrandProfileEntity
import com.example.data.local.QrDao
import com.example.data.local.SavedQrEntity
import com.example.data.model.BrandProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class QrRepository(private val qrDao: QrDao) {
    val savedQrCodes: Flow<List<SavedQrEntity>> = qrDao.observeSavedQrCodes()

    val brandProfile: Flow<BrandProfile> = qrDao.observeBrandProfile()
        .map { it?.toDomain() ?: BrandProfile() }

    suspend fun saveQrCode(entity: SavedQrEntity): Long {
        return qrDao.upsertQrCode(entity)
    }

    suspend fun deleteQrCode(id: Long) {
        qrDao.deleteQrCodeById(id)
    }

    suspend fun saveBrandProfile(profile: BrandProfile) {
        qrDao.upsertBrandProfile(BrandProfileEntity.fromDomain(profile))
    }
}
