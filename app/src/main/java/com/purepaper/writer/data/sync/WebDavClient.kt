package com.purepaper.writer.data.sync

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

data class WebDavConfig(
    val serverUrl: String,
    val username: String,
    val password: String,
    val remotePath: String = "/PurePaper/",
)

class WebDavClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
) {
    private val backupFileName = "purepaper_backup.json"

    suspend fun testConnection(config: WebDavConfig): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = buildDirUrl(config)
            val request = Request.Builder()
                .url(baseUrl)
                .header("Authorization", authHeader(config))
                .header("Depth", "0")
                .method("PROPFIND", null)
                .build()

            client.newCall(request).execute().use { resp ->
                when (resp.code) {
                    in 200..299, 207 -> "连接成功（目录已存在）"
                    404 -> {
                        ensureDirectory(config)
                        "连接成功（已自动创建目录）"
                    }
                    401 -> error("账号或密码错误（401）")
                    403 -> error("无权访问该目录（403）")
                    else -> error("服务器返回异常状态码：${resp.code}")
                }
            }
        }
    }

    suspend fun uploadBackup(config: WebDavConfig, jsonContent: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                ensureDirectory(config)
                val fileUrl = buildFileUrl(config)
                val body = jsonContent.toRequestBody("application/json; charset=utf-8".toMediaType())
                val request = Request.Builder()
                    .url(fileUrl)
                    .header("Authorization", authHeader(config))
                    .put(body)
                    .build()

                client.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful && resp.code != 201 && resp.code != 204) {
                        error("上传失败（HTTP ${resp.code}）")
                    }
                }
            }
        }

    suspend fun downloadBackup(config: WebDavConfig): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val fileUrl = buildFileUrl(config)
                val request = Request.Builder()
                    .url(fileUrl)
                    .header("Authorization", authHeader(config))
                    .get()
                    .build()

                client.newCall(request).execute().use { resp ->
                    when {
                        resp.code == 404 -> error("云端尚无备份文件，请先执行一次上传")
                        resp.code == 401 -> error("认证失败（401），请检查 WebDAV 账号和应用密码")
                        !resp.isSuccessful -> error("下载失败（HTTP ${resp.code}）")
                        else -> resp.body?.string() ?: error("云端备份内容为空")
                    }
                }
            }
        }

    private fun ensureDirectory(config: WebDavConfig) {
        val dirUrl = buildDirUrl(config)
        val mkcol = Request.Builder()
            .url(dirUrl)
            .header("Authorization", authHeader(config))
            .method("MKCOL", null)
            .build()
        client.newCall(mkcol).execute().use { resp ->
            // 201 Created, 405 Method Not Allowed (already exists), 301/302 ok
            if (resp.code !in listOf(200, 201, 204, 301, 302, 405)) {
                if (resp.code == 401) error("认证失败（401）")
            }
        }
    }

    private fun authHeader(config: WebDavConfig): String =
        Credentials.basic(config.username, config.password, Charsets.UTF_8)

    private fun buildDirUrl(config: WebDavConfig): String {
        val server = config.serverUrl.trim().trimEnd('/')
        require(server.startsWith("https://") || server.startsWith("http://")) {
            "请输入完整的 WebDAV 地址（以 https:// 开头）"
        }
        val path = config.remotePath.trim().let {
            when {
                it.isEmpty() -> "/PurePaper/"
                !it.startsWith("/") -> "/$it"
                else -> it
            }
        }.let { if (it.endsWith("/")) it else "$it/" }
        return server + path
    }

    private fun buildFileUrl(config: WebDavConfig): String =
        buildDirUrl(config) + backupFileName
}
