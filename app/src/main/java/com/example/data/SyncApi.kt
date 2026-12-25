package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

sealed class ApiResult<out T> {
    data class Success<T>(val value: T) : ApiResult<T>()
    data class Error(val code: String, val message: String) : ApiResult<Nothing>()
}

data class PullPayload(val version: Int, val data: AppDatabase?)
data class PushPayload(val version: Int, val conflict: Boolean = false)

class SyncApi {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private suspend fun post(body: JSONObject): ApiResult<JSONObject> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(AppConstants.SYNC_URL)
                .post(body.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful && raw.isBlank()) {
                    return@withContext ApiResult.Error("http", "સર્વર ભૂલ (${response.code})")
                }
                val json = JSONObject(raw)
                if (json.has("error")) {
                    val code = json.optString("error", "error")
                    val msg = when (code) {
                        "locked" -> "ઘણી વાર ખોટો પાસવર્ડ. 15 મિનિટ પછી પ્રયત્ન કરો"
                        "auth" -> "પાસવર્ડ ખોટો છે"
                        else -> code
                    }
                    return@withContext ApiResult.Error(code, msg)
                }
                ApiResult.Success(json)
            }
        } catch (e: Exception) {
            ApiResult.Error("network", "ઇન્ટરનેટ નથી અથવા સર્વર જવાબ આપતું નથી")
        }
    }

    suspend fun checkVersion(user: String, password: String): ApiResult<Int> {
        val body = JSONObject().apply {
            put("action", "ver")
            put("user", user)
            put("pw", password)
        }
        return when (val res = post(body)) {
            is ApiResult.Success -> ApiResult.Success(res.value.optInt("v", 0))
            is ApiResult.Error -> res
        }
    }

    suspend fun pull(user: String, password: String): ApiResult<PullPayload> {
        val body = JSONObject().apply {
            put("action", "pull")
            put("user", user)
            put("pw", password)
        }
        return when (val res = post(body)) {
            is ApiResult.Success -> {
                val version = res.value.optInt("v", 0)
                val dataObj = res.value.optJSONObject("data")
                val db = dataObj?.let { DbJsonCodec.fromJson(it) }
                ApiResult.Success(PullPayload(version, db))
            }
            is ApiResult.Error -> res
        }
    }

    suspend fun push(user: String, password: String, baseVersion: Int, db: AppDatabase): ApiResult<PushPayload> {
        val body = JSONObject().apply {
            put("action", "push")
            put("user", user)
            put("pw", password)
            put("base", baseVersion)
            put("data", DbJsonCodec.toJson(db))
        }
        return when (val res = post(body)) {
            is ApiResult.Success -> {
                if (res.value.optBoolean("conflict", false)) {
                    ApiResult.Success(PushPayload(baseVersion, conflict = true))
                } else {
                    ApiResult.Success(PushPayload(res.value.optInt("v", baseVersion + 1), conflict = false))
                }
            }
            is ApiResult.Error -> res
        }
    }
}
