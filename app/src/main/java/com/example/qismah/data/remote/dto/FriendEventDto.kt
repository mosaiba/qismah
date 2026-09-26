package com.example.qismah.data.remote.dto

import com.example.qismah.domain.model.FriendEvent
import com.google.firebase.firestore.DocumentSnapshot

/** DTO لمستند notifications. */
data class FriendEventDto(
    val toUserId: String = "",
    val fromUserId: String = "",
    val fromName: String = "",
    val type: String = "friend_added",
    val silent: Boolean = false,
    val amount: Double = 0.0,
    val currency: String = "EGP",
    val groupName: String = "",
    val detail: String = "",
    val read: Boolean = false,
    val createdAt: Long = 0L
)

fun DocumentSnapshot.toFriendEvent(): FriendEvent? {
    val dto = toObject(FriendEventDto::class.java) ?: return null
    return FriendEvent(
        id = id,
        toUserId = dto.toUserId,
        fromUserId = dto.fromUserId,
        fromName = dto.fromName,
        type = dto.type,
        silent = dto.silent,
        amount = dto.amount,
        currency = dto.currency.ifBlank { "EGP" },
        groupName = dto.groupName,
        detail = dto.detail,
        read = dto.read,
        createdAt = dto.createdAt
    )
}

fun FriendEvent.toDto(): FriendEventDto = FriendEventDto(
    toUserId = toUserId,
    fromUserId = fromUserId,
    fromName = fromName,
    type = type,
    silent = silent,
    amount = amount,
    currency = currency,
    groupName = groupName,
    detail = detail,
    read = read,
    createdAt = createdAt
)
