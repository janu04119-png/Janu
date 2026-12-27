package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface QrDao {
    @Query("SELECT * FROM qr_codes ORDER BY updatedAt DESC")
    fun observeSavedQrCodes(): Flow<List<SavedQrEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQrCode(entity: SavedQrEntity): Long

    @Query("DELETE FROM qr_codes WHERE id = :id")
    suspend fun deleteQrCodeById(id: Long)

    @Query("SELECT * FROM brand_profile WHERE id = 1 LIMIT 1")
    fun observeBrandProfile(): Flow<BrandProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBrandProfile(profile: BrandProfileEntity)
}
