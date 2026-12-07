package com.example.data.remote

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

fun handleFirestoreError(
    error: Throwable,
    operationType: OperationType,
    path: String?,
    auth: FirebaseAuth?,
) {
    val user = runCatching { auth?.currentUser }.getOrNull()
    val providers = JSONArray()
    user?.providerData?.forEach { info ->
        providers.put(
            JSONObject().apply {
                put("providerId", info.providerId)
                put("displayName", info.displayName)
                put("email", info.email)
                put("photoUrl", info.photoUrl?.toString())
            },
        )
    }

    val payload = JSONObject().apply {
        put("error", error.message ?: error.toString())
        put("operationType", operationType.value)
        put("path", path ?: "")
        put(
            "authInfo",
            JSONObject().apply {
                put("userId", user?.uid)
                put("email", user?.email)
                put("emailVerified", user?.isEmailVerified)
                put("isAnonymous", user?.isAnonymous)
                put("tenantId", user?.tenantId)
                put("providerInfo", providers)
            },
        )
    }
    Log.e("FirestoreError", payload.toString())
}
