package com.example.qismah.domain.model

import androidx.compose.runtime.Immutable

/**
 * صافي رصيد عضو داخل مجموعة.
 *
 * @param netBalance موجب = الآخرون مدينون له (دائن)، سالب = هو مدين للآخرين.
 */
@Immutable
data class Balance(
    val userId: String = "",
    val netBalance: Double = 0.0
) {
    val isCreditor: Boolean get() = netBalance > EPSILON
    val isDebtor: Boolean get() = netBalance < -EPSILON

    companion object {
        const val EPSILON = 0.01
    }
}

/**
 * دين مُبسّط واحد: "fromUserId يدفع amount إلى toUserId".
 * ناتج خوارزمية [com.example.qismah.domain.usecase.balance.SimplifyDebtsUseCase].
 */
@Immutable
data class SimplifiedDebt(
    /** المدين (يدفع) */
    val fromUserId: String = "",
    /** الدائن (يستلم) */
    val toUserId: String = "",
    val amount: Double = 0.0
)
