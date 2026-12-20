package ai.close.mobile

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*

import androidx.compose.material3.*

import androidx.compose.runtime.*

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.*

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun AccountScreen(
    api: CloseApi,
    onLogout: () -> Unit
) {

    val design = LocalDesign.current

    val scope = rememberCoroutineScope()

    var email by remember {
        mutableStateOf("")
    }

    var password by remember {
        mutableStateOf("")
    }

    var license by remember {
        mutableStateOf("")
    }

    var message by remember {
        mutableStateOf("")
    }

    var busy by remember {
        mutableStateOf(false)
    }

    fun perform(
        operation: suspend () -> String
    ) {

        if (busy) return

        busy = true

        message = ""

        scope.launch {

            try {
                message = operation()

            } catch (error: CancellationException) {
                throw error

            } catch (error: Exception) {

                message = error.message
                    ?: "Не удалось выполнить запрос"

            } finally {
                busy = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(
                rememberScrollState()
            )
            .padding(20.dp),

        verticalArrangement =
            Arrangement.spacedBy(18.dp)
    ) {

        CloseTitle(
            "Аккаунт",
            "Управление доступом closeAI"
        )

        GlassCard(
            modifier = Modifier.fillMaxWidth()
        ) {

            Row(
                verticalAlignment =
                    Alignment.CenterVertically
            ) {

                CloseLogo(62.dp)

                Spacer(Modifier.width(15.dp))

                Column {

                    Text(
                        if (api.connected) {
                            api.email
                        } else {
                            "Гостевой режим"
                        },

                        color = design.foreground,
                        fontSize = 17.sp
                    )

                    Spacer(Modifier.height(5.dp))

                    Text(
                        api.licenseStatus,
                        color = design.secondary,
                        fontSize = 14.sp
                    )
                }
            }
        }

        if (!api.connected) {

            GlassCard(
                modifier = Modifier.fillMaxWidth()
            ) {

                CloseField(
                    value = email,
                    label = "Электронная почта"
                ) {
                    email = it
                }

                Spacer(Modifier.height(12.dp))

                CloseField(
                    value = password,
                    label = "Пароль",
                    password = true
                ) {
                    password = it
                }

                Spacer(Modifier.height(20.dp))

                CloseButton(
                    title = "Войти",
                    enabled = !busy &&
                        email.isNotBlank() &&
                        password.isNotBlank()
                ) {

                    perform {

                        api.login(
                            email.trim(),
                            password
                        )

                        password = ""

                        "Вход выполнен"
                    }
                }

                Spacer(Modifier.height(8.dp))

                TextButton(
                    onClick = {

                        perform {

                            api.register(
                                email.trim(),
                                password
                            )
                        }
                    },

                    enabled = !busy &&
                        email.isNotBlank() &&
                        password.length >= 8,

                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Создать аккаунт")
                }
            }

        } else {

            GlassCard(
                modifier = Modifier.fillMaxWidth()
            ) {

                Text(
                    "Лицензия",
                    fontSize = 20.sp,
                    color = design.foreground
                )

                Spacer(Modifier.height(12.dp))

                CloseField(
                    value = license,
                    label = "Ключ активации"
                ) {
                    license = it
                }

                Spacer(Modifier.height(18.dp))

                CloseButton(
                    title = "Активировать",
                    enabled = !busy &&
                        license.isNotBlank()
                ) {

                    perform {

                        api.activate(
                            license.trim()
                        )

                        license = ""

                        "Лицензия активирована"
                    }
                }
            }

            CloseButton(
                title = "Выйти из аккаунта",
                enabled = !busy
            ) {

                api.logout()

                onLogout()

                message = "Вы вышли из аккаунта"
            }
        }

        if (busy) {

            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (message.isNotBlank()) {

            GlassCard(
                modifier = Modifier.fillMaxWidth()
            ) {

                Text(
                    text = message,
                    color = design.foreground
                )
            }
        }

        if (!api.configured) {

            Text(
                "Сервер closeAI ещё не настроен.",
                color = design.secondary,
                fontSize = 13.sp
            )
        }
    }
}