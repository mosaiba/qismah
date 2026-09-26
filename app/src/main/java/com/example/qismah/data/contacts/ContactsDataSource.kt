package com.example.qismah.data.contacts

import android.content.Context
import android.provider.ContactsContract
import androidx.compose.runtime.Immutable
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/** جهة اتصال من دفتر الهاتف (قد تحمل بريداً و/أو أرقام هواتف). */
@Immutable
data class DeviceContact(
    val name: String,
    val emails: List<String> = emptyList(),
    /** الأرقام الخام كما في الدفتر (للعرض) */
    val phones: List<String> = emptyList(),
    /** الأرقام المطبعة E.164 (للمطابقة) */
    val phonesE164: List<String> = emptyList()
)

/**
 * قراءة جهات الاتصال (الأسماء + البريد + أرقام الهواتف) مدمجة برقم الجهة.
 * يتطلب صلاحية READ_CONTACTS (تُطلب وقت التشغيل قبل الاستدعاء).
 */
@Singleton
class ContactsDataSource @Inject constructor(
    @ApplicationContext private val context: Context
) {
    suspend fun loadContacts(): List<DeviceContact> = withContext(Dispatchers.IO) {
        val names = mutableMapOf<String, String>()
        val emails = mutableMapOf<String, MutableSet<String>>()
        val phones = mutableMapOf<String, MutableSet<String>>()
        runCatching {
            val cr = context.contentResolver
            // البريد
            cr.query(
                ContactsContract.CommonDataKinds.Email.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Email.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Email.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Email.ADDRESS
                ),
                null, null, null
            )?.use { c ->
                val idIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Email.CONTACT_ID)
                val nameIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Email.DISPLAY_NAME)
                val emailIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Email.ADDRESS)
                while (c.moveToNext()) {
                    val id = c.getString(idIdx) ?: continue
                    c.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { names[id] = it }
                    val email = c.getString(emailIdx)?.trim().orEmpty()
                    if (email.contains("@")) {
                        emails.getOrPut(id) { mutableSetOf() } += email
                    }
                }
            }
            // الهواتف
            cr.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                ),
                null, null, null
            )?.use { c ->
                val idIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (c.moveToNext()) {
                    val id = c.getString(idIdx) ?: continue
                    c.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let {
                        names.putIfAbsent(id, it)
                    }
                    val num = c.getString(numIdx)?.trim().orEmpty()
                    if (num.length >= 7) {
                        phones.getOrPut(id) { mutableSetOf() } += num
                    }
                }
            }
        }
        val ids = (names.keys + emails.keys + phones.keys).distinct()
        // التطبيع بدولة الشريحة أولاً — يفهم الأرقام المحلية بلا مفتاح.
        val preferred = com.example.qismah.core.phone.PhoneUtils.detectRegion(context)
        ids.mapNotNull { id ->
            val e = emails[id].orEmpty().toList()
            val p = phones[id].orEmpty().toList()
            if (e.isEmpty() && p.isEmpty()) return@mapNotNull null
            DeviceContact(
                name = names[id] ?: e.firstOrNull()?.substringBefore("@") ?: p.first(),
                emails = e,
                phones = p,
                phonesE164 = p.mapNotNull {
                    com.example.qismah.core.phone.PhoneUtils.toE164Smart(it, preferred)
                }.distinct()
            )
        }.sortedBy { it.name }
    }
}
