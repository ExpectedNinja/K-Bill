package com.kbill.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class SyncPushChange(
    val tableName: String,
    val recordUuid: String,
    val data: JSONObject,
    val updTimestamp: String,
    val deletedYn: Int
)

data class SyncRemoteRecord(
    val tableName: String,
    val recordUuid: String,
    val data: JSONObject,
    val version: Long,
    val updTimestamp: String,
    val deletedYn: Int
)

data class CloudSyncResult(
    val pushed: Int,
    val pulled: Int,
    val serverVersion: Long
)

object CloudSyncClient {

    fun normalizeWorkerUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        require(trimmed.isNotEmpty()) { "Enter Cloudflare Worker URL (e.g. https://k-bill-sync.yourname.workers.dev)" }
        return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    private fun requestJson(
        urlStr: String,
        method: String,
        body: JSONObject? = null,
        token: String? = null
    ): JSONObject {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 10000
            readTimeout = 20000
            setRequestProperty("Content-Type", "application/json")
            if (!token.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $token")
            }
            if (body != null) {
                doOutput = true
            }
        }
        try {
            if (body != null) {
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            val json = if (text.isNotBlank()) JSONObject(text) else JSONObject()
            if (code !in 200..299) {
                val err = json.optString("error", "HTTP $code")
                throw IllegalStateException(err)
            }
            return json
        } finally {
            conn.disconnect()
        }
    }

    suspend fun authenticate(
        workerUrlInput: String,
        isRegister: Boolean,
        emailOrPhone: String,
        password: String,
        businessName: String
    ): Result<CloudSyncConfig> = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizeWorkerUrl(workerUrlInput)
            val idTrim = emailOrPhone.trim()
            val isEmail = idTrim.contains("@")
            val body = JSONObject().apply {
                if (isEmail) put("email", idTrim) else put("phone", idTrim)
                put("identifier", idTrim)
                put("password", password)
                if (isRegister) {
                    put("business_name", businessName.ifBlank { "K-Bill Cable" })
                    put("business_type", "cable")
                }
            }
            val endpoint = if (isRegister) "$base/api/auth/register" else "$base/api/auth/login"
            val res = requestJson(endpoint, "POST", body)
            val token = res.getString("token")
            val user = res.optJSONObject("user")
            CloudSyncConfig(
                workerUrl = base,
                authToken = token,
                userEmail = user?.optString("email")?.ifBlank { user.optString("phone") }.orEmpty().ifBlank { idTrim },
                businessName = user?.optString("business_name").orEmpty().ifBlank { businessName },
                lastSyncVersion = 0L,
                lastSyncAt = ""
            )
        }
    }

    suspend fun syncNow(repo: KBillRepository): Result<CloudSyncResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cfg = repo.getCloudSyncConfig()
            require(cfg.isSignedIn) { "Sign in to Cloud Sync first" }
            val base = normalizeWorkerUrl(cfg.workerUrl)

            val dirty = repo.collectDirtyChanges()
            var pushed = 0
            if (dirty.isNotEmpty()) {
                val arr = JSONArray()
                for (c in dirty) {
                    arr.put(
                        JSONObject().apply {
                            put("table_name", c.tableName)
                            put("record_uuid", c.recordUuid)
                            put("data", c.data)
                            put("upd_timestamp", c.updTimestamp)
                            put("deleted_yn", c.deletedYn)
                        }
                    )
                }
                val pushRes = requestJson(
                    urlStr = "$base/api/sync/push",
                    method = "POST",
                    body = JSONObject().put("changes", arr),
                    token = cfg.authToken
                )
                pushed = pushRes.optInt("synced", dirty.size)
                repo.markChangesSynced(dirty.map { it.tableName to it.recordUuid })
            }

            val pullRes = requestJson(
                urlStr = "$base/api/sync/pull?since_version=${cfg.lastSyncVersion}",
                method = "GET",
                token = cfg.authToken
            )
            val serverVer = pullRes.optLong("server_version", cfg.lastSyncVersion)
            val recArr = pullRes.optJSONArray("records") ?: JSONArray()
            val remoteRecords = ArrayList<SyncRemoteRecord>(recArr.length())
            for (i in 0 until recArr.length()) {
                val item = recArr.optJSONObject(i) ?: continue
                remoteRecords.add(
                    SyncRemoteRecord(
                        tableName = item.getString("table_name"),
                        recordUuid = item.getString("record_uuid"),
                        data = item.optJSONObject("data") ?: JSONObject(),
                        version = item.optLong("version", serverVer),
                        updTimestamp = item.optString("upd_timestamp", ""),
                        deletedYn = item.optInt("deleted_yn", 0)
                    )
                )
            }
            val pulled = repo.applyRemoteChanges(remoteRecords, serverVer)
            CloudSyncResult(pushed = pushed, pulled = pulled, serverVersion = serverVer)
        }
    }
}
