package com.example.tejai

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalUriHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tejai.ui.theme.TEJAITheme
import com.example.tejai.ui.theme.TejColors
import kotlinx.coroutines.delay

private const val LINKEDIN_URL =
    "https://www.linkedin.com/in/tejas-londhe-4a2155339?utm_source=share_via&utm_content=profile&utm_medium=member_android"

/**
 * Softly fades the top and bottom edges of a scrolling list so content melts into the
 * background instead of being cut off by a hard line.
 */
private fun Modifier.fadingEdges(top: Dp = 20.dp, bottom: Dp = 16.dp): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val topPx = top.toPx()
        val bottomPx = bottom.toPx()
        if (size.height > topPx + bottomPx) {
            drawRect(
                brush = Brush.verticalGradient(
                    0f to Color.Transparent,
                    topPx / size.height to Color.Black,
                    1f - bottomPx / size.height to Color.Black,
                    1f to Color.Transparent
                ),
                blendMode = BlendMode.DstIn
            )
        }
    }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            TEJAITheme {
                TejAiChatApp()
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Screen
// ---------------------------------------------------------------------------------------------

@Composable
fun TejAiChatApp(chatViewModel: ChatViewModel = viewModel()) {
    var promptInput by remember { mutableStateOf("") }
    var showHistory by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = showHistory) { showHistory = false }
    val listState = rememberLazyListState()
    val messages = chatViewModel.messages
    val isGenerating = chatViewModel.isGenerating
    val showSuggestions = !isGenerating && !chatViewModel.limitReached && chatViewModel.suggestions.isNotEmpty()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var attachedImage by remember { mutableStateOf<Bitmap?>(null) }
    var loadingImage by remember { mutableStateOf(false) }
    val currentImage = attachedImage
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                loadingImage = true
                val loaded = withContext(Dispatchers.IO) { loadScaledBitmap(context, uri) }
                attachedImage = loaded ?: attachedImage
                loadingImage = false
            }
        }
    }

    // Keep the newest text in view while a reply is being revealed, unless the user scrolls away.
    var follow by remember { mutableStateOf(true) }
    val dragged by listState.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(dragged) { if (dragged) follow = false }
    LaunchedEffect(listState) {
        snapshotFlow { !listState.canScrollForward }.collect { atEnd -> if (atEnd) follow = true }
    }
    LaunchedEffect(messages.size, chatViewModel.currentChatId) {
        follow = true
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }
    val followBottom: () -> Unit = {
        scope.launch {
            withFrameNanos { }
            if (follow) {
                val info = listState.layoutInfo
                // the newest message (suggestion chips may sit below it)
                val last = info.visibleItemsInfo.lastOrNull { it.index == messages.lastIndex }
                if (last != null) {
                    val bottom = info.viewportEndOffset - info.afterContentPadding
                    val overflow = last.offset + last.size - bottom
                    if (overflow > 0) listState.scrollBy(overflow.toFloat())
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(TejColors.BackgroundTop, TejColors.Background)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Header(
                isGenerating = isGenerating,
                onNewChat = { chatViewModel.clearChat() },
                onHistory = { showHistory = true }
            )

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .fadingEdges(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                // top/bottom padding match the fade zones so nothing is faded while at rest
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 16.dp)
            ) {
                items(items = messages, key = { it.id }) { msg ->
                    MessageRow(
                        message = msg,
                        isStreaming = !msg.isUser && msg.id == messages.lastOrNull()?.id && isGenerating,
                        onReveal = followBottom
                    )
                }
                if (showSuggestions) {
                    item(key = "suggestions") {
                        Suggestions(
                            ideas = chatViewModel.suggestions.toList(),
                            title = if (chatViewModel.suggestionsAreFollowUps) "ASK NEXT" else "TRY ASKING",
                            onPick = { chatViewModel.sendMessage(it) }
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = currentImage != null || loadingImage,
                enter = expandVertically(
                    animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(),
                exit = ExitTransition.None
            ) {
                AttachmentPreview(
                    image = currentImage,
                    enabled = !isGenerating,
                    onRemove = { attachedImage = null },
                    onExtractText = {
                        chatViewModel.sendMessage(OCR_PROMPT, currentImage, OCR_DISPLAY_TEXT)
                        attachedImage = null
                    }
                )
            }

            if (chatViewModel.limitReached) {
                LimitReachedNotice()
            } else {
                if (chatViewModel.limitEnabled) {
                    val left = chatViewModel.messagesLeft
                    Text(
                        text = if (left == 1) "1 free message left" else "$left free messages left",
                        color = TejColors.TextSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(start = 24.dp, top = 2.dp)
                    )
                }
                InputBar(
                    value = promptInput,
                    onValueChange = { promptInput = it },
                    isGenerating = isGenerating,
                    hasImage = currentImage != null,
                    onAttach = {
                        pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onSend = {
                        if ((promptInput.isNotBlank() || currentImage != null) && !isGenerating) {
                            chatViewModel.sendMessage(promptInput, currentImage)
                            promptInput = ""
                            attachedImage = null
                        }
                    }
                )
            }
        }

        AnimatedVisibility(
            visible = showHistory,
            enter = slideInHorizontally(
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                initialOffsetX = { it }
            ) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut()
        ) {
            HistoryPanel(
                conversations = chatViewModel.conversations,
                currentId = chatViewModel.currentChatId,
                busy = isGenerating,
                onOpen = { id ->
                    chatViewModel.openConversation(id)
                    attachedImage = null
                    showHistory = false
                },
                onDelete = { id -> chatViewModel.deleteConversation(id) },
                onNewChat = {
                    chatViewModel.clearChat()
                    showHistory = false
                },
                onClose = { showHistory = false }
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Header
// ---------------------------------------------------------------------------------------------

@Composable
private fun Header(isGenerating: Boolean, onNewChat: () -> Unit, onHistory: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Avatar(size = 42.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                // Only the name + credit open the creator's LinkedIn profile.
                CreatorLink(onClick = { runCatching { uriHandler.openUri(LINKEDIN_URL) } })
                Spacer(Modifier.height(HEADER_GAP_STATUS))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusDot(busy = isGenerating)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isGenerating) "Thinking…" else "Online · gemini-3.5-flash-lite",
                        color = TejColors.TextSecondary,
                        style = tightLine(12.sp, 13.sp),
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(Modifier.width(8.dp))

        RoundIconButton(onClick = onHistory) { HistoryIcon(TejColors.TextPrimary) }

        Spacer(Modifier.width(8.dp))

        val pill = RoundedCornerShape(20.dp)
        Text(
            text = "New chat",
            color = TejColors.TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .alpha(if (isGenerating) 0.4f else 1f)
                .clip(pill)
                .background(TejColors.SurfaceHigh)
                .border(1.dp, TejColors.Outline, pill)
                .clickable(enabled = !isGenerating, onClick = onNewChat)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

/**
 * "Tej AI" + "Created By Tejas Londhe": the only tappable spot that opens the LinkedIn profile.
 * Animations: springy squish while pressed, a slow colour shimmer on the credit line, and a
 * small arrow that gently nudges to hint that it is a link.
 */
@Composable
private fun CreatorLink(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "press"
    )

    val transition = rememberInfiniteTransition(label = "creator")
    val tint by transition.animateColor(
        initialValue = TejColors.Accent,
        targetValue = TejColors.AccentAlt,
        animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Reverse),
        label = "tint"
    )

    Column(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0f, 0.5f)
            }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(end = 10.dp)
    ) {
        Text(
            text = "Tej AI",
            color = TejColors.TextPrimary,
            style = tightLine(20.sp, 22.sp),
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(HEADER_GAP_TITLE))
        Text(
            text = "Created By Tejas Londhe",
            color = tint,
            style = tightLine(11.sp, 13.sp),
            fontWeight = FontWeight.Medium
        )
    }
}

// Header line spacing: line boxes are exactly as tall as their line height (no hidden font padding),
// so these gaps are the real, equal-looking gaps between "Tej AI", the credit and the status line.
private val HEADER_GAP_TITLE = 5.dp
private val HEADER_GAP_STATUS = 5.dp

private fun tightLine(size: TextUnit, lineHeight: TextUnit) = TextStyle(
    fontSize = size,
    lineHeight = lineHeight,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both
    )
)

@Composable
private fun Avatar(size: Dp) {
    Image(
        painter = painterResource(R.drawable.tej_logo),
        contentDescription = "Tej AI logo",
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(size)
            .border(1.dp, TejColors.Outline, CircleShape)
            .clip(CircleShape)
            .graphicsLayer {
                // zoom in a little so the logo fills the circle
                scaleX = 1.2f
                scaleY = 1.2f
            }
    )
}

@Composable
private fun StatusDot(busy: Boolean) {
    val transition = rememberInfiniteTransition(label = "status")
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "pulse"
    )
    Box(
        modifier = Modifier
            .size(8.dp)
            .alpha(if (busy) pulse else 1f)
            .background(if (busy) TejColors.Accent else TejColors.Online, CircleShape)
    )
}

// ---------------------------------------------------------------------------------------------
// Messages
// ---------------------------------------------------------------------------------------------

@Composable
private fun MessageRow(message: ChatMessage, isStreaming: Boolean, onReveal: () -> Unit) {
    if (message.isUser) {
        UserBubble(message.id, message.text, message.image)
    } else {
        AiBubble(message, isStreaming, onReveal)
    }
}

/**
 * Bouncy "pop" entrance (scale + fade). Plays once per [key]; the played state is saved, so
 * it does not replay when the item is scrolled off-screen and back or the phone is rotated.
 */
@Composable
private fun Modifier.popIn(
    key: Any?,
    from: Float = 0.6f,
    delayMs: Long = 0L,
    origin: TransformOrigin = TransformOrigin.Center
): Modifier {
    var done by rememberSaveable(key) { mutableStateOf(false) }
    val progress = remember(key) { Animatable(if (done) 1f else 0f) }
    LaunchedEffect(key) {
        if (!done) {
            if (delayMs > 0) delay(delayMs)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            done = true
        }
    }
    return this.graphicsLayer {
        val s = from + (1f - from) * progress.value
        scaleX = s
        scaleY = s
        alpha = progress.value.coerceIn(0f, 1f)
        transformOrigin = origin
    }
}

/** For every word in [text], the index just after its last character. */
private fun wordEndOffsets(text: String): IntArray {
    val ends = ArrayList<Int>()
    var i = 0
    while (i < text.length) {
        while (i < text.length && text[i].isWhitespace()) i++
        if (i >= text.length) break
        while (i < text.length && !text[i].isWhitespace()) i++
        ends.add(i)
    }
    return ends.toIntArray()
}

@Composable
private fun UserBubble(id: Long, text: String, image: Bitmap?) {
    val shape = RoundedCornerShape(topStart = 20.dp, topEnd = 6.dp, bottomEnd = 20.dp, bottomStart = 20.dp)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Box(
            modifier = Modifier
                .popIn(
                    key = id,
                    from = if (image != null) 0.65f else 0.92f,
                    origin = TransformOrigin(1f, 1f)
                )
                .padding(start = 48.dp)
                .clip(shape)
                .background(Brush.linearGradient(listOf(TejColors.UserStart, TejColors.UserEnd)))
                .padding(horizontal = 16.dp, vertical = 11.dp)
        ) {
            Column {
                if (image != null) {
                    val bitmap = remember(image) { image.asImageBitmap() }
                    Image(
                        bitmap = bitmap,
                        contentDescription = "Image you sent",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .sizeIn(maxWidth = 240.dp, maxHeight = 280.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    if (text.isNotBlank()) Spacer(Modifier.height(8.dp))
                }
                if (text.isNotBlank()) {
                    SelectionContainer {
                        Text(text = text, color = Color.White, fontSize = 15.sp, lineHeight = 22.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun AiBubble(message: ChatMessage, isStreaming: Boolean, onReveal: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1500)
            copied = false
        }
    }

    // Word-by-word reveal. `revealed` = number of words shown; Int.MAX_VALUE = fully revealed.
    // It is saved per message so scrolling away and back (or rotating) doesn't replay it.
    var revealed by rememberSaveable(message.id) {
        mutableIntStateOf(if (message.animate) 0 else Int.MAX_VALUE)
    }
    val wordEnds = remember(message.text) { wordEndOffsets(message.text) }
    val latestEnds by rememberUpdatedState(wordEnds)
    val latestStreaming by rememberUpdatedState(isStreaming)
    val latestOnReveal by rememberUpdatedState(onReveal)
    LaunchedEffect(message.id) {
        if (revealed == Int.MAX_VALUE) return@LaunchedEffect
        while (true) {
            val total = latestEnds.size
            if (revealed < total) {
                revealed++
                latestOnReveal()
                val backlog = total - revealed
                // speed up when far behind the network so it never lags
                delay(if (backlog > 60) 8L else if (backlog > 25) 18L else 38L)
            } else if (!latestStreaming) {
                revealed = Int.MAX_VALUE
                break
            } else {
                delay(30)
            }
        }
    }
    val finished = revealed == Int.MAX_VALUE
    val visibleText = when {
        revealed >= wordEnds.size -> message.text
        revealed <= 0 -> ""
        else -> message.text.substring(0, wordEnds[revealed - 1])
    }

    val shape = RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 20.dp)
    val background = if (message.isError) TejColors.ErrorBg else TejColors.Surface
    val borderColor = if (message.isError) TejColors.ErrorBorder else TejColors.Outline

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = 24.dp),
        verticalAlignment = Alignment.Top
    ) {
        Avatar(size = 30.dp)
        Spacer(Modifier.width(10.dp))
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .clip(shape)
                .background(background)
                .border(1.dp, borderColor, shape)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            when {
                message.isError -> Text(
                    text = message.text,
                    color = TejColors.ErrorText,
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                )

                visibleText.isEmpty() -> TypingDots()

                else -> {
                    // Copy icon sits in the bubble's top-right corner; the text leaves room for it.
                    Box {
                        Box(modifier = Modifier.padding(end = 28.dp)) {
                            SelectionContainer { MarkdownText(visibleText) }
                        }
                        CopyButton(
                            copied = copied,
                            enabled = !isStreaming && finished,
                            onClick = {
                                clipboard.setText(AnnotatedString(message.text))
                                copied = true
                            },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 6.dp, y = (-4).dp)
                        )
                    }
                }
            }
        }
    }
}

/** Copy icon (two overlapping sheets); turns into a green check for a moment after copying. */
@Composable
private fun CopyButton(copied: Boolean, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val pop by animateFloatAsState(
        targetValue = if (copied) 1.15f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "copyPop"
    )
    val tint = if (copied) TejColors.Online else TejColors.TextSecondary
    Box(
        modifier = modifier
            .size(32.dp)
            .alpha(if (enabled) 1f else 0.3f)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(16.dp)
                .graphicsLayer { scaleX = pop; scaleY = pop }
        ) {
            val w = 1.6.dp.toPx()
            if (copied) {
                val check = Path().apply {
                    moveTo(size.width * 0.12f, size.height * 0.55f)
                    lineTo(size.width * 0.40f, size.height * 0.82f)
                    lineTo(size.width * 0.90f, size.height * 0.20f)
                }
                drawPath(check, tint, style = Stroke(width = w * 1.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            } else {
                val r = CornerRadius(2.5.dp.toPx())
                val sheet = Size(size.width * 0.64f, size.height * 0.68f)
                // back sheet
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(size.width * 0.04f, size.height * 0.04f),
                    size = sheet, cornerRadius = r, style = Stroke(width = w)
                )
                // front sheet (filled with bubble colour so it hides the back one's overlap)
                drawRoundRect(
                    color = TejColors.Surface,
                    topLeft = Offset(size.width * 0.32f, size.height * 0.28f),
                    size = sheet, cornerRadius = r
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(size.width * 0.32f, size.height * 0.28f),
                    size = sheet, cornerRadius = r, style = Stroke(width = w)
                )
            }
        }
    }
}

@Composable
private fun TypingDots() {
    val transition = rememberInfiniteTransition(label = "typing")
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp)
    ) {
        repeat(3) { index ->
            val dotAlpha by transition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(600),
                    repeatMode = RepeatMode.Reverse,
                    initialStartOffset = StartOffset(index * 160)
                ),
                label = "dot$index"
            )
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .alpha(dotAlpha)
                    .background(TejColors.TextSecondary, CircleShape)
            )
        }
    }
}

