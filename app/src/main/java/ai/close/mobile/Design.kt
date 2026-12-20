package ai.close.mobile

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

enum class CloseTheme(
    val title: String,
    val background: Color,
    val panel: Color,
    val accent: Color
) {
    AMOLED(
        "AMOLED",
        Color(0xFF000000),
        Color(0xFF131315),
        Color(0xFFFFFFFF)
    ),

    MIDNIGHT(
        "Midnight",
        Color(0xFF070B14),
        Color(0xFF141B2A),
        Color(0xFFA9CDFF)
    ),

    OBSIDIAN(
        "Obsidian",
        Color(0xFF101013),
        Color(0xFF202025),
        Color(0xFFE2DCFF)
    ),

    TITANIUM(
        "Titanium",
        Color(0xFF111214),
        Color(0xFF242529),
        Color(0xFFD7DCE5)
    ),

    ARCTIC(
        "Arctic",
        Color(0xFFF4F5F9),
        Color(0xFFFFFFFF),
        Color(0xFF215DC7)
    )
}

class DesignState {

    var theme by mutableStateOf(
        CloseTheme.AMOLED
    )

    var glass by mutableStateOf(true)

    var rounding by mutableFloatStateOf(28f)

    var textSize by mutableFloatStateOf(16f)

    var opacity by mutableFloatStateOf(0.78f)

    val foreground: Color
        get() = if (theme == CloseTheme.ARCTIC) {
            Color(0xFF14151A)
        } else {
            Color.White
        }

    val secondary: Color
        get() = foreground.copy(alpha = 0.59f)
}

val LocalDesign = staticCompositionLocalOf {
    DesignState()
}

@Composable
fun CloseDesign(
    design: DesignState,
    content: @Composable () -> Unit
) {
    val dark = design.theme != CloseTheme.ARCTIC

    val colors = if (dark) {
        darkColorScheme(
            background = design.theme.background,
            surface = design.theme.panel,
            primary = design.theme.accent,
            onPrimary = Color.Black,
            onBackground = Color.White,
            onSurface = Color.White
        )
    } else {
        lightColorScheme(
            background = design.theme.background,
            surface = design.theme.panel,
            primary = design.theme.accent,
            onPrimary = Color.White
        )
    }

    CompositionLocalProvider(
        LocalDesign provides design
    ) {
        MaterialTheme(
            colorScheme = colors
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(design.theme.background)
            ) {
                if (design.glass) {
                    Canvas(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    design.theme.accent.copy(
                                        alpha = 0.085f
                                    ),
                                    Color.Transparent
                                ),
                                center = Offset(
                                    size.width * 0.82f,
                                    size.height * 0.12f
                                ),
                                radius = size.width * 0.97f
                            )
                        )
                    }
                }

                content()
            }
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    padding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val design = LocalDesign.current

    val shape = RoundedCornerShape(
        design.rounding.dp
    )

    val background = if (design.glass) {
        Brush.verticalGradient(
            listOf(
                design.theme.panel.copy(
                    alpha = design.opacity
                ),
                design.theme.panel.copy(
                    alpha = design.opacity * 0.78f
                )
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                design.theme.panel,
                design.theme.panel
            )
        )
    }

    Column(
        modifier = modifier
            .clip(shape)
            .background(background)
            .border(
                width = 1.dp,
                color = design.foreground.copy(
                    alpha = if (design.glass) 0.12f else 0.05f
                ),
                shape = shape
            )
            .padding(padding),
        content = content
    )
}

@Composable
fun CloseLogo(
    size: Dp = 78.dp
) {
    Image(
        painter = painterResource(
            id = R.drawable.close_icon
        ),
        contentDescription = "closeAI",
        modifier = Modifier.size(size)
    )
}

@Composable
fun CloseTitle(
    title: String,
    subtitle: String? = null
) {
    val design = LocalDesign.current

    Text(
        text = title,
        fontSize = 29.sp,
        color = design.foreground,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.8).sp
    )

    if (subtitle != null) {
        Spacer(Modifier.height(6.dp))

        Text(
            text = subtitle,
            color = design.secondary,
            fontSize = 14.sp
        )
    }
}

@Composable
fun CloseButton(
    title: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val design = LocalDesign.current

    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(55.dp),
        shape = RoundedCornerShape(
            design.rounding.dp
        ),
        colors = ButtonDefaults.buttonColors(
            containerColor = design.theme.accent,
            contentColor = if (
                design.theme == CloseTheme.ARCTIC
            ) Color.White else Color.Black
        )
    ) {
        Text(
            text = title,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun CloseField(
    value: String,
    label: String,
    password: Boolean = false,
    onValueChange: (String) -> Unit
) {
    val design = LocalDesign.current

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        visualTransformation = if (password) {
            androidx.compose.ui.text.input
                .PasswordVisualTransformation()
        } else {
            androidx.compose.ui.text.input
                .VisualTransformation.None
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = design.theme.accent,
            unfocusedBorderColor = design.foreground.copy(
                alpha = 0.18f
            )
        )
    )
}