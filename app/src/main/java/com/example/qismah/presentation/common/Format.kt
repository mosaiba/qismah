package com.example.qismah.presentation.common

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val arLocale: Locale get() = Locale("ar")

/** العملات المدعومة في التطبيق. */
val SUPPORTED_CURRENCIES = listOf("EGP", "SAR", "AED", "YER", "USD")

/** تسمية العملة بالعربية. */
fun currencyLabel(currency: String): String = when (currency.uppercase()) {
    "EGP" -> "جنيه مصري (ج.م.)"
    "SAR" -> "ريال سعودي (ر.س.)"
    "AED" -> "درهم إماراتي (د.إ.)"
    "YER" -> "ريال يمني (ر.ي.)"
    "USD" -> "دولار أمريكي ($)"
    else -> currency
}

/** رمز العملة المختصر للمبالغ. */
fun currencySymbol(currency: String): String = when (currency.uppercase()) {
    "EGP" -> "ج.م."
    "SAR" -> "ر.س."
    "AED" -> "د.إ."
    "YER" -> "ر.ي."
    "USD" -> "$"
    else -> currency
}

/** مبلغ منسق بالأرقام العربية: ١٬٢٥٠٫٥٠ ج.م. */
private val numberFormatHolder = ThreadLocal<NumberFormat>()
private val dateFormatHolder = ThreadLocal<SimpleDateFormat>()
private val calendarHolder = ThreadLocal<Calendar>()

private fun cachedNumberFormat(): NumberFormat {
    var f = numberFormatHolder.get()
    if (f == null) {
        f = NumberFormat.getNumberInstance(arLocale).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        numberFormatHolder.set(f)
    }
    return f
}

private fun cachedDateFormat(): SimpleDateFormat {
    var f = dateFormatHolder.get()
    if (f == null) {
        f = SimpleDateFormat("d MMMM yyyy", arLocale)
        dateFormatHolder.set(f)
    }
    return f
}

fun formatMoney(amount: Double, currency: String = "EGP"): String {
    // NumberFormat is not thread-safe: use cached per-thread instance + sync for recomposition safety.
    val number = synchronized(cachedNumberFormat()) { cachedNumberFormat().format(amount) }
    return "$number ${currencySymbol(currency)}"
}

/** مبلغ موجب/سالب بإشارة: +١٠٠٫٠٠ / −١٠٠٫٠٠ (للأرصدة). */
fun formatSignedMoney(amount: Double, currency: String = "EGP"): String {
    val sign = when {
        amount > 0.009 -> "+"
        amount < -0.009 -> "−"
        else -> ""
    }
    return "$sign${formatMoney(kotlin.math.abs(amount), currency)}"
}

/** تاريخ كامل: ٢٠ سبتمبر ٢٠٢٦ */
fun formatDate(millis: Long): String =
    synchronized(cachedDateFormat()) { cachedDateFormat().format(Date(millis)) }

/** اليوم / أمس / التاريخ الكامل. */
fun relativeDayLabel(millis: Long): String {
    var cal = calendarHolder.get()
    if (cal == null) {
        cal = Calendar.getInstance()
        calendarHolder.set(cal)
    }
    // Reuse single Calendar instance to avoid 2 allocations per row.
    cal.timeInMillis = System.currentTimeMillis()
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    val today = cal.timeInMillis
    val day = 24L * 60 * 60 * 1000
    return when {
        millis >= today -> "اليوم"
        millis >= today - day -> "أمس"
        else -> formatDate(millis)
    }
}

/** أول حرفين من الاسم للأفاتار الدائري. */
fun avatarInitials(name: String): String {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return "؟"
    // Manual scan avoids Regex + List allocation of split("\\s+").
    var firstEnd = 0
    while (firstEnd < trimmed.length && !trimmed[firstEnd].isWhitespace()) firstEnd++
    if (firstEnd >= trimmed.length) return trimmed.take(1)
    var secondStart = firstEnd
    while (secondStart < trimmed.length && trimmed[secondStart].isWhitespace()) secondStart++
    if (secondStart >= trimmed.length) return trimmed.take(1)
    return "${trimmed[0]}${trimmed[secondStart]}"
}
