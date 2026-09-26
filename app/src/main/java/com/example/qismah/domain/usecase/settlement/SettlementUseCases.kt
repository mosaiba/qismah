package com.example.qismah.domain.usecase.settlement

import com.example.qismah.domain.common.AppResult
import com.example.qismah.domain.model.Settlement
import com.example.qismah.domain.repository.SettlementRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class SettleUpUseCase @Inject constructor(
    private val repo: SettlementRepository
) {
    /**
     * إنشاء تسوية (تصفية دين): [paidBy] يدفع لـ [paidTo] مبلغ [amount].
     */
    suspend operator fun invoke(
        groupId: String,
        paidBy: String,
        paidTo: String,
        amount: Double
    ): AppResult<Settlement> {
        if (groupId.isBlank()) return AppResult.Error("المجموعة غير محددة")
        if (paidBy.isBlank() || paidTo.isBlank()) return AppResult.Error("حدد الطرفين")
        if (paidBy == paidTo) return AppResult.Error("لا يمكن التسوية مع نفس الشخص")
        if (amount <= 0) return AppResult.Error("يجب أن يكون مبلغ التسوية أكبر من صفر")
        return repo.addSettlement(
            Settlement(
                groupId = groupId,
                paidBy = paidBy,
                paidTo = paidTo,
                amount = amount,
                date = System.currentTimeMillis()
            )
        )
    }
}

class GetGroupSettlementsUseCase @Inject constructor(
    private val repo: SettlementRepository
) {
    operator fun invoke(groupId: String): Flow<List<Settlement>> =
        repo.observeGroupSettlements(groupId)
}
