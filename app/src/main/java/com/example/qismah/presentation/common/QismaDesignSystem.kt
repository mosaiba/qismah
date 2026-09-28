package com.example.qismah.presentation.common

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.qismah.ui.theme.CreditContainerDark
import com.example.qismah.ui.theme.CreditContainerLight
import com.example.qismah.ui.theme.CreditDark
import com.example.qismah.ui.theme.CreditLight
import com.example.qismah.ui.theme.DebtContainerDark
import com.example.qismah.ui.theme.DebtContainerLight
import com.example.qismah.ui.theme.DebtDark
import com.example.qismah.ui.theme.DebtLight
import com.example.qismah.ui.theme.OnCreditContainerDark
import com.example.qismah.ui.theme.OnCreditContainerLight
import com.example.qismah.ui.theme.OnDebtContainerDark
import com.example.qismah.ui.theme.OnDebtContainerLight

/** ── توكنز الحركة والمسافات الموحدة ── */
object QismaMotion {
    const val FAST = 150
    const val MEDIUM = 300
    const val SLOW = 450
    fun <T> easeFast() = tween<T>(FAST, easing = FastOutSlowInEasing)
    fun <T> easeMedium() = tween<T>(MEDIUM, easing = FastOutSlowInEasing)
}

object QismaSpacing {
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 12.dp
    val lg: Dp = 16.dp
    val xl: Dp = 24.dp
}

/** ── ألوان الرصيد حسب الثيم (تباين >= 4.5) ── */
@Composable
fun balanceTextColor(amount: Double): Color {
    val dark = isSystemInDarkTheme()
    return when {
        amount > 0.009 -> if (dark) CreditDark else CreditLight
        amount < -0.009 -> if (dark) DebtDark else DebtLight
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}

@Composable
fun balanceContainer(amount: Double): Pair<Color, Color> {
    val dark = isSystemInDarkTheme()
    return when {
        amount > 0.009 -> (if (dark) CreditContainerDark else CreditContainerLight) to
            (if (dark) OnCreditContainerDark else OnCreditContainerLight)
        amount < -0.009 -> (if (dark) DebtContainerDark else DebtContainerLight) to
            (if (dark) OnDebtContainerDark else OnDebtContainerLight)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh to
            MaterialTheme.colorScheme.onSurfaceVariant
    }
}

/** ── شارة رصيد (Pill) موحدة: +١٠٠ ج.م / −٥٠ ج.م / مصفّى ── */
@Composable
fun BalancePill(
    amount: Double,
    currency: String,
    settledLabel: String = "مصفّى",
    modifier: Modifier = Modifier
) {
    val (bg, fg) = balanceContainer(amount)
    val text = if (kotlin.math.abs(amount) < 0.009) settledLabel
    else formatSignedMoney(amount, currency)
    Surface(
        color = bg,
        contentColor = fg,
        shape = RoundedCornerShape(50),
        modifier = modifier.semantics {
            contentDescription = text
        }
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

/** ── عنوان قسم موحد ── */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

/** ── حقل بحث موحد (ثابت فوق القائمة — لا يقفز مع السكرول) ── */
@Composable
fun QismaSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(hint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = {
            Icon(Icons.Filled.Search, contentDescription = null)
        },
        singleLine = true,
        shape = RoundedCornerShape(50),
        modifier = modifier.fillMaxWidth()
    )
}

/** ── أفاتار مجموعة بتدرج ثابت من الاسم (يكسر الرتابة البصرية) ── */
@Composable
fun GroupAvatar(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    /** Group cover: shown cropped to circle, initials on blank/broken URL. */
    coverUrl: String = ""
) {
    val gradients = rememberGroupGradient(name)
    val initials = remember(name) { avatarInitials(name) }
    val context = LocalContext.current
    val px = with(LocalDensity.current) { size.roundToPx().coerceAtLeast(48) }
    val imageModel = remember(coverUrl, px, context) {
        if (coverUrl.isBlank()) null
        else ImageRequest.Builder(context)
            .data(coverUrl)
            .size(px, px)
            .memoryCacheKey("$coverUrl-$px")
            .crossfade(true)
            .build()
    }
    var loadFailed by remember(coverUrl) { mutableStateOf(false) }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(gradients)),
        contentAlignment = Alignment.Center
    ) {
        if (imageModel != null && !loadFailed) {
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
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun rememberGroupGradient(name: String): List<Color> {
    // Actually remembered: previously misnamed, allocated List<Color> per avatar per recomposition.
    return remember(name) {
        val idx = (name.hashCode() and Int.MAX_VALUE) % 5
        // أزواج داكنة ثابتة في الثيمين — في الداكن ألوان الـ scheme فاتحة
        // (primary نعناعي) والنص الأبيض عليها يفشل التباين، لذا لا نستخدمها هنا.
        when (idx) {
            0 -> listOf(Color(0xFF0B5D45), Color(0xFF2F5468))
            1 -> listOf(Color(0xFF0B5D45), Color(0xFF1E7A5A))
            2 -> listOf(Color(0xFF2F5468), Color(0xFF0B5D45))
            3 -> listOf(Color(0xFF5F470B), Color(0xFF0B5D45))
            else -> listOf(Color(0xFF3F5A4D), Color(0xFF0B5D45))
        }
    }
}

/** ── بطاقة ملخص (Hero) بتدرج خفيف للوحة المجموعات ── */
@Composable
fun SummaryHeroCard(
    totalLabel: String,
    totalValue: String,
    balanceLabel: String,
    balanceAmount: Double,
    currency: String,
    membersLabel: String? = null,
    /** غلاف المجموعة (اختياري): صورة 2:1 خلف النص مع تعتيم للقراءة. */
    coverUrl: String = "",
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = scheme.primaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            scheme.primaryContainer,
                            scheme.primaryContainer.copy(alpha = 0.55f)
                        )
                    )
                )
        ) {
            if (coverUrl.isNotBlank()) {
                coil.compose.AsyncImage(
                    model = coverUrl,
                    contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                // Scrim so the totals stay readable over any photo.
                Box(
                    modifier = Modifier.matchParentSize().background(
                        Brush.verticalGradient(
                            listOf(
                                androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.55f),
                                androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.25f)
                            )
                        )
                    )
                )
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = totalLabel,
                        style = MaterialTheme.typography.titleLarge,
                        color = if (coverUrl.isBlank()) scheme.onPrimaryContainer.copy(alpha = 0.75f)
                        else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f)
                    )
                    Text(
                        text = totalValue,
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (coverUrl.isBlank()) scheme.onPrimaryContainer
                        else androidx.compose.ui.graphics.Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = balanceLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (coverUrl.isBlank()) scheme.onPrimaryContainer.copy(alpha = 0.85f)
                            else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.9f)
                        )
                        BalancePill(amount = balanceAmount, currency = currency)
                    }
                    if (membersLabel != null) {
                        Text(
                            text = membersLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (coverUrl.isBlank()) scheme.onPrimaryContainer.copy(alpha = 0.7f)
                            else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }
    }
}

/** ── أيقونة تصنيف داخل حاوية ملوّنة (للنفقات) ── */
@Composable
fun CategoryIconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(size * 0.55f)
        )
    }
}

/** ── اهتزاز لمسي خفيف عند الضغط على عناصر مهمة ── */
@Composable
fun rememberTapHaptic(): () -> Unit {
    val haptic = LocalHapticFeedback.current
    return { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
}

/** وصف دلالي سريع للأزرار الأيقونية. */
fun Modifier.qismaRoleDescription(desc: String): Modifier = semantics {
    role = Role.Button
    contentDescription = desc
}