@Composable
private fun Suggestions(ideas: List<Suggestion>, title: String, onPick: (String) -> Unit) {
    val chip = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 40.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            color = TejColors.TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(bottom = 2.dp)
        )
        ideas.forEach { (emoji, prompt) ->
            Text(
                text = "$emoji  $prompt",
                color = TejColors.TextPrimary,
                fontSize = 14.sp,
                modifier = Modifier
                    .clip(chip)
                    .background(TejColors.Surface)
                    .border(1.dp, TejColors.Outline, chip)
                    .clickable { onPick(prompt) }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Input
// ---------------------------------------------------------------------------------------------

@Composable
private fun LimitReachedNotice() {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .clip(shape)
            .background(TejColors.Surface)
            .border(1.dp, TejColors.Outline, shape)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Free limit reached",
            color = TejColors.TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "You've used all 3 free messages on this device. Thanks for trying Tej AI!",
            color = TejColors.TextSecondary,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun InputBar(
    value: String,
    onValueChange: (String) -> Unit,
    isGenerating: Boolean,
    hasImage: Boolean,
    onAttach: () -> Unit,
    onSend: () -> Unit
) {
    val canSend = (value.isNotBlank() || hasImage) && !isGenerating
    val barShape = RoundedCornerShape(28.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .clip(barShape)
            .background(TejColors.Surface)
            .border(1.dp, TejColors.Outline, barShape)
            .padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (hasImage) TejColors.InlineCodeBg else TejColors.SurfaceHigh)
                .clickable(enabled = !isGenerating, onClick = onAttach),
            contentAlignment = Alignment.Center
        ) {
            ImageGlyph(tint = if (hasImage) TejColors.Accent else TejColors.TextSecondary)
        }

        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            textStyle = TextStyle(color = TejColors.TextPrimary, fontSize = 16.sp, lineHeight = 22.sp),
            cursorBrush = SolidColor(TejColors.Accent),
            maxLines = 5,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { onSend() }),
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(
                            text = if (hasImage) "Ask about this image…" else "Message Tej AI…",
                            color = TejColors.TextSecondary,
                            fontSize = 16.sp
                        )
                    }
                    innerTextField()
                }
            }
        )

        Spacer(Modifier.width(8.dp))

        val sendBackground = if (canSend) {
            Brush.linearGradient(listOf(TejColors.UserStart, TejColors.UserEnd))
        } else {
            SolidColor(TejColors.SurfaceHigh)
        }
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(sendBackground)
                .clickable(enabled = canSend, onClick = onSend),
            contentAlignment = Alignment.Center
        ) {
            if (isGenerating) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = TejColors.Accent
                )
            } else {
                SendArrow(tint = if (canSend) Color.White else TejColors.TextSecondary)
            }
        }
    }
}

