package com.example.qismah.data.repository

import com.example.qismah.data.remote.FirestoreCollections
import com.example.qismah.data.remote.dto.toDto
import com.example.qismah.data.remote.dto.toSettlement
import com.example.qismah.data.remote.mapper.FirebaseErrorMapper
import com.example.qismah.di.IoDispatcher
import com.example.qismah.domain.common.AppResult
import com.example.qismah.domain.model.Settlement
import com.example.qismah.domain.repository.SettlementRepository
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettlementRepositoryImpl @Inject constructor(
    private val db: FirebaseFirestore,
    @IoDispatcher private val io: CoroutineDispatcher
) : SettlementRepository {

    private val settlements get() = db.collection(FirestoreCollections.SETTLEMENTS)

    override fun observeGroupSettlements(groupId: String): Flow<List<Settlement>> = callbackFlow {
        val reg = settlements.whereEqualTo("groupId", groupId)
            .addSnapshotListener { snap, error ->
                if (error != null) return@addSnapshotListener
                val list = snap?.documents
                    ?.mapNotNull { it.toSettlement() }
                    ?.sortedByDescending { it.date }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    override suspend fun addSettlement(settlement: Settlement): AppResult<Settlement> =
        withContext(io) {
            try {
                val ref = settlements.document()
                val toSave = settlement.copy(
                    id = ref.id,
                    date = if (settlement.date == 0L) System.currentTimeMillis() else settlement.date
                )
                // كتابة تفاؤلية (لا await — يعلق offline).
                ref.set(toSave.toDto()).logFailure("addSettlement")
                AppResult.Success(toSave)
            } catch (e: Exception) {
                AppResult.Error(FirebaseErrorMapper.dbMessage(e, "فشل تسجيل التسوية"), e)
            }
        }

    override suspend fun deleteSettlement(settlementId: String): AppResult<Unit> =
        withContext(io) {
            try {
                settlements.document(settlementId).delete().logFailure("deleteSettlement")
                AppResult.Success(Unit)
            } catch (e: Exception) {
                AppResult.Error(FirebaseErrorMapper.dbMessage(e, "فشل حذف التسوية"), e)
            }
        }

    private fun com.google.android.gms.tasks.Task<*>.logFailure(op: String) {
        addOnFailureListener { e ->
            android.util.Log.w("QismaRepo", "Firestore write failed [$op]", e)
        }
    }
}
