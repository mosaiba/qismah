package com.example.qismah.domain

import com.example.qismah.domain.model.SplitType
import com.example.qismah.domain.usecase.balance.CalculateBalancesUseCase
import com.example.qismah.domain.usecase.balance.SimplifyDebtsUseCase
import com.example.qismah.domain.usecase.split.CalculateSplitUseCase
import com.example.qismah.domain.common.AppResult
import com.example.qismah.domain.model.Expense
import com.example.qismah.domain.model.ExpenseSplit
import org.junit.Assert.*
import org.junit.Test

class DebtAlgorithmTest {

    private val balances = CalculateBalancesUseCase()
    private val simplify = SimplifyDebtsUseCase()
    private val split = CalculateSplitUseCase()

    @Test
    fun `تبسيط 3 أعضاء يقلل التحويلات إلى تحويلتين`() {
        // أحمد دفع 300 بالتساوي على 3 → أحمد +200، سارة -100، علي -100
        val expenses = listOf(
            Expense(
                groupId = "g1", title = "عشاء", amount = 300.0, paidBy = "ahmed",
                splits = listOf(
                    ExpenseSplit("ahmed", 100.0),
                    ExpenseSplit("sara", 100.0),
                    ExpenseSplit("ali", 100.0)
                )
            )
        )
        val b = balances(expenses, emptyList(), listOf("ahmed", "sara", "ali"))
        assertEquals(200.0, b["ahmed"]!!, 0.01)
        assertEquals(-100.0, b["sara"]!!, 0.01)

        val debts = simplify(b)
        assertEquals(2, debts.size)
        // مجموع المُبسط = مجموع الديون
        assertEquals(200.0, debts.sumOf { it.amount }, 0.01)
    }

    @Test
    fun `التسوية تصفّر الدين`() {
        val expenses = listOf(
            Expense(
                groupId = "g1", title = "تاكسي", amount = 100.0, paidBy = "a",
                splits = listOf(ExpenseSplit("a", 50.0), ExpenseSplit("b", 50.0))
            )
        )
        val settlements = listOf(
            com.example.qismah.domain.model.Settlement(
                groupId = "g1", paidBy = "b", paidTo = "a", amount = 50.0
            )
        )
        val b = balances(expenses, settlements, listOf("a", "b"))
        assertEquals(0.0, b["a"]!!, 0.01)
        assertEquals(0.0, b["b"]!!, 0.01)
        assertTrue(simplify(b).isEmpty())
    }

    @Test
    fun `التقسيم المتساوي يوزع القروش بدون فقد`() {
        val r = split(100.0, listOf("a", "b", "c"), SplitType.EQUAL)
        assertTrue(r is AppResult.Success)
        val splits = (r as AppResult.Success).data
        assertEquals(100.0, splits.sumOf { it.owedAmount }, 0.001)
    }

    @Test
    fun `النسب الخاطئة تُرفض`() {
        val r = split(
            200.0, listOf("a", "b"), SplitType.PERCENTAGE,
            percentages = mapOf("a" to 60.0, "b" to 30.0)
        )
        assertTrue(r is AppResult.Error)
    }

    @Test
    fun `الدافعون المتعددون يوزعون الأرصدة بشكل صحيح`() {
        // مصروف 300: أحمد دفع 200 وسارة دفعت 100، مقسم بالتساوي على 3
        val expenses = listOf(
            Expense(
                groupId = "g1", title = "مشترك", amount = 300.0, paidBy = "ahmed",
                payments = listOf(
                    com.example.qismah.domain.model.ExpensePayment("ahmed", 200.0),
                    com.example.qismah.domain.model.ExpensePayment("sara", 100.0)
                ),
                splits = listOf(
                    ExpenseSplit("ahmed", 100.0),
                    ExpenseSplit("sara", 100.0),
                    ExpenseSplit("ali", 100.0)
                )
            )
        )
        val b = balances(expenses, emptyList(), listOf("ahmed", "sara", "ali"))
        assertEquals(100.0, b["ahmed"]!!, 0.01) // 200 - 100
        assertEquals(0.0, b["sara"]!!, 0.01) // 100 - 100
        assertEquals(-100.0, b["ali"]!!, 0.01)
        val debts = simplify(b)
        assertEquals(1, debts.size)
        assertEquals("ali", debts[0].fromUserId)
        assertEquals("ahmed", debts[0].toUserId)
    }
}
