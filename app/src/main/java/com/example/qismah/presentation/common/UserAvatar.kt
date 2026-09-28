package com.example.qismah.presentation.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest

/**
 * أفاتار دائري: صورة الحساب (مثل صورة Google — مجانية بلا رفع) أو الأحرف الأولى.
 * لون الخلفية ثابت لكل اسم (يقلل الرتابة) مع حلقة رفيعة للتباين.
 */
@Composable
fun UserAvatar(
    name: String,
    avatarUrl: String,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    /** Local preview (picked but not yet uploaded) — wins over URL/initials. */
    preview: androidx.compose.ui.graphics.ImageBitmap? = null
) {
    val container = avatarColor(name)
    val context = LocalContext.current
    // Size avatar request to actual dp size: avoids decoding full-res Google photo into 40dp circle.
    val px = with(LocalDensity.current) { size.roundToPx().coerceAtLeast(48) }
    val imageModel = remember(avatarUrl, px, context) {
        if (avatarUrl.isBlank()) null
        else ImageRequest.Builder(context)
            .data(avatarUrl)
            .size(px, px)
            .memoryCacheKey("$avatarUrl-$px")
            .crossfade(true)
            .build()
    }
    val initials = remember(name) { avatarInitials(name) }
    // Broken/stale URLs (e.g. expired Google photo) must fall back to
    // initials instead of a blank circle — the reported "no letters" bug.
    var loadFailed by remember(avatarUrl) { mutableStateOf(false) }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(container)
            .borderAvatar(),
        contentAlignment = Alignment.Center
    ) {
        if (preview != null) {
            Image(
                bitmap = preview,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize().clip(CircleShape)
            )
        } else if (imageModel != null && !loadFailed) {
            AsyncImage(
                model = imageModel,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onSuccess = { loadFailed = false },
                onError = { loadFailed = true },
                modifier = Modifier.matchParentSize().clip(CircleShape)
            )
        } else {
            Text(
                text = initials,
                style = if (size >= 48.dp) MaterialTheme.typography.headlineSmall
                else MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun avatarColor(name: String): androidx.compose.ui.graphics.Color {
    val scheme = MaterialTheme.colorScheme
    if (name.isBlank()) return scheme.primaryContainer
    val idx = (name.trim().hashCode() and Int.MAX_VALUE) % 4
    return when (idx) {
        0 -> scheme.primaryContainer
        1 -> scheme.secondaryContainer
        2 -> scheme.tertiaryContainer
        else -> scheme.surfaceContainerHigh
    }
}

private fun Modifier.borderAvatar(): Modifier = this.then(
    Modifier.border(
        width = 1.dp,
        color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.35f),
        shape = CircleShape
    )
)
