package com.example.qismah.data.remote.dto

import com.example.qismah.domain.model.Settlement
import com.google.firebase.firestore.DocumentSnapshot

/** DTO لمستند settlements. */
data class SettlementDto(
    val groupId: String = "",
    val paidBy: String = "",
    val paidTo: String = "",
    val amount: Double = 0.0,
    val date: Long = 0L
)

fun DocumentSnapshot.toSettlement(): Settlement? {
    val dto = toObject(SettlementDto::class.java) ?: return null
    return Settlement(
        id = id,
        groupId = dto.groupId,
        paidBy = dto.paidBy,
        paidTo = dto.paidTo,
        amount = dto.amount,
        date = dto.date
    )
}

fun Settlement.toDto(): SettlementDto = SettlementDto(
    groupId = groupId,
    paidBy = paidBy,
    paidTo = paidTo,
    amount = amount,
    date = date
)
