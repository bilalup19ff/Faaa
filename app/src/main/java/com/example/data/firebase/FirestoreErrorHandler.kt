package com.example.data.firebase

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

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser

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

fun Throwable.toFriendlyMessage(fallback: String = "Operation failed. Please try again."): String {
    val firestoreError = generateSequence(this) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    val raw = firestoreError?.message ?: message ?: return fallback
    return when {
        firestoreError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
            raw.contains("PERMISSION_DENIED", ignoreCase = true) -> {
            if (FirebaseAuth.getInstance().currentUser == null) {
                "Session expired. Please sign in with Google again."
            } else {
                "$fallback — Please tap Retry Sync or re-sign in if it persists."
            }
        }
        firestoreError?.code == FirebaseFirestoreException.Code.NOT_FOUND ||
            raw.contains("NOT_FOUND", ignoreCase = true) ->
            "Initializing your account data. Please tap Retry or try again in a second."
        raw.contains("UNAVAILABLE", ignoreCase = true) ->
            "Network unavailable. Check your internet connection."
        raw.contains("Quota exceeded", ignoreCase = true) ->
            "Daily database quota reached. Please try again tomorrow."
        else -> raw
    }
}
