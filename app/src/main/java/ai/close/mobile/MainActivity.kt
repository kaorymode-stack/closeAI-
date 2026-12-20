package ai.close.mobile

import android.os.Bundle

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

import androidx.compose.foundation.layout.*

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*

import androidx.compose.material3.*

import androidx.compose.runtime.*

import androidx.compose.runtime.saveable.rememberSaveable

import androidx.compose.ui.Modifier

import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {

    override fun onCreate(
        savedInstanceState: Bundle?
    ) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        val preferences = getSharedPreferences(
            "close_design",
            MODE_PRIVATE
        )

        setContent {

            val design = remember {
                DesignState().apply {

                    theme = CloseTheme.entries.firstOrNull {
                        it.name == preferences.getString(
                            "theme",
                            "AMOLED"
                        )
                    } ?: CloseTheme.AMOLED

                    glass = preferences.getBoolean(
                        "glass",
                        true
                    )

                    rounding = preferences.getFloat(
                        "rounding",
                        28f
                    )

                    textSize = preferences.getFloat(
                        "textSize",
                        16f
                    )

                    opacity = preferences.getFloat(
                        "opacity",
                        0.78f
                    )
                }
            }

            SideEffect {
                preferences.edit()
                    .putString(
                        "theme",
                        design.theme.name
                    )
                    .putBoolean(
                        "glass",
                        design.glass
                    )
                    .putFloat(
                        "rounding",
                        design.rounding
                    )
                    .putFloat(
                        "textSize",
                        design.textSize
                    )
                    .putFloat(
                        "opacity",
                        design.opacity
                    )
                    .apply()
            }

            CloseDesign(design) {
                CloseApplication()
            }
        }
    }
}

@Composable
fun CloseApplication() {

    val design = LocalDesign.current

    val api = remember {
        CloseApi()
    }

    val chat = remember {
        ChatState()
    }

    var page by rememberSaveable {
        mutableIntStateOf(0)
    }

    val console = BuildConfig.IS_CONSOLE

    val titles = listOf(
        if (console) "Console" else "Чат",
        "Аккаунт",
        "Настройки"
    )

    val icons = listOf(
        if (console) {
            Icons.Outlined.AdminPanelSettings
        } else {
            Icons.Outlined.ChatBubbleOutline
        },
        Icons.Outlined.PersonOutline,
        Icons.Outlined.Settings
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .imePadding()
    ) {

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (page) {

                0 -> {
                    if (console) {
                        ConsoleScreen(api)
                    } else {
                        ChatScreen(
                            api = api,
                            state = chat
                        )
                    }
                }

                1 -> AccountScreen(
                    api = api,
                    onLogout = {
                        chat.clear()
                    }
                )

                2 -> SettingsScreen()
            }
        }

        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 18.dp,
                    vertical = 8.dp
                ),
            padding = 4.dp
        ) {
            NavigationBar(
                containerColor =
                    androidx.compose.ui.graphics.Color.Transparent,
                tonalElevation = 0.dp,
                windowInsets = WindowInsets(
                    0,
                    0,
                    0,
                    0
                )
            ) {

                titles.forEachIndexed { index, title ->

                    NavigationBarItem(
                        selected = page == index,

                        onClick = {
                            page = index
                        },

                        icon = {
                            Icon(
                                imageVector = icons[index],
                                contentDescription = title
                            )
                        },

                        label = {
                            Text(title)
                        },

                        colors =
                            NavigationBarItemDefaults.colors(
                                selectedIconColor = design.foreground,

                                selectedTextColor = design.foreground,

                                unselectedIconColor = design.secondary,

                                unselectedTextColor = design.secondary,

                                indicatorColor =
                                    design.foreground.copy(
                                        alpha = 0.10f
                                    )
                            )
                    )
                }
            }
        }
    }
}