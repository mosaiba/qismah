package com.example.qismah.data.remote.dto

import com.example.qismah.domain.model.User
import com.google.firebase.firestore.DocumentSnapshot

/**
 * DTO لمستند users. الحقول تطابق الـ Domain 1:1.
 * الـ ID هو نفسه Document ID.
 */
data class UserDto(
    val name: String = "",
    val email: String = "",
    val avatarUrl: String = "",
    val phone: String = "",
    val friends: List<String> = emptyList()
)

fun DocumentSnapshot.toUser(): User? {
    val dto = toObject(UserDto::class.java) ?: return null
    return User(id = id, name = dto.name, email = dto.email, avatarUrl = dto.avatarUrl, phone = dto.phone, friends = dto.friends)
}

fun User.toDto(): UserDto = UserDto(name = name, email = email, avatarUrl = avatarUrl, phone = phone, friends = friends)
