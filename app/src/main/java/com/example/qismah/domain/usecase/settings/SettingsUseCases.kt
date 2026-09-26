package com.example.qismah.domain.usecase.settings

import com.example.qismah.domain.model.ThemeMode
import com.example.qismah.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveThemeModeUseCase @Inject constructor(
    private val repo: SettingsRepository
) {
    operator fun invoke(): Flow<ThemeMode> = repo.observeThemeMode()
}

class SetThemeModeUseCase @Inject constructor(
    private val repo: SettingsRepository
) {
    suspend operator fun invoke(mode: ThemeMode) = repo.setThemeMode(mode)
}
