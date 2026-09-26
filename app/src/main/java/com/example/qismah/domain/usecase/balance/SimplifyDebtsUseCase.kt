package com.example.qismah.domain.usecase.balance

import com.example.qismah.domain.model.Balance
import com.example.qismah.domain.model.Expense
import com.example.qismah.domain.model.Settlement
import com.example.qismah.domain.model.SimplifiedDebt
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.min

/**
 * خوارزمية تبسيط الديون (Greedy — نفس نهج Splitwise):
 * تقلل عدد التحويلات اللازمة لتصفير جميع الأرصدة.
 *
 * الفكرة:
 * 1. نفصل الدائنين (رصيد موجب) والمدينين (رصيد سالب).
 * 2. نرتب الدائنين تنازلياً والمدينين تصاعدياً (الأكبر ديناً أولاً).
 * 3. نطابق أكبر دائن مع أكبر مدين بمبلغ = min(دين، مستحق)، ونكرر
 *    حتى تتصفر جميع الأرصدة (ضمن [Balance.EPSILON]).
 *
 * التعقيد: O(n log n) للترتيب + O(n) للمطابقة — مثالي للمجموعات.
 *
 * مثال: أحمد (+100)، سارة (+50)، علي (-150)
 * → قبل: 3 علاقات محتملة، بعد: [علي → أحمد 100، علي → سارة 50] (تحويلتان فقط).
 */
class SimplifyDebtsUseCase @Inject constructor() {

    /**
     * @param balances خريطة userId → صافي الرصيد (موجب = دائن).
     * @return قائمة التحويلات المُبسطة (from = مدين يدفع، to = دائن يستلم).
     */
    operator fun invoke(balances: Map<String, Double>): List<SimplifiedDebt> {
        val creditors = balances
            .filter { it.value > Balance.EPSILON }
            .map { it.key to it.value }
            .sortedByDescending { it.second }
            .toMutableList()

        val debtors = balances
            .filter { it.value < -Balance.EPSILON }
            .map { it.key to -it.value } // نحوّل لدين موجب لتسهيل الحساب
            .sortedByDescending { it.second }
            .toMutableList()

        val result = mutableListOf<SimplifiedDebt>()
        var i = 0 // مؤشر الدائنين
        var j = 0 // مؤشر المدينين

        while (i < creditors.size && j < debtors.size) {
            val (creditorId, credit) = creditors[i]
            val (debtorId, debt) = debtors[j]

            val settle = min(credit, debt)
            if (settle > Balance.EPSILON) {
                result.add(
                    SimplifiedDebt(
                        fromUserId = debtorId,
                        toUserId = creditorId,
                        amount = round2(settle)
                    )
                )
            }

            val remainingCredit = credit - settle
            val remainingDebt = debt - settle

            if (remainingCredit <= Balance.EPSILON) i++ else creditors[i] = creditorId to remainingCredit
            if (remainingDebt <= Balance.EPSILON) j++ else debtors[j] = debtorId to remainingDebt
        }

        return result
    }
}

/**
 * واجهة مريحة: من المصاريف + التسويات مباشرة إلى الديون المبسطة.
 * تُستخدم في شاشة تفاصيل المجموعة.
 */
class GetSimplifiedDebtsUseCase @Inject constructor(
    private val calculateBalances: CalculateBalancesUseCase,
    private val simplifyDebts: SimplifyDebtsUseCase
) {
    operator fun invoke(
        expenses: List<Expense>,
        settlements: List<Settlement>,
        memberIds: List<String>
    ): Pair<Map<String, Double>, List<SimplifiedDebt>> {
        val balances = calculateBalances(expenses, settlements, memberIds)
        return balances to simplifyDebts(balances)
    }
}

private fun round2(v: Double): Double {
    val r = kotlin.math.round(v * 100) / 100.0
    return if (abs(r) < Balance.EPSILON) 0.0 else r
}
