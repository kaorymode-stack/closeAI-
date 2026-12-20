package ai.close.mobile

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer

import androidx.compose.material3.*

import androidx.compose.runtime.*

import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun ConsoleScreen(
    api: CloseApi
) {

    val design = LocalDesign.current

    val scope = rememberCoroutineScope()

    var duration by remember {
        mutableStateOf("monthly")
    }

    var count by remember {
        mutableIntStateOf(1)
    }

    var result by remember {
        mutableStateOf("")
    }

    var busy by remember {
        mutableStateOf(false)
    }

    val plans = listOf(
        "monthly" to "1 месяц",
        "quarterly" to "3 месяца",
        "yearly" to "1 год",
        "lifetime" to "Навсегда"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(
                rememberScrollState()
            )
            .padding(20.dp),

        verticalArrangement =
            Arrangement.spacedBy(17.dp)
    ) {

        CloseTitle(
            "Console",
            "closeAI Administration"
        )

        GlassCard(
            modifier = Modifier.fillMaxWidth()
        ) {

            CloseLogo(62.dp)

            Spacer(Modifier.height(15.dp))

            Text(
                text = if (api.owner) {
                    "CREATOR"
                } else {
                    "Доступ не подтверждён"
                },

                color = design.foreground,
                fontSize = 23.sp,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = if (api.owner) {
                    "Администратор платформы"
                } else {
                    "Войдите в аккаунт владельца."
                },

                color = design.secondary
            )
        }

        if (!api.owner) {

            GlassCard(
                modifier = Modifier.fillMaxWidth()
            ) {

                Text(
                    "Создание лицензий доступно только " +
                        "после серверной проверки прав.",

                    color = design.secondary
                )
            }

        } else {

            GlassCard(
                modifier = Modifier.fillMaxWidth()
            ) {

                Text(
                    "Создание лицензий",

                    fontSize = 21.sp,

                    fontWeight = FontWeight.SemiBold,

                    color = design.foreground
                )

                Spacer(Modifier.height(14.dp))

                plans.forEach { plan ->

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                duration = plan.first
                            }
                            .padding(vertical = 5.dp),

                        verticalAlignment =
                            androidx.compose.ui.Alignment
                                .CenterVertically
                    ) {

                        RadioButton(
                            selected =
                                duration == plan.first,

                            onClick = {
                                duration = plan.first
                            }
                        )

                        Text(
                            plan.second,
                            color = design.foreground
                        )
                    }
                }

                Spacer(Modifier.height(15.dp))

                Text(
                    "Количество ключей: $count",

                    color = design.foreground
                )

                Slider(
                    value = count.toFloat(),

                    onValueChange = {
                        count = it.toInt()
                    },

                    valueRange = 1f..20f,

                    steps = 18
                )

                Spacer(Modifier.height(15.dp))

                CloseButton(
                    title = "Создать ключи",
                    enabled = !busy
                ) {

                    busy = true

                    result = ""

                    scope.launch {

                        try {

                            result = api.createLicenses(
                                duration,
                                count
                            ).joinToString("\n\n")

                        } catch (
                            error: CancellationException
                        ) {
                            throw error

                        } catch (error: Exception) {

                            result = error.message
                                ?: "Ошибка создания"

                        } finally {

                            busy = false
                        }
                    }
                }
            }

            if (busy) {

                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (result.isNotEmpty()) {

                GlassCard(
                    modifier = Modifier.fillMaxWidth()
                ) {

                    SelectionContainer {

                        Text(
                            result,
                            color = design.foreground
                        )
                    }
                }
            }
        }
    }
}