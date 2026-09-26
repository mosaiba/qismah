package com.example.qismah.ui.theme

import androidx.compose.ui.graphics.Color

// ── العلامة التجارية: أخضر فيروزي (Splitwise-like) ──
val QismaPrimaryLight = Color(0xFF0B6B4E)
val QismaOnPrimaryLight = Color(0xFFFFFFFF)
val QismaPrimaryContainerLight = Color(0xFFB4E8D2)
val QismaOnPrimaryContainerLight = Color(0xFF04281E)
val QismaSecondaryLight = Color(0xFF3F5A4D)
val QismaTertiaryLight = Color(0xFF335C78)
// نمط fintech الموثق: صفحة نعناعية مشبعة + كروت بيضاء مسطحة بلا حدود.
// الفصل البصري يجي من فرق اللون بين الصفحة والكارت الأبيض.
val QismaSurfaceLight = Color(0xFFD9E9DF)
val QismaSurfaceContainerLowLight = Color(0xFFFFFFFF)
val QismaSurfaceContainerLight = Color(0xFFE9F3EE)
val QismaSurfaceContainerHighLight = Color(0xFFDCE9E2)

val QismaPrimaryDark = Color(0xFF7BDDB8)
val QismaOnPrimaryDark = Color(0xFF003826)
val QismaPrimaryContainerDark = Color(0xFF00513A)
val QismaOnPrimaryContainerDark = Color(0xFFB8EDD8)
val QismaSecondaryDark = Color(0xFFB2CCC0)
val QismaTertiaryDark = Color(0xFFA3CDF0)
val QismaSurfaceDark = Color(0xFF0E1513)
val QismaSurfaceContainerLowDark = Color(0xFF18211E)
val QismaSurfaceContainerDark = Color(0xFF1F2926)
val QismaSurfaceContainerHighDark = Color(0xFF2A3632)

// ── ألوان دلالية للأرصدة (مقروءة على الفاتح والداكن) ──
/** رصيد دائن (له فلوس) — فاتح */
val CreditLight = Color(0xFF1B7A3D)
val CreditContainerLight = Color(0xFFD6F0DD)
val OnCreditContainerLight = Color(0xFF0A3A1D)

/** رصيد دائن — داكن (مفتّح للتباين >= 4.5) */
val CreditDark = Color(0xFF7BDFA0)
val CreditContainerDark = Color(0xFF0F4A24)
val OnCreditContainerDark = Color(0xFFD6F0DD)

/** رصيد مدين (عليه فلوس) — فاتح */
val DebtLight = Color(0xFFB3261E)
val DebtContainerLight = Color(0xFFF9DEDC)
val OnDebtContainerLight = Color(0xFF410E0B)

/** رصيد مدين — داكن */
val DebtDark = Color(0xFFFFB4AB)
val DebtContainerDark = Color(0xFF601410)
val OnDebtContainerDark = Color(0xFFF9DEDC)

/** أسماء متوافقة مع الاستخدام القديم (الوضع الفاتح افتراضياً). */
val Credit = CreditLight
val Debt = DebtLight
