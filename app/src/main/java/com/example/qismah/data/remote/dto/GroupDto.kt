package com.example.qismah.data.remote.dto

import com.example.qismah.domain.model.Group
import com.google.firebase.firestore.DocumentSnapshot

/**
 * DTO لمستند groups.
 * التواريخ Long (millis) لتفادي تعقيد Timestamp في الـ offline cache.
 */
data class GroupDto(
    val name: String = "",
    val createdAt: Long = 0L,
    val createdBy: String = "",
    val members: List<String> = emptyList(),
    val currency: String = "EGP"
)

fun DocumentSnapshot.toGroup(): Group? {
    val dto = toObject(GroupDto::class.java) ?: return null
    return Group(
        id = id,
        name = dto.name,
        createdAt = dto.createdAt,
        createdBy = dto.createdBy,
        members = dto.members,
        currency = dto.currency.ifBlank { "EGP" }
    )
}

fun Group.toDto(): GroupDto =
    GroupDto(name = name, createdAt = createdAt, createdBy = createdBy, members = members, currency = currency)