@Composable
private fun AttachmentPreview(
    image: Bitmap?,
    enabled: Boolean,
    onRemove: () -> Unit,
    onExtractText: () -> Unit
) {
    val thumbShape = RoundedCornerShape(14.dp)
    val pill = RoundedCornerShape(20.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .popIn(key = image, from = 0.4f, origin = TransformOrigin(0f, 1f))
                .size(64.dp)
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(thumbShape)
                    .background(TejColors.Surface)
                    .border(1.dp, TejColors.Outline, thumbShape),
                contentAlignment = Alignment.Center
            ) {
                if (image != null) {
                    val bitmap = remember(image) { image.asImageBitmap() }
                    Image(
                        bitmap = bitmap,
                        contentDescription = "Attached image",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                } else {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                        color = TejColors.Accent
                    )
                }
            }
            if (image != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(TejColors.SurfaceHigh)
                        .border(1.dp, TejColors.Outline, CircleShape)
                        .clickable(onClick = onRemove),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "✕", color = TejColors.TextPrimary, fontSize = 10.sp)
                }
            }
        }

        if (image != null) {
            Spacer(Modifier.width(12.dp))
            Text(
                text = "📄 Extract text",
                color = TejColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .popIn(key = "extract-pill", from = 0.5f, delayMs = 150, origin = TransformOrigin(0f, 0.5f))
                    .alpha(if (enabled) 1f else 0.4f)
                    .clip(pill)
                    .background(TejColors.Surface)
                    .border(1.dp, TejColors.Accent, pill)
                    .clickable(enabled = enabled, onClick = onExtractText)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun ImageGlyph(tint: Color) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.08f, h * 0.14f),
            size = Size(w * 0.84f, h * 0.72f),
            cornerRadius = CornerRadius(4.dp.toPx()),
            style = stroke
        )
        drawCircle(tint, radius = w * 0.075f, center = Offset(w * 0.34f, h * 0.38f))
        val hills = Path().apply {
            moveTo(w * 0.12f, h * 0.8f)
            lineTo(w * 0.4f, h * 0.55f)
            lineTo(w * 0.58f, h * 0.7f)
            lineTo(w * 0.72f, h * 0.52f)
            lineTo(w * 0.9f, h * 0.74f)
        }
        drawPath(path = hills, color = tint, style = stroke)
    }
}

@Composable
private fun SendArrow(tint: Color) {
    Canvas(modifier = Modifier.size(20.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 2.4.dp.toPx()
        drawLine(tint, Offset(w / 2, h * 0.85f), Offset(w / 2, h * 0.16f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.2f, h * 0.45f), Offset(w / 2, h * 0.14f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.8f, h * 0.45f), Offset(w / 2, h * 0.14f), stroke, StrokeCap.Round)
    }
}
