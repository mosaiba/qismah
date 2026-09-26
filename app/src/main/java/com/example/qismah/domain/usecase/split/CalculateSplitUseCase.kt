package com.example.qismah.domain.usecase.split

import com.example.qismah.domain.common.AppResult
import com.example.qismah.domain.model.ExpenseSplit
import com.example.qismah.domain.model.SplitType
import javax.inject.Inject
import kotlin.math.roundToInt

/**
 * حساب حصص الأعضاء من مبلغ المصروف حسب طريقة التقسيم.
 *
 * يضمن أن مجموع [ExpenseSplit.owedAmount] يساوي المبلغ الأصلي تماماً
 * (معالجة فروق التقريب/القروش بتوزيعها على الأعضاء الأوائل).
 *
 * @param amount إجمالي المصروف (> 0)
 * @param participantIds IDs الأعضاء الداخلين في التقسيم
 * @param exactAmounts مطلوب عند [SplitType.EXACT]: مبلغ دقيق لكل عضو
 * @param percentages مطلوب عند [SplitType.PERCENTAGE]: نسبة كل عضو (المجموع = 100)
 * @param shares مطلوب عند [SplitType.SHARES]: عدد أسهم كل عضو
 */
class CalculateSplitUseCase @Inject constructor() {

    operator fun invoke(
        amount: Double,
        participantIds: List<String>,
        splitType: SplitType,
        exactAmounts: Map<String, Double> = emptyMap(),
        percentages: Map<String, Double> = emptyMap(),
        shares: Map<String, Int> = emptyMap()
    ): AppResult<List<ExpenseSplit>> {
        if (amount <= 0) return AppResult.Error("يجب أن يكون المبلغ أكبر من صفر")
        if (participantIds.isEmpty()) return AppResult.Error("اختر عضواً واحداً على الأقل للتقسيم")

        return when (splitType) {
            SplitType.EQUAL -> AppResult.Success(equalSplit(amount, participantIds))
            SplitType.EXACT -> exactSplit(amount, participantIds, exactAmounts)
            SplitType.PERCENTAGE -> percentageSplit(amount, participantIds, percentages)
            SplitType.SHARES -> sharesSplit(amount, participantIds, shares)
        }
    }

    /** تقسيم متساوٍ بدقة القروش: يوزع الباقي (0-n قروش) على الأوائل. */
    private fun equalSplit(amount: Double, ids: List<String>): List<ExpenseSplit> {
        val totalCents = (amount * 100).roundToInt()
        val n = ids.size
        val base = totalCents / n
        val remainder = totalCents % n
        return ids.mapIndexed { index, id ->
            val cents = base + if (index < remainder) 1 else 0
            ExpenseSplit(userId = id, owedAmount = cents / 100.0)
        }
    }

    private fun exactSplit(
        amount: Double,
        ids: List<String>,
        exact: Map<String, Double>
    ): AppResult<List<ExpenseSplit>> {
        for (id in ids) {
            val v = exact[id]
                ?: return AppResult.Error("حدد المبلغ الدقيق لكل عضو")
            if (v < 0) return AppResult.Error("المبالغ الدقيقة لا يمكن أن تكون سالبة")
        }
        val sum = ids.sumOf { exact[it]!! }
        if (kotlin.math.abs(sum - amount) > 0.01) {
            return AppResult.Error("مجموع المبالغ ($sum) لا يساوي إجمالي المصروف ($amount)")
        }
        return AppResult.Success(ids.map { ExpenseSplit(it, round2(exact[it]!!)) })
    }

    private fun percentageSplit(
        amount: Double,
        ids: List<String>,
        pct: Map<String, Double>
    ): AppResult<List<ExpenseSplit>> {
        for (id in ids) {
            val p = pct[id] ?: return AppResult.Error("حدد النسبة المئوية لكل عضو")
            if (p < 0) return AppResult.Error("النسب لا يمكن أن تكون سالبة")
        }
        val sumPct = ids.sumOf { pct[it]!! }
        if (kotlin.math.abs(sumPct - 100.0) > 0.01) {
            return AppResult.Error("مجموع النسب يجب أن يساوي 100% (الحالي: $sumPct%)")
        }
        // نحسب للكل ثم نصحح الفرق في آخر عضو لضمان تطابق المجموع.
        val raw = ids.map { amount * (pct[it]!! / 100.0) }
        return AppResult.Success(fixRounding(raw, ids))
    }

    private fun sharesSplit(
        amount: Double,
        ids: List<String>,
        shares: Map<String, Int>
    ): AppResult<List<ExpenseSplit>> {
        for (id in ids) {
            val s = shares[id] ?: return AppResult.Error("حدد عدد الأسهم لكل عضو")
            if (s <= 0) return AppResult.Error("عدد الأسهم يجب أن يكون أكبر من صفر")
        }
        val total = ids.sumOf { shares[it]!! }.toDouble()
        val raw = ids.map { amount * (shares[it]!! / total) }
        return AppResult.Success(fixRounding(raw, ids))
    }

    /** تقريب لرقمين عشريين مع تصحيح فرق التقريب في العنصر الأخير. */
    private fun fixRounding(raw: List<Double>, ids: List<String>): List<ExpenseSplit> {
        val rounded = raw.map { round2(it) }.toMutableList()
        val diff = round2(raw.sum() - rounded.sum())
        if (diff != 0.0 && rounded.isNotEmpty()) {
            rounded[rounded.lastIndex] = round2(rounded.last() + diff)
        }
        return ids.mapIndexed { i, id -> ExpenseSplit(id, rounded[i]) }
    }

    private fun round2(v: Double): Double = (v * 100).roundToInt() / 100.0
}
