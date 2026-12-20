package ai.close.mobile

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*

import androidx.compose.material3.*

import androidx.compose.runtime.*

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

data class ChatMessage(
    val text: String,
    val fromUser: Boolean
)

class ChatState {

    val messages = mutableStateListOf<ChatMessage>()

    var input by mutableStateOf("")

    var mode by mutableStateOf("High")

    var busy by mutableStateOf(false)

    var error by mutableStateOf("")

    fun clear() {
        messages.clear()
        error = ""
        input = ""
    }
}

@Composable
fun ChatScreen(
    api: CloseApi,
    state: ChatState
) {
    val design = LocalDesign.current

    val scope = rememberCoroutineScope()

    val listState = rememberLazyListState()

    var menu by remember {
        mutableStateOf(false)
    }

    val modes = listOf(
        "Auto",
        "Instant",
        "Balanced",
        "High",
        "Ultra",
        "Code"
    )

    fun send() {

        val prompt = state.input.trim()

        if (
            prompt.isEmpty() ||
            state.busy
        ) return

        if (!api.connected) {
            state.error =
                "Сначала войдите в аккаунт."
            return
        }

        state.input = ""

        state.error = ""

        state.messages.add(
            ChatMessage(prompt, true)
        )

        val history = state.messages.toList()

        state.busy = true

        scope.launch {
            try {
                val answer = api.chat(
                    history = history,
                    mode = state.mode
                )

                state.messages.add(
                    ChatMessage(answer, false)
                )

            } catch (error: CancellationException) {
                throw error

            } catch (error: Exception) {
                state.error =
                    error.message ?: "Ошибка запроса"

            } finally {
                state.busy = false
            }
        }
    }

    LaunchedEffect(
        state.messages.size,
        state.busy
    ) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(
                state.messages.lastIndex
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp),

            verticalAlignment = Alignment.CenterVertically,

            horizontalArrangement =
                Arrangement.SpaceBetween
        ) {

            CloseLogo(39.dp)

            Box {

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .clickable {
                            menu = true
                        }
                        .padding(10.dp),

                    verticalAlignment =
                        Alignment.CenterVertically
                ) {
                    Text(
                        text = "closeAI",
                        color = design.foreground,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 21.sp
                    )

                    Spacer(Modifier.width(7.dp))

                    Text(
                        text = state.mode,
                        color = design.secondary,
                        fontSize = 15.sp
                    )

                    Icon(
                        Icons.Outlined.KeyboardArrowDown,
                        contentDescription = "Режим",
                        tint = design.secondary
                    )
                }

                DropdownMenu(
                    expanded = menu,
                    onDismissRequest = {
                        menu = false
                    }
                ) {
                    modes.forEach { mode ->

                        DropdownMenuItem(
                            text = {
                                Text(mode)
                            },
                            onClick = {
                                state.mode = mode
                                menu = false
                            }
                        )
                    }
                }
            }

            IconButton(
                onClick = {
                    state.clear()
                },
                enabled = !state.busy
            ) {
                Icon(
                    Icons.Outlined.Edit,
                    contentDescription = "Новый чат",
                    tint = design.foreground
                )
            }
        }

        if (state.messages.isEmpty()) {

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(
                        rememberScrollState()
                    ),

                horizontalAlignment =
                    Alignment.CenterHorizontally,

                verticalArrangement =
                    Arrangement.Center
            ) {

                CloseLogo(92.dp)

                Spacer(Modifier.height(26.dp))

                Text(
                    text = "Чем могу помочь?",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = design.foreground,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(9.dp))

                Text(
                    text = "Думай. Создавай. Исследуй.",
                    fontSize = 15.sp,
                    color = design.secondary
                )

                Spacer(Modifier.height(32.dp))

                val prompts = listOf(
                    "Написать код" to
                        "Помоги написать программу: ",

                    "Разобраться в теме" to
                        "Объясни простыми словами: ",

                    "Создать проект" to
                        "Давай разработаем проект: "
                )

                prompts.forEach { item ->

                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .clickable {
                                state.input = item.second
                            },
                        padding = 17.dp
                    ) {

                        Row(
                            modifier = Modifier.fillMaxWidth(),

                            horizontalArrangement =
                                Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = item.first,
                                color = design.foreground
                            )

                            Icon(
                                Icons.Outlined.NorthEast,
                                contentDescription = null,
                                tint = design.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

        } else {

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement =
                    Arrangement.spacedBy(18.dp),

                contentPadding = PaddingValues(
                    vertical = 18.dp
                )
            ) {

                items(state.messages) { message ->

                    Column(
                        modifier = Modifier.fillMaxWidth(),

                        horizontalAlignment =
                            if (message.fromUser) {
                                Alignment.End
                            } else {
                                Alignment.Start
                            }
                    ) {

                        if (message.fromUser) {

                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth(0.87f),
                                padding = 16.dp
                            ) {

                                SelectionContainer {
                                    Text(
                                        text = message.text,
                                        color = design.foreground,
                                        fontSize = design.textSize.sp
                                    )
                                }
                            }

                        } else {

                            Row(
                                verticalAlignment =
                                    Alignment.CenterVertically
                            ) {
                                CloseLogo(26.dp)

                                Spacer(Modifier.width(8.dp))

                                Text(
                                    "closeAI",
                                    fontWeight =
                                        FontWeight.SemiBold,
                                    color = design.foreground
                                )
                            }

                            Spacer(Modifier.height(10.dp))

                            SelectionContainer {
                                Text(
                                    text = message.text,
                                    color = design.foreground,
                                    fontSize = design.textSize.sp,
                                    lineHeight =
                                        (design.textSize * 1.5f).sp
                                )
                            }
                        }
                    }
                }
            }
        }

        if (state.busy) {

            Row(
                verticalAlignment =
                    Alignment.CenterVertically,
                modifier = Modifier.padding(12.dp)
            ) {

                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp
                )

                Spacer(Modifier.width(12.dp))

                Text(
                    "Ожидание ответа…",
                    color = design.secondary
                )
            }
        }

        if (state.error.isNotEmpty()) {

            Text(
                text = state.error,
                color = Color(0xFFFF7777),
                fontSize = 13.sp,
                modifier = Modifier.padding(10.dp)
            )
        }

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            padding = 6.dp
        ) {

            Row(
                verticalAlignment = Alignment.Bottom
            ) {

                TextField(
                    value = state.input,

                    onValueChange = {
                        if (it.length <= 32000) {
                            state.input = it
                        }
                    },

                    modifier = Modifier.weight(1f),

                    placeholder = {
                        Text(
                            "Спроси closeAI...",
                            color = design.secondary
                        )
                    },

                    maxLines = 7,

                    colors = TextFieldDefaults.colors(
                        focusedContainerColor =
                            Color.Transparent,

                        unfocusedContainerColor =
                            Color.Transparent,

                        focusedIndicatorColor =
                            Color.Transparent,

                        unfocusedIndicatorColor =
                            Color.Transparent
                    )
                )

                FilledIconButton(
                    onClick = {
                        send()
                    },

                    enabled =
                        state.input.isNotBlank() &&
                        !state.busy,

                    modifier = Modifier
                        .padding(6.dp)
                        .size(44.dp),

                    shape = CircleShape
                ) {

                    Icon(
                        Icons.Outlined.ArrowUpward,
                        contentDescription = "Отправить"
                    )
                }
            }
        }
    }
}