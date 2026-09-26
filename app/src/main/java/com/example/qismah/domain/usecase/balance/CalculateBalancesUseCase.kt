package com.example.qismah.domain.usecase.balance

import com.example.qismah.domain.model.Balance
import com.example.qismah.domain.model.Expense
import com.example.qismah.domain.model.Settlement
import javax.inject.Inject

/**
 * حساب صافي أرصدة الأعضاء داخل مجموعة.
 *
 * القاعدة:
 * - لكل مصروف: كل دافع (paidBy أو قائمة payments) يزيد رصيده بما دفعه،
 *   وكل عضو في splits ينقص رصيده بمقدار حصته (owedAmount).
 * - لكل تسوية: المُرسل (paidBy) يزيد رصيده بالمبلغ (دينه يقل)،
 *   والمستلم (paidTo) ينقص رصيده بالمبلغ.
 *
 * موجب = دائن (له فلوس)، سالب = مدين (عليه فلوس).
 */
class CalculateBalancesUseCase @Inject constructor() {

    operator fun invoke(
        expenses: List<Expense>,
        settlements: List<Settlement>,
        memberIds: List<String>
    ): Map<String, Double> {
        val balances = mutableMapOf<String, Double>()
            .apply { memberIds.forEach { this[it] = 0.0 } }

        for (e in expenses) {
            // كل دافع يزيد رصيده بما دفعه فعلاً (يدعم الدافعين المتعددين).
            for (p in e.effectivePayers()) {
                balances[p.userId] = (balances[p.userId] ?: 0.0) + p.paidAmount
            }
            for (s in e.splits) {
                balances[s.userId] = (balances[s.userId] ?: 0.0) - s.owedAmount
            }
        }

        for (st in settlements) {
            balances[st.paidBy] = (balances[st.paidBy] ?: 0.0) + st.amount
            balances[st.paidTo] = (balances[st.paidTo] ?: 0.0) - st.amount
        }

        // تصفير الضجيج العشري الأقل من قرش.
        return balances.mapValues { (_, v) ->
            if (kotlin.math.abs(v) < Balance.EPSILON) 0.0 else v
        }
    }
}
