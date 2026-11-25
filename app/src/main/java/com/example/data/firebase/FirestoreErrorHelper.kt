package com.example.data.firebase

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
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

fun handleFirestoreError(exception: Exception, operationType: OperationType, path: String?): String {
    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
        }
    } ?: emptyList()

    val uidSuffix = currentUser?.uid?.takeIf { it.isNotBlank() }?.let { "***${it.takeLast(4)}" }

    val authInfoJson = JSONObject().apply {
        put("authenticated", currentUser != null)
        put("userIdMasked", uidSuffix)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", exception.message ?: exception.javaClass.simpleName)
        put("operationType", operationType.value)
        put("path", path?.let { sanitizePath(it) })
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

private fun sanitizePath(path: String): String {
    val segments = path.split("/")
    return if (segments.size >= 2 && segments[0] == "users" && segments[1].isNotBlank()) {
        val maskedUid = "***${segments[1].takeLast(4)}"
        (listOf("users", maskedUid) + segments.drop(2)).joinToString("/")
    } else {
        path
    }
}
