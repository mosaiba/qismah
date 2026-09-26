package com.example.qismah.domain.model

import androidx.compose.runtime.Immutable

/**
 * طرق تقسيم المصروف — مطابقة لمتطلبات Splitwise.
 */
enum class SplitType {
    /** تقسيم متساوٍ على الجميع */
    EQUAL,

    /** مبالغ دقيقة يحددها المستخدم لكل عضو */
    EXACT,

    /** نسب مئوية (مجموعها 100) */
    PERCENTAGE,

    /** حصص/أسهم نسبية (مثال: 2:1:1) */
    SHARES
}

/**
 * تصنيفات المصاريف (للأيقونة والفلترة).
 */
enum class ExpenseCategory {
    FOOD,
    TRANSPORT,
    HOUSING,
    ENTERTAINMENT,
    SHOPPING,
    HEALTH,
    TRAVEL,
    UTILITIES,
    OTHER
}

/**
 * حصة عضو واحد من المصروف — عنصر من Array ‏"splits" في Firestore.
 */
@Immutable
data class ExpenseSplit(
    val userId: String = "",
    /** المبلغ المستحق على هذا العضو من المصروف */
    val owedAmount: Double = 0.0
)

/**
 * دفعة واحدة من دافعي المصروف (المصروف قد يدفعه عدة أشخاص).
 */
@Immutable
data class ExpensePayment(
    val userId: String = "",
    /** المبلغ الذي دفعه هذا العضو فعلاً */
    val paidAmount: Double = 0.0
)

/**
 * المصروف — يطابق Collection ‏"expenses" في Firestore.
 */
@Immutable
data class Expense(
    val id: String = "",
    val groupId: String = "",
    val title: String = "",
    val amount: Double = 0.0,
    val currency: String = "EGP",
    /**
     * الدافع (للتوافق مع البيانات القديمة وحالة الدافع الواحد).
     * عند وجود [payments] يُشتق من أول دافع.
     */
    val paidBy: String = "",
    /** من دفع وكم — فارغة تعني الدافع الواحد [paidBy] بكامل المبلغ */
    val payments: List<ExpensePayment> = emptyList(),
    /** Unix epoch millis */
    val date: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis(),
    val category: ExpenseCategory = ExpenseCategory.OTHER,
    val splitType: SplitType = SplitType.EQUAL,
    val splits: List<ExpenseSplit> = emptyList()
) {
    /** الدافعون الفعليون (متعددون أو الدافع الواحد legacy). */
    fun effectivePayers(): List<ExpensePayment> =
        payments.filter { it.paidAmount > 0 }.ifEmpty {
            if (paidBy.isNotBlank()) listOf(ExpensePayment(paidBy, amount)) else emptyList()
        }
}
