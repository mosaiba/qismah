package com.example.qismah.presentation.auth

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qismah.R
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * زر "المتابعة باستخدام Google".
 * يفتح نافذة اختيار حساب Google ثم يعيد الـ ID token عبر [onToken].
 * يحتاج Web Client ID (يُولّد تلقائياً في R.string.default_web_client_id
 * من google-services.json بعد تفعيل مزود Google).
 */
@Composable
fun GoogleSignInButton(
    onToken: (String) -> Unit,
    loading: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var localError by remember { mutableStateOf<String?>(null) }

    val webClientId = remember {
        runCatching { context.getString(R.string.default_web_client_id) }.getOrNull()
    }
    val misconfigured = webClientId.isNullOrBlank()

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val token = task.getResult(ApiException::class.java)?.idToken
            if (token != null) {
                localError = null
                onToken(token)
            } else {
                localError = "فشل الدخول عبر Google — حاول مجدداً"
            }
        } catch (e: ApiException) {
            localError = when (e.statusCode) {
                CommonStatusCodes.CANCELED -> null // المستخدم ألغى — لا رسالة
                10 -> "خطأ إعداد Google (رمز 10): تأكد من إضافة SHA-1 وتحديث google-services.json"
                else -> "فشل الدخول عبر Google — حاول مجدداً"
            }
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth()
    ) {
        HorizontalDivider(Modifier.weight(1f))
        Text(
            text = "أو",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        HorizontalDivider(Modifier.weight(1f))
    }
    Spacer(Modifier.height(8.dp))
    // لاختيار حساب في كل مرة (تعدد الحسابات): نسجل خروج عميل Google أولاً
    // فيظهر منتقي الحسابات دائماً بدل الدخول الصامت بآخر حساب.
    val buttonScope = rememberCoroutineScope()
    OutlinedButton(
        onClick = {
            if (misconfigured) {
                localError = "إعداد Google ناقص — فعّل مزود Google وحدّث google-services.json"
                return@OutlinedButton
            }
            val activity = context as? Activity ?: return@OutlinedButton
            val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(webClientId!!)
                .requestEmail()
                .build()
            val client = GoogleSignIn.getClient(activity, gso)
            buttonScope.launch {
                runCatching { client.signOut().await() }
                launcher.launch(client.signInIntent)
            }
        },
        enabled = !loading,
        modifier = Modifier.fillMaxWidth()
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.padding(end = 8.dp),
                strokeWidth = 2.dp
            )
        } else {
            Text(
                text = "G",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(8.dp))
        }
        Text("المتابعة باستخدام Google")
    }
    if (localError != null) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = localError!!,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
