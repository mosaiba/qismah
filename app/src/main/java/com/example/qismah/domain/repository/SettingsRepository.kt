package com.example.qismah.domain.repository

import com.example.qismah.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

/** عقد الإعدادات (المظهر وغيره) — التنفيذ عبر DataStore. */
interface SettingsRepository {
    fun observeThemeMode(): Flow<ThemeMode>
    suspend fun setThemeMode(mode: ThemeMode)
}
