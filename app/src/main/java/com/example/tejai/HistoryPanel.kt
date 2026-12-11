package com.example.tejai

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tejai.ui.theme.LocalTejColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Full-screen list of saved chats. Tap one to open it; the bin deletes it (after a second tap). */
@Composable
fun HistoryPanel(
    conversations: List<Conversation>,
    currentId: Long,
    busy: Boolean,
    onOpen: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onNewChat: () -> Unit,
    onClose: () -> Unit
) {
    val palette = LocalTejColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.BackgroundTop, palette.Background)))
            // swallow taps so nothing underneath reacts
            .clickable(enabled = true, indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) {}
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Chat history",
                        color = palette.TextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (conversations.isEmpty()) "Nothing saved yet" else "${conversations.size} saved chat" + if (conversations.size == 1) "" else "s",
                        color = palette.TextSecondary,
                        fontSize = 12.sp
                    )
                }
                RoundIconButton(onClick = onClose) {
                    Canvas(Modifier.size(14.dp)) {
                        val w = 1.8.dp.toPx()
                        drawLine(palette.TextPrimary, Offset(0f, 0f), Offset(size.width, size.height), w, StrokeCap.Round)
                        drawLine(palette.TextPrimary, Offset(size.width, 0f), Offset(0f, size.height), w, StrokeCap.Round)
                    }
                }
            }

            Text(
                text = "＋  New chat",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(palette.UserStart, palette.UserEnd)))
                    .clickable(enabled = !busy, onClick = onNewChat)
                    .padding(vertical = 13.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            if (conversations.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 40.dp)
                    ) {
                        Text("🕘", fontSize = 40.sp)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "No saved chats yet",
                            color = palette.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Start talking to Tej AI and your chats will be kept here.",
                            color = palette.TextSecondary,
                            fontSize = 13.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            } else {
                val topFade = 16.dp
                val bottomFade = 24.dp
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .fadingEdges(top = topFade, bottom = bottomFade),
                    contentPadding = PaddingValues(
                        start = 16.dp, end = 16.dp, top = topFade, bottom = bottomFade
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(items = conversations, key = { it.id }) { chat ->
                        HistoryCard(
                            chat = chat,
                            isCurrent = chat.id == currentId,
                            enabled = !busy || chat.id != currentId,
                            onOpen = { onOpen(chat.id) },
                            onDelete = { onDelete(chat.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryCard(
    chat: Conversation,
    isCurrent: Boolean,
    enabled: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalTejColors.current
    val shape = RoundedCornerShape(16.dp)
    var confirmDelete by remember { mutableStateOf(false) }
    LaunchedEffect(confirmDelete) {
        if (confirmDelete) {
            delay(2500)
            confirmDelete = false
        }
    }
    val userMessages = chat.messages.count { it.isUser }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.Surface)
            .border(1.dp, if (isCurrent) palette.Accent else palette.Outline, shape)
            .clickable(enabled = enabled, onClick = onOpen)
            .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = chat.title.ifBlank { "Untitled chat" },
                color = palette.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = buildString {
                    append(formatWhen(chat.updatedAt))
                    append("  ·  ")
                    append(userMessages)
                    append(if (userMessages == 1) " question" else " questions")
                    if (isCurrent) append("  ·  open now")
                },
                color = if (isCurrent) palette.Accent else palette.TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .padding(start = 8.dp)
                .height(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (confirmDelete) palette.ErrorBg else Color.Transparent)
                .clickable(enabled = enabled) {
                    if (confirmDelete) onDelete() else confirmDelete = true
                }
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            if (confirmDelete) {
                Text("Delete?", color = palette.ErrorText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            } else {
                BinIcon(palette.TextSecondary)
            }
        }
    }
}

@Composable
private fun BinIcon(tint: Color) {
    Canvas(Modifier.size(18.dp)) {
        val w = 1.6.dp.toPx()
        // lid
        drawLine(tint, Offset(size.width * 0.12f, size.height * 0.22f), Offset(size.width * 0.88f, size.height * 0.22f), w, StrokeCap.Round)
        drawLine(tint, Offset(size.width * 0.38f, size.height * 0.08f), Offset(size.width * 0.62f, size.height * 0.08f), w, StrokeCap.Round)
        // body
        drawRoundRect(
            color = tint,
            topLeft = Offset(size.width * 0.22f, size.height * 0.32f),
            size = Size(size.width * 0.56f, size.height * 0.60f),
            cornerRadius = CornerRadius(2.dp.toPx()),
            style = Stroke(width = w)
        )
        // slats
        drawLine(tint, Offset(size.width * 0.42f, size.height * 0.45f), Offset(size.width * 0.42f, size.height * 0.78f), w, StrokeCap.Round)
        drawLine(tint, Offset(size.width * 0.58f, size.height * 0.45f), Offset(size.width * 0.58f, size.height * 0.78f), w, StrokeCap.Round)
    }
}

/** Round, outlined button used for the small icon actions. */
@Composable
fun RoundIconButton(
    onClick: () -> Unit,
    enabled: Boolean = true,
    label: String? = null,
    content: @Composable () -> Unit
) {
    val palette = LocalTejColors.current
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(palette.SurfaceHigh)
            .border(1.dp, palette.Outline, CircleShape)
            .semantics { if (label != null) contentDescription = label }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
fun HistoryIcon(tint: Color, handRotation: () -> Float) {
    Canvas(Modifier.size(18.dp)) {
        val w = 1.7.dp.toPx()
        val r = size.minDimension * 0.42f
        val c = Offset(size.width / 2f, size.height / 2f)
        drawCircle(tint, radius = r, center = c, style = Stroke(width = w))
        rotate(degrees = handRotation(), pivot = c) {
            drawLine(tint, c, Offset(c.x, c.y - r * 0.62f), w, StrokeCap.Round)
            drawLine(tint, c, Offset(c.x + r * 0.45f, c.y + r * 0.25f), w, StrokeCap.Round)
        }
    }
}

private fun formatWhen(millis: Long): String {
    val then = Calendar.getInstance().apply { timeInMillis = millis }
    val now = Calendar.getInstance()
    val time = SimpleDateFormat("h:mm a", Locale.ENGLISH).format(Date(millis))
    fun sameDay(a: Calendar, b: Calendar) =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    return when {
        sameDay(then, now) -> "Today, $time"
        sameDay(then, yesterday) -> "Yesterday, $time"
        then.get(Calendar.YEAR) == now.get(Calendar.YEAR) -> SimpleDateFormat("d MMM, h:mm a", Locale.ENGLISH).format(Date(millis))
        else -> SimpleDateFormat("d MMM yyyy", Locale.ENGLISH).format(Date(millis))
    }
}
