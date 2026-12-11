package com.garyflix.tv

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class Resp(val code: Int, val body: String) {
    val ok: Boolean get() = code in 200..299
}

object Net {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    /** Llamada bloqueante: usar siempre desde Dispatchers.IO. code = 0 si no hay conexión. */
    fun call(method: String, url: String, json: JSONObject? = null, token: String? = null): Resp {
        return try {
            val b = Request.Builder().url(url).header("Accept", "application/json")
            if (token != null) b.header("Authorization", "Bearer $token")
            val body = json?.toString()?.toRequestBody("application/json".toMediaType())
            when (method) {
                "GET" -> b.get()
                "DELETE" -> b.delete(body)
                else -> b.method(method, body ?: "".toRequestBody())
            }
            client.newCall(b.build()).execute().use { Resp(it.code, it.body?.string().orEmpty()) }
        } catch (e: Exception) {
            Resp(0, e.message ?: "Sin conexión")
        }
    }

    fun callRaw(method: String, url: String, bytes: ByteArray, contentType: String, fileName: String, token: String? = null): Resp {
        return try {
            val body = bytes.toRequestBody(contentType.toMediaType())
            val b = Request.Builder().url(url).header("Accept", "application/json")
                .header("X-Filename", fileName.take(120)).method(method, body)
            if (token != null) b.header("Authorization", "Bearer $token")
            client.newCall(b.build()).execute().use { Resp(it.code, it.body?.string().orEmpty()) }
        } catch (e: Exception) { Resp(0, e.message ?: "Sin conexión") }
    }

}
