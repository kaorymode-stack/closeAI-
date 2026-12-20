package ai.close.mobile

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check

import androidx.compose.material3.*

import androidx.compose.runtime.Composable

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

@Composable
fun SettingsScreen() {

    val design = LocalDesign.current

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
            "Настройки",
            "Создай собственный стиль closeAI"
        )

        GlassCard(
            modifier = Modifier.fillMaxWidth()
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),

                verticalAlignment =
                    Alignment.CenterVertically
            ) {

                Column(
                    modifier = Modifier.weight(1f)
                ) {

                    Text(
                        "Liquid Glass",
                        fontWeight = FontWeight.SemiBold,
                        color = design.foreground,
                        fontSize = 18.sp
                    )

                    Text(
                        if (design.glass) {
                            "Стеклянный интерфейс"
                        } else {
                            "Классический интерфейс"
                        },
                        color = design.secondary,
                        fontSize = 13.sp
                    )
                }

                Switch(
                    checked = design.glass,

                    onCheckedChange = {
                        design.glass = it
                    }
                )
            }
        }

        Text(
            "Цветовая тема",
            color = design.foreground,
            fontSize = 19.sp,
            fontWeight = FontWeight.SemiBold
        )

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            padding = 12.dp
        ) {

            CloseTheme.entries.forEach { theme ->

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            design.theme = theme
                        }
                        .padding(
                            vertical = 14.dp,
                            horizontal = 8.dp
                        ),

                    verticalAlignment =
                        Alignment.CenterVertically
                ) {

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(theme.background)
                            .border(
                                2.dp,
                                theme.accent.copy(
                                    alpha = 0.7f
                                ),
                                CircleShape
                            )
                    )

                    Spacer(Modifier.width(15.dp))

                    Text(
                        text = theme.title,
                        modifier = Modifier.weight(1f),
                        color = design.foreground,
                        fontSize = 16.sp
                    )

                    if (design.theme == theme) {

                        Icon(
                            Icons.Outlined.Check,
                            contentDescription = "Выбрано",
                            tint = design.theme.accent
                        )
                    }
                }
            }
        }

        GlassCard(
            modifier = Modifier.fillMaxWidth()
        ) {

            SettingSlider(
                title = "Закругление",
                value = design.rounding,
                range = 8f..40f,
                suffix = " dp",
                onChange = {
                    design.rounding = it
                }
            )

            Spacer(Modifier.height(14.dp))

            SettingSlider(
                title = "Размер текста",
                value = design.textSize,
                range = 13f..23f,
                suffix = " sp",
                onChange = {
                    design.textSize = it
                }
            )

            if (design.glass) {

                Spacer(Modifier.height(14.dp))

                SettingSlider(
                    title = "Непрозрачность",
                    value = design.opacity * 100f,
                    range = 35f..100f,
                    suffix = "%",
                    onChange = {
                        design.opacity = it / 100f
                    }
                )
            }
        }

        CloseButton(
            title = "Восстановить оформление"
        ) {

            design.theme = CloseTheme.AMOLED

            design.glass = true

            design.rounding = 28f

            design.textSize = 16f

            design.opacity = 0.78f
        }

        Text(
            "closeAI • ${BuildConfig.VERSION_NAME}",
            fontSize = 13.sp,
            color = design.secondary
        )
    }
}

@Composable
private fun SettingSlider(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    suffix: String,
    onChange: (Float) -> Unit
) {

    val design = LocalDesign.current

    Row(
        modifier = Modifier.fillMaxWidth(),

        horizontalArrangement =
            Arrangement.SpaceBetween
    ) {

        Text(
            title,
            color = design.foreground
        )

        Text(
            "${value.toInt()}$suffix",
            color = design.secondary
        )
    }

    Slider(
        value = value,
        onValueChange = onChange,
        valueRange = range
    )
}