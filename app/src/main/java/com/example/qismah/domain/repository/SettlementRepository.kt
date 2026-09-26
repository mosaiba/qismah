package com.example.qismah.domain.repository

import com.example.qismah.domain.common.AppResult
import com.example.qismah.domain.model.Settlement
import kotlinx.coroutines.flow.Flow

/**
 * عقد التسويات — التنفيذ في Data عبر Firestore Collection ‏"settlements".
 */
interface SettlementRepository {

    /** بث تسويات مجموعة مرتبة بالأحدث أولاً. */
    fun observeGroupSettlements(groupId: String): Flow<List<Settlement>>

    suspend fun addSettlement(settlement: Settlement): AppResult<Settlement>

    suspend fun deleteSettlement(settlementId: String): AppResult<Unit>
}
