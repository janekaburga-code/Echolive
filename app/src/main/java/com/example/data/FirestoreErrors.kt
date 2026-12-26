package com.example.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?,
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = try {
        FirebaseAuth.getInstance()
    } catch (_: Exception) {
        null
    }
    val currentUser = auth?.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

fun friendlyErrorMessage(exception: Throwable?): String {
    if (exception == null) return "Beklenmeyen bir hata oluştu."
    val causes = generateSequence(exception) { it.cause }
    val fsError = causes.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
    val raw = fsError?.message ?: exception.localizedMessage ?: exception.message ?: ""
    return when {
        raw.contains("PERMISSION_DENIED", ignoreCase = true) ->
            "Bu işlem için yetkiniz bulunmuyor."
        raw.contains("UNAUTHENTICATED", ignoreCase = true) ->
            "Oturum doğrulanamadı. Lütfen çıkış yapıp tekrar Google ile giriş yapın."
        raw.contains("UNAVAILABLE", ignoreCase = true) ||
            raw.contains("offline", ignoreCase = true) ||
            raw.contains("DEADLINE_EXCEEDED", ignoreCase = true) ->
            "İnternet bağlantısı kurulamadı. Lütfen tekrar deneyin."
        raw.contains("transactions require all reads", ignoreCase = true) ->
            "Hesap kurulumu sırasında bir işlem hatası oluştu. Lütfen tekrar deneyin."
        raw.contains("Quota", ignoreCase = true) ->
            "Günlük veritabanı kullanım kotası doldu."
        raw.isNotBlank() -> raw
        else -> "İşlem tamamlanamadı."
    }
}
