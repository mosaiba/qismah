package com.example.qismah.core.phone

import android.content.Context
import android.telephony.TelephonyManager
import com.google.i18n.phonenumbers.PhoneNumberUtil
import java.util.Locale

/** دولة لمنتقي مفتاح الاتصال. */
data class DialCountry(
    val region: String, // YE
    val dialCode: String, // +967
    val nameAr: String // اليمن
)

/** الدول الشائعة لمستخدمي التطبيق + تجربة تلقائية لغيرها. */
val SUPPORTED_DIAL_COUNTRIES = listOf(
    DialCountry("YE", "+967", "اليمن"),
    DialCountry("SA", "+966", "السعودية"),
    DialCountry("AE", "+971", "الإمارات"),
    DialCountry("QA", "+974", "قطر"),
    DialCountry("KW", "+965", "الكويت"),
    DialCountry("OM", "+968", "عُمان"),
    DialCountry("BH", "+973", "البحرين"),
    DialCountry("EG", "+20", "مصر"),
    DialCountry("JO", "+962", "الأردن"),
    DialCountry("IQ", "+964", "العراق"),
    DialCountry("LB", "+961", "لبنان"),
    DialCountry("SY", "+963", "سوريا"),
    DialCountry("SD", "+249", "السودان")
)

/**
 * توحيد أرقام الهواتف بصيغة E.164 (+9677...) لمطابقة جهات الاتصال.
 * يتحمل الأرقام المحلية بلا مفتاح عبر: الشريحة ← الشبكة ← اللغة ← تجربة دول شائعة.
 */
object PhoneUtils {

    private val util: PhoneNumberUtil by lazy { PhoneNumberUtil.getInstance() }

    /** كشف دولة المستخدم: الشريحة أولاً (بلا صلاحيات)، ثم الشبكة، ثم اللغة، ثم اليمن. */
    fun detectRegion(context: Context): String {
        runCatching {
            val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
            tm.simCountryIso?.takeIf { it.length == 2 }?.uppercase()
                ?.let { return it }
            tm.networkCountryIso?.takeIf { it.length == 2 }?.uppercase()
                ?.let { return it }
        }
        return localeRegion()
    }

    fun localeRegion(): String {
        val country = Locale.getDefault().country?.takeIf { it.length == 2 }
        return country ?: "YE"
    }

    private fun candidateRegions(preferred: String?): List<String> {
        val base = listOfNotNull(
            preferred?.takeIf { it.length == 2 }?.uppercase(),
            localeRegion()
        )
        return (base + SUPPORTED_DIAL_COUNTRIES.map { it.region } + "YE").distinct()
    }

    /**
     * @param preferred دولة مفضلة (من المنتقي/الشريحة) — تُجرّب أولاً ثم البقية.
     * @return الرقم بصيغة E.164 أو null إن تعذر فهمه في كل الدول المرشحة.
     */
    fun toE164Smart(raw: String, preferred: String? = null): String? {
        if (raw.isBlank()) return null
        // الرقم الدولي الصريح يُفهم مباشرة مهما كانت الدولة.
        runCatching {
            val international = util.parse(raw.trim(), "ZZ")
            if (util.isPossibleNumber(international)) {
                return util.format(international, PhoneNumberUtil.PhoneNumberFormat.E164)
            }
        }
        for (region in candidateRegions(preferred)) {
            runCatching {
                val num = util.parse(raw.trim(), region)
                // isPossibleNumber (لا isValidNumber) — تساهل مقصود لزيادة المطابقة.
                if (util.isPossibleNumber(num)) {
                    return util.format(num, PhoneNumberUtil.PhoneNumberFormat.E164)
                }
            }
        }
        return null
    }

    /** توافقية: تُجرّب الدولة المعطاة ثم البقية تلقائياً. */
    fun toE164(raw: String, defaultRegion: String = localeRegion()): String? =
        toE164Smart(raw, defaultRegion)
}
