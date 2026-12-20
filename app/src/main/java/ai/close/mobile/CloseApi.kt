package ai.close.mobile

import androidx.compose.runtime.*

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

import org.json.JSONArray
import org.json.JSONObject

import java.io.InputStream
import java.net.URL

import javax.net.ssl.HttpsURLConnection

class CloseApi {

    companion object {

        private const val BASE_URL = ""

        private const val MAX_RESPONSE_SIZE =
            4 * 1024 * 1024
    }

    private var token = ""

    var email by mutableStateOf("")
        private set

    var owner by mutableStateOf(false)
        private set

    var connected by mutableStateOf(false)
        private set

    var licenseStatus by mutableStateOf(
        "Лицензия не проверена"
    )
        private set

    val configured: Boolean
        get() = BASE_URL.startsWith("https://")

    private fun checkServer() {

        if (!configured) {

            throw IllegalStateException(
                "Сервер closeAI ещё не подключён."
            )
        }
    }

    private fun readLimited(
        stream: InputStream
    ): String {

        return stream.bufferedReader(
            Charsets.UTF_8
        ).use { reader ->

            val buffer = CharArray(4096)

            val result = StringBuilder()

            while (true) {

                val n = reader.read(buffer)

                if (n < 0) break

                if (
                    result.length + n >
                    MAX_RESPONSE_SIZE
                ) {

                    throw IllegalStateException(
                        "Слишком большой ответ сервера."
                    )
                }

                result.append(
                    buffer,
                    0,
                    n
                )
            }

            result.toString()
        }
    }

    private suspend fun request(
        path: String,
        body: JSONObject,
        authorized: Boolean = false
    ): JSONObject = withContext(Dispatchers.IO) {

        checkServer()

        if (authorized && token.isBlank()) {

            throw IllegalStateException(
                "Необходим вход в аккаунт."
            )
        }

        val connection = URL(
            BASE_URL.trimEnd('/') + path
        ).openConnection() as HttpsURLConnection

        try {

            connection.requestMethod = "POST"

            connection.connectTimeout = 15000

            connection.readTimeout = 120000

            connection.instanceFollowRedirects = false

            connection.doOutput = true

            connection.setRequestProperty(
                "Content-Type",
                "application/json; charset=utf-8"
            )

            connection.setRequestProperty(
                "Accept",
                "application/json"
            )

            if (authorized) {

                connection.setRequestProperty(
                    "Authorization",
                    "Bearer $token"
                )
            }

            val payload = body
                .toString()
                .toByteArray(Charsets.UTF_8)

            connection.setFixedLengthStreamingMode(
                payload.size
            )

            connection.outputStream.use {
                it.write(payload)
            }

            val status = connection.responseCode

            val stream = if (status in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }

            val content = stream?.let {
                readLimited(it)
            } ?: ""

            val json = try {

                JSONObject(content)

            } catch (error: Exception) {

                throw IllegalStateException(
                    "Некорректный ответ сервера: HTTP $status"
                )
            }

            if (status !in 200..299) {

                throw IllegalStateException(
                    json.optString(
                        "error",
                        "Ошибка HTTP $status"
                    ).take(500)
                )
            }

            json

        } finally {

            connection.disconnect()
        }
    }

    suspend fun login(
        email: String,
        password: String
    ) {

        val response = request(
            "/auth/login",

            JSONObject()
                .put("email", email)
                .put("password", password)
        )

        val receivedToken = response.getString(
            "access_token"
        )

        require(receivedToken.isNotBlank()) {
            "Сервер не вернул токен."
        }

        token = receivedToken

        this.email = response.getString("email")

        owner = response.optBoolean(
            "owner",
            false
        )

        licenseStatus = response.optString(
            "license",
            "Не активирована"
        )

        connected = true
    }

    suspend fun register(
        email: String,
        password: String
    ): String {

        require(password.length >= 8) {
            "Минимум 8 символов в пароле."
        }

        val response = request(
            "/auth/register",

            JSONObject()
                .put("email", email)
                .put("password", password)
        )

        return response.getString("message")
    }

    suspend fun activate(
        key: String
    ) {

        require(key.length in 8..200) {
            "Неверная длина ключа."
        }

        val response = request(
            "/licenses/activate",

            JSONObject()
                .put("key", key),

            authorized = true
        )

        licenseStatus = response.getString(
            "license"
        )
    }

    suspend fun chat(
        history: List<ChatMessage>,
        mode: String
    ): String {

        val messages = JSONArray()

        history.takeLast(30).forEach { item ->

            messages.put(
                JSONObject()
                    .put(
                        "role",
                        if (item.fromUser) {
                            "user"
                        } else {
                            "assistant"
                        }
                    )
                    .put("content", item.text)
            )
        }

        val response = request(
            "/chat",

            JSONObject()
                .put("mode", mode)
                .put("messages", messages),

            authorized = true
        )

        return response.getString("answer")
    }

    suspend fun createLicenses(
        duration: String,
        count: Int
    ): List<String> {

        require(owner) {
            "Нет прав администратора."
        }

        require(count in 1..20) {
            "Допустимо от 1 до 20 ключей."
        }

        val response = request(
            "/admin/licenses",

            JSONObject()
                .put("duration", duration)
                .put("count", count),

            authorized = true
        )

        val keys = response.getJSONArray(
            "keys"
        )

        require(keys.length() == count) {
            "Сервер вернул неверное количество ключей."
        }

        return List(keys.length()) { index ->
            keys.getString(index)
        }
    }

    fun logout() {

        token = ""

        email = ""

        owner = false

        connected = false

        licenseStatus = "Лицензия не проверена"
    }
}