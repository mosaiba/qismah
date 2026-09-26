package com.example.qismah.data.repository

import com.example.qismah.data.remote.FirestoreCollections
import com.example.qismah.data.remote.dto.toDto
import com.example.qismah.data.remote.dto.toExpense
import com.example.qismah.data.remote.mapper.FirebaseErrorMapper
import com.example.qismah.di.IoDispatcher
import com.example.qismah.domain.common.AppResult
import com.example.qismah.domain.model.Expense
import com.example.qismah.domain.repository.ExpenseRepository
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * تنفيذ المصاريف عبر Firestore.
 * الترتيب (الأحدث أولاً) يتم على العميل لتفادي الحاجة لـ composite index
 * وضمان عمل الترتيب مع بيانات الكاش offline.
 */
@Singleton
class ExpenseRepositoryImpl @Inject constructor(
    private val db: FirebaseFirestore,
    @IoDispatcher private val io: CoroutineDispatcher
) : ExpenseRepository {

    private val expenses get() = db.collection(FirestoreCollections.EXPENSES)

    override fun observeGroupExpenses(groupId: String): Flow<List<Expense>> = callbackFlow {
        val reg = expenses.whereEqualTo("groupId", groupId)
            .addSnapshotListener { snap, error ->
                if (error != null) return@addSnapshotListener
                val list = snap?.documents
                    ?.mapNotNull { it.toExpense() }
                    ?.sortedByDescending { it.date }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    override suspend fun addExpense(expense: Expense): AppResult<Expense> = withContext(io) {
        try {
            val ref = expenses.document()
            val now = System.currentTimeMillis()
            val toSave = expense.copy(
                id = ref.id,
                createdAt = if (expense.createdAt == 0L) now else expense.createdAt
            )
            // كتابة تفاؤلية (لا await — يعلق offline). الكاش يتحدث فوراً.
            ref.set(toSave.toDto()).logFailure("addExpense")
            AppResult.Success(toSave)
        } catch (e: Exception) {
            AppResult.Error(FirebaseErrorMapper.dbMessage(e, "فشل إضافة المصروف"), e)
        }
    }

    override suspend fun updateExpense(expense: Expense): AppResult<Expense> = withContext(io) {
        try {
            if (expense.id.isBlank()) return@withContext AppResult.Error("المصروف غير محدد")
            expenses.document(expense.id).set(expense.toDto()).logFailure("updateExpense")
            AppResult.Success(expense)
        } catch (e: Exception) {
            AppResult.Error(FirebaseErrorMapper.dbMessage(e, "فشل تعديل المصروف"), e)
        }
    }

    override suspend fun deleteExpense(expenseId: String): AppResult<Unit> = withContext(io) {
        try {
            expenses.document(expenseId).delete().logFailure("deleteExpense")
            AppResult.Success(Unit)
        } catch (e: Exception) {
            AppResult.Error(FirebaseErrorMapper.dbMessage(e, "فشل حذف المصروف"), e)
        }
    }

    private fun com.google.android.gms.tasks.Task<*>.logFailure(op: String) {
        addOnFailureListener { e ->
            android.util.Log.w("QismaRepo", "Firestore write failed [$op]", e)
        }
    }
}
