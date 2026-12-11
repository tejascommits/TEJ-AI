package com.example.tejai

import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.LayoutDirection

import android.graphics.Bitmap
import android.content.ActivityNotFoundException
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalUriHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tejai.ui.theme.TEJAITheme
import com.example.tejai.ui.theme.LocalTejColors
import com.example.tejai.ui.theme.AppAppearance
import kotlinx.coroutines.delay

private const val LINKEDIN_URL =
    "https://www.linkedin.com/in/tejas-londhe-4a2155339?utm_source=share_via&utm_content=profile&utm_medium=member_android"

/**
 * Softly fades the top and bottom edges of a scrolling list so content melts into the
 * background instead of being cut off by a hard line.
 */
internal fun Modifier.fadingEdges(top: Dp = 20.dp, bottom: Dp = 16.dp): Modifier = this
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
            val chatViewModel: ChatViewModel = viewModel()
            val dark = when (chatViewModel.appearance) {
                AppAppearance.DARK -> true
                AppAppearance.LIGHT -> false
                AppAppearance.SYSTEM -> isSystemInDarkTheme()
            }
            SideEffect {
                val transparent = android.graphics.Color.TRANSPARENT
                val bars = if (dark) SystemBarStyle.dark(transparent)
                    else SystemBarStyle.light(transparent, android.graphics.Color.BLACK)
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }
            TEJAITheme(dark = dark) {
                TejAiChatApp(chatViewModel)
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Screen
// ---------------------------------------------------------------------------------------------

@Composable
fun TejAiChatApp(chatViewModel: ChatViewModel = viewModel()) {
    val palette = LocalTejColors.current
    var promptInput by remember { mutableStateOf("") }
    var showHistory by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = showHistory || showSettings) {
        if (showSettings) showSettings = false else showHistory = false
    }
    val listState = rememberLazyListState()
    val messages = chatViewModel.messages
    val isGenerating = chatViewModel.isGenerating
    val canChat = chatViewModel.hasApiKey(chatViewModel.selectedProvider)
    val showApiKeySetup = !isGenerating && !chatViewModel.limitReached && !canChat
    val showSuggestions = !isGenerating && !chatViewModel.limitReached && canChat &&
        chatViewModel.suggestions.isNotEmpty()

    val context = LocalContext.current
    val speech = remember(context) { ReplySpeech(context) }
    DisposableEffect(speech) {
        speech.connect()
        onDispose { speech.close() }
    }
    LaunchedEffect(chatViewModel.currentChatId, speech) {
        speech.stop()
    }
    val scope = rememberCoroutineScope()
    var attachedImage by remember { mutableStateOf<Bitmap?>(null) }
    var loadingImage by remember { mutableStateOf(false) }
    var pendingPhotoPath by rememberSaveable { mutableStateOf<String?>(null) }
    val currentImage = attachedImage
    fun attachImage(uri: Uri, temporaryPhoto: File? = null) {
        loadingImage = true
        scope.launch {
            try {
                val loaded = withContext(Dispatchers.IO) { loadScaledBitmap(context, uri) }
                if (loaded != null) {
                    attachedImage = loaded
                } else {
                    Toast.makeText(context, "Couldn't read the photo.", Toast.LENGTH_SHORT).show()
                }
            } finally {
                temporaryPhoto?.delete()
                loadingImage = false
            }
        }
    }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) attachImage(uri)
    }
    val capturePhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        val photo = pendingPhotoPath?.let(::File)
        pendingPhotoPath = null
        if (photo != null) {
            if (taken) {
                attachImage(FileProvider.getUriForFile(context, "${context.packageName}.attachments", photo), photo)
            } else {
                photo.delete()
            }
        }
    }

    fun openCamera() {
        var photo: File? = null
        try {
            val directory = File(context.cacheDir, "camera-attachments")
            directory.mkdirs()
            photo = File.createTempFile("photo-", ".jpg", directory)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.attachments", photo)
            pendingPhotoPath = photo.absolutePath
            capturePhoto.launch(uri)
        } catch (_: ActivityNotFoundException) {
            photo?.delete()
            pendingPhotoPath = null
            Toast.makeText(context, "No camera app is available.", Toast.LENGTH_SHORT).show()
        } catch (_: IOException) {
            photo?.delete()
            pendingPhotoPath = null
            Toast.makeText(context, "Couldn't prepare a photo attachment.", Toast.LENGTH_SHORT).show()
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
    // Follow the measured bubble after layout, including when Markdown changes its height.
    LaunchedEffect(listState) {
        snapshotFlow {
            if (!follow) return@snapshotFlow 0
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull { it.index == messages.lastIndex }
                ?: return@snapshotFlow 0
            val bottom = info.viewportEndOffset - info.afterContentPadding
            (last.offset + last.size - bottom).coerceAtLeast(0)
        }.collectLatest { overflow ->
            if (follow && overflow > 0) listState.scrollBy(overflow.toFloat())
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.BackgroundTop, palette.Background)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Header(
                provider = chatViewModel.selectedProvider,
                showCreatorCredit = chatViewModel.showCreatorCredit,
                isGenerating = isGenerating,
                onSelectProvider = { chatViewModel.selectProvider(it) },
                onNewChat = { chatViewModel.clearChat() },
                onHistory = { if (!showSettings) showHistory = true },
                onSettings = { if (!showHistory) showSettings = true }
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
                        speech = speech,
                        onVisibleReply = chatViewModel::updateVisibleReply
                    )
                }
                if (showApiKeySetup) {
                    item(key = "api-key-setup") {
                        AiBubble(
                            message = ChatMessage(0L, API_KEY_SETUP_MESSAGE, isUser = false),
                            isStreaming = false,
                            speech = speech,
                            onVisibleReply = { _, _ -> }
                        )
                    }
                }
                if (showSuggestions) {
                    item(key = "suggestions") {
                        Suggestions(
                            ideas = chatViewModel.suggestions.toList(),
                            followUps = chatViewModel.suggestionsAreFollowUps,
                            onPick = { chatViewModel.sendMessage(it) }
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = !chatViewModel.limitReached && (currentImage != null || loadingImage),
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
                LimitReachedNotice(BuildConfig.MESSAGE_LIMIT)
            } else {
                if (chatViewModel.limitEnabled) {
                    val left = chatViewModel.messagesLeft
                    Text(
                        text = if (left == 1) "1 free message left" else "$left free messages left",
                        color = palette.TextSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(start = 24.dp, top = 2.dp)
                    )
                }
                if (showApiKeySetup) {
                    TextButton(
                        onClick = { showSettings = true },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text("Open API key settings")
                    }
                } else InputBar(
                    conversationId = chatViewModel.currentChatId,
                    value = promptInput,
                    onValueChange = { promptInput = it },
                    isGenerating = isGenerating,
                    hasImage = currentImage != null,
                    loadingImage = loadingImage,
                    onChoosePhoto = {
                        pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onTakePhoto = ::openCamera,
                    onStop = chatViewModel::stopReply,
                    onSend = {
                        if ((promptInput.isNotBlank() || currentImage != null) &&
                            !isGenerating && !chatViewModel.clearingHistory
                        ) {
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
                animationSpec = tween(durationMillis = HeaderPanelSlideMillis),
                initialOffsetX = { it }
            ) + fadeIn(animationSpec = tween(durationMillis = HeaderPanelSlideMillis)),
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

        AnimatedVisibility(
            visible = showSettings,
            enter = slideInHorizontally(
                animationSpec = tween(durationMillis = HeaderPanelSlideMillis),
                initialOffsetX = { it }
            ) + fadeIn(animationSpec = tween(durationMillis = HeaderPanelSlideMillis)),
            exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut()
        ) {
            SettingsPanel(
                appearance = chatViewModel.appearance,
                onAppearanceChange = chatViewModel::selectAppearance,
                showCreatorCredit = chatViewModel.showCreatorCredit,
                onCreatorCreditChange = chatViewModel::setCreatorCreditVisible,
                hasApiKey = chatViewModel::hasApiKey,
                hasSavedApiKey = chatViewModel::hasSavedApiKey,
                onSaveApiKey = chatViewModel::setApiKey,
                memories = chatViewModel.savedMemories,
                onAddMemory = chatViewModel::saveMemory,
                onForgetMemory = chatViewModel::forgetMemory,
                savedChatCount = chatViewModel.conversations.size,
                canClearHistory = chatViewModel.canClearHistory,
                clearingHistory = chatViewModel.clearingHistory,
                clearHistoryFailed = chatViewModel.clearHistoryFailed,
                onClearHistory = {
                    chatViewModel.clearAllHistory {
                        promptInput = ""
                        attachedImage = null
                    }
                },
                onClose = { showSettings = false }
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Header
// ---------------------------------------------------------------------------------------------

private const val HeaderIconTurnMillis = 150
private const val HeaderPanelSlideMillis = 160

@Composable
private fun Header(
    provider: AiProvider,
    showCreatorCredit: Boolean,
    isGenerating: Boolean,
    onSelectProvider: (AiProvider) -> Unit,
    onNewChat: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit
) {
    val palette = LocalTejColors.current
    val uriHandler = LocalUriHandler.current
    val gearRotation = remember { Animatable(0f) }
    val clockRotation = remember { Animatable(0f) }
    val penProgress = remember { Animatable(0f) }
    val headerScope = rememberCoroutineScope()
    val animatingAction = gearRotation.isRunning || clockRotation.isRunning || penProgress.isRunning
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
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
                    CreatorLink(showCredit = showCreatorCredit, onClick = { runCatching { uriHandler.openUri(LINKEDIN_URL) } })
                    Spacer(Modifier.height(HeaderLineGap))
                    Text(
                        text = provider.modelLabel,
                        color = palette.TextSecondary,
                        style = tightLine(12.sp, 13.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            RoundIconButton(
                onClick = {
                    if (!animatingAction) {
                        headerScope.launch {
                            penProgress.animateTo(1f, tween(durationMillis = 330))
                            penProgress.snapTo(0f)
                            onNewChat()
                        }
                    }
                },
                enabled = !isGenerating,
                label = "New chat"
            ) {
                NewChatIcon(
                    tint = palette.TextPrimary.copy(alpha = if (isGenerating) 0.4f else 1f),
                    writeProgress = { penProgress.value }
                )
            }

            Spacer(Modifier.width(6.dp))

            RoundIconButton(
                onClick = {
                    if (!animatingAction) {
                        headerScope.launch {
                            clockRotation.animateTo(360f, tween(durationMillis = HeaderIconTurnMillis))
                            clockRotation.snapTo(0f)
                            onHistory()
                        }
                    }
                },
                label = "Chat history"
            ) {
                HistoryIcon(palette.TextPrimary, handRotation = { clockRotation.value })
            }

            Spacer(Modifier.width(6.dp))

            RoundIconButton(
                onClick = {
                    if (!animatingAction) {
                        headerScope.launch {
                            gearRotation.animateTo(
                                gearRotation.value + 90f,
                                tween(durationMillis = HeaderIconTurnMillis)
                            )
                            onSettings()
                        }
                    }
                },
                label = "Settings"
            ) {
                SettingsIcon(palette.TextPrimary, Modifier.graphicsLayer { rotationZ = gearRotation.value })
            }
        }

        Spacer(Modifier.height(6.dp))

        ProviderSwitcher(
            selected = provider,
            enabled = !isGenerating,
            onSelect = onSelectProvider,
            modifier = Modifier.align(Alignment.End)
        )
    }
}

@Composable
private fun NewChatIcon(tint: Color, writeProgress: () -> Float) {
    Canvas(Modifier.size(19.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val note = Path().apply {
            moveTo(w * 0.51f, h * 0.17f)
            lineTo(w * 0.23f, h * 0.17f)
            quadraticTo(w * 0.12f, h * 0.17f, w * 0.12f, h * 0.28f)
            lineTo(w * 0.12f, h * 0.78f)
            quadraticTo(w * 0.12f, h * 0.89f, w * 0.23f, h * 0.89f)
            lineTo(w * 0.73f, h * 0.89f)
            quadraticTo(w * 0.84f, h * 0.89f, w * 0.84f, h * 0.78f)
            lineTo(w * 0.84f, h * 0.51f)
        }
        val pencil = Path().apply {
            moveTo(w * 0.40f, h * 0.61f)
            lineTo(w * 0.45f, h * 0.42f)
            lineTo(w * 0.77f, h * 0.10f)
            quadraticTo(w * 0.81f, h * 0.06f, w * 0.85f, h * 0.10f)
            lineTo(w * 0.91f, h * 0.16f)
            quadraticTo(w * 0.95f, h * 0.20f, w * 0.91f, h * 0.24f)
            lineTo(w * 0.59f, h * 0.56f)
            close()
        }
        drawPath(note, tint, style = stroke)
        val progress = writeProgress()
        val contact = minOf(progress, 1f - progress).div(0.24f).coerceIn(0f, 1f)
        val written = ((progress - 0.24f) / 0.52f).coerceIn(0f, 1f)
        if (written > 0f && contact > 0f) {
            drawLine(
                color = tint,
                start = Offset(w * 0.20f, h * 0.70f),
                end = Offset(w * (0.20f + 0.20f * written), h * 0.70f),
                strokeWidth = stroke.width,
                cap = StrokeCap.Round,
                alpha = contact
            )
        }
        translate(left = -w * 0.20f * (1f - written) * contact, top = h * 0.09f * contact) {
            drawPath(pencil, tint, style = stroke)
        }
    }
}

@Composable
private fun ProviderSwitcher(
    selected: AiProvider,
    enabled: Boolean,
    onSelect: (AiProvider) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalTejColors.current
    val spacing = 2.dp
    var geminiWidth by remember { mutableStateOf(0) }
    val selection by animateFloatAsState(
        targetValue = if (selected == AiProvider.GEMINI) 0f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "provider highlight"
    )
    Row(
        modifier = modifier
            .selectableGroup()
            .alpha(if (enabled) 1f else 0.55f)
            .clip(CircleShape)
            .background(palette.Surface)
            .border(1.dp, palette.Outline, CircleShape)
            .padding(2.dp)
            .drawBehind {
                val firstWidth = geminiWidth.toFloat()
                val secondStart = firstWidth + spacing.toPx()
                if (firstWidth <= 0f || secondStart >= size.width) return@drawBehind

                val progress = selection.coerceIn(0f, 1f)
                val width = firstWidth + (size.width - secondStart - firstWidth) * progress
                val start = secondStart * progress
                val left = if (layoutDirection == LayoutDirection.Rtl) size.width - start - width else start
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(palette.UserStart, palette.UserEnd),
                        startX = left,
                        endX = left + width
                    ),
                    topLeft = Offset(left, 0f),
                    size = Size(width, size.height),
                    cornerRadius = CornerRadius(size.height / 2f)
                )
            },
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AiProvider.entries.forEach { option ->
            val isSelected = option == selected
            Row(
                modifier = Modifier
                    .onSizeChanged { if (option == AiProvider.GEMINI) geminiWidth = it.width }
                    .clip(CircleShape)
                    .selectable(selected = isSelected, enabled = enabled, role = Role.Tab) {
                        if (!isSelected) onSelect(option)
                    }
                    .padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val logo = when (option) {
                    AiProvider.GEMINI -> R.drawable.ic_provider_gemini
                    AiProvider.GROQ -> R.drawable.ic_provider_groq
                }
                Image(
                    painter = painterResource(logo),
                    contentDescription = if (isSelected) null else option.label,
                    colorFilter = if (!palette.isDark && !isSelected) {
                        ColorFilter.tint(if (option == AiProvider.GEMINI) palette.Accent else Color(0xFFBA3E29))
                    } else null,
                    modifier = Modifier.size(20.dp)
                )
                AnimatedVisibility(
                    visible = isSelected,
                    enter = expandHorizontally(expandFrom = Alignment.Start) + fadeIn(),
                    exit = shrinkHorizontally(shrinkTowards = Alignment.Start) + fadeOut()
                ) {
                    Text(
                        text = option.label,
                        modifier = Modifier.padding(start = 4.dp),
                        color = Color.White,
                        style = tightLine(11.sp, 14.sp),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun CreatorLink(showCredit: Boolean, onClick: () -> Unit) {
    val palette = LocalTejColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "press"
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
            text = "TEJ AI",
            color = palette.TextPrimary,
            style = tightLine(20.sp, 22.sp),
            fontFamily = FontFamily(Font(R.font.playfair_display_regular))
        )
        AnimatedVisibility(
            visible = showCredit,
            enter = expandVertically(tween(160)) + fadeIn(tween(160)),
            exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
        ) {
            Column(Modifier.padding(top = HeaderLineGap)) { CreatorCredit() }
        }
    }
}

@Composable
private fun CreatorCredit() {
    val palette = LocalTejColors.current
    val online = rememberInternetAvailable()
    val tint = if (online) {
        rememberInfiniteTransition(label = "creator").animateColor(
            initialValue = palette.Accent,
            targetValue = palette.AccentAlt,
            animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Reverse),
            label = "tint"
        ).value
    } else {
        Color.White
    }
    Text(
        text = "Created By Tejas Londhe",
        modifier = if (!online && !palette.isDark) {
            Modifier.background(Color(0xFF333852), RoundedCornerShape(4.dp)).padding(horizontal = 3.dp)
        } else Modifier,
        color = tint,
        style = tightLine(11.sp, 13.sp),
        fontWeight = FontWeight.Medium
    )
}

@Composable
private fun rememberInternetAvailable(): Boolean {
    val context = LocalContext.current
    val connectivity = remember(context) {
        context.getSystemService(ConnectivityManager::class.java)
    }

    fun hasInternet(): Boolean =
        connectivity.getNetworkCapabilities(connectivity.activeNetwork)
            ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true

    var online by remember(connectivity) { mutableStateOf(hasInternet()) }
    DisposableEffect(connectivity) {
        val mainHandler = Handler(Looper.getMainLooper())
        var observing = true
        val refresh = Runnable { if (observing) online = hasInternet() }
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                mainHandler.post(refresh)
            }

            override fun onLost(network: Network) {
                mainHandler.post(refresh)
            }
        }
        connectivity.registerDefaultNetworkCallback(callback)
        refresh.run()
        onDispose {
            observing = false
            connectivity.unregisterNetworkCallback(callback)
            mainHandler.removeCallbacks(refresh)
        }
    }
    return online
}

private val HeaderLineGap = 2.dp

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
    val palette = LocalTejColors.current
    Image(
        painter = painterResource(R.mipmap.ic_launcher_foreground),
        contentDescription = "Tej AI logo",
        colorFilter = if (palette.isDark) null else ColorFilter.tint(palette.TextPrimary),
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                // Offset the safe-area padding built into the launcher foreground.
                scaleX = 1.7f
                scaleY = 1.7f
            }
    )
}

// ---------------------------------------------------------------------------------------------
// Messages
// ---------------------------------------------------------------------------------------------

@Composable
private fun MessageRow(
    message: ChatMessage,
    isStreaming: Boolean,
    speech: ReplySpeech,
    onVisibleReply: (Long, String) -> Unit
) {
    if (message.isUser) {
        UserBubble(message.id, message.text, message.image)
    } else {
        AiBubble(message, isStreaming, speech, onVisibleReply)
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
    val palette = LocalTejColors.current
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
                .background(Brush.linearGradient(listOf(palette.UserStart, palette.UserEnd)))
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
private fun AiBubble(
    message: ChatMessage,
    isStreaming: Boolean,
    speech: ReplySpeech,
    onVisibleReply: (Long, String) -> Unit
) {
    val palette = LocalTejColors.current
    val clipboard = LocalClipboardManager.current
    var copyFeedback by remember { mutableIntStateOf(0) }
    LaunchedEffect(copyFeedback) {
        if (copyFeedback > 0) {
            delay(1500)
            copyFeedback = 0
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
    LaunchedEffect(message.id, message.animate) {
        if (!message.animate || revealed == Int.MAX_VALUE) return@LaunchedEffect
        while (true) {
            val total = latestEnds.size
            if (revealed < total) {
                val backlog = total - revealed
                revealed += when {
                    backlog > 30 -> 4
                    backlog > 12 -> 2
                    else -> 1
                }
                delay(22)
            } else if (!latestStreaming) {
                revealed = Int.MAX_VALUE
                break
            } else {
                delay(20)
            }
        }
    }
    val finished = !message.animate || revealed == Int.MAX_VALUE
    val visibleText = when {
        finished || revealed >= wordEnds.size -> message.text
        revealed <= 0 -> ""
        else -> message.text.substring(0, wordEnds[revealed - 1])
    }
    if (isStreaming) SideEffect { onVisibleReply(message.id, visibleText) }
    val showTypingDots = !message.isError && visibleText.isEmpty()

    val shape = RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 20.dp)
    val background = if (message.isError) palette.ErrorBg else palette.Surface
    val borderColor = if (message.isError) palette.ErrorBorder else palette.Outline

    Box(
        modifier = Modifier.fillMaxWidth().padding(end = ReplyEndInset)
    ) {
        Column(
            modifier = Modifier
                .drawWithCache {
                    val bubblePath = Path().apply {
                        addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache))
                    }
                    onDrawWithContent {
                        clipPath(bubblePath) { this@onDrawWithContent.drawContent() }
                    }
                }
                .background(background)
                .border(1.dp, borderColor, shape)
                .padding(
                    horizontal = if (showTypingDots) 12.dp else 14.dp,
                    vertical = if (showTypingDots) 4.dp else 10.dp
                )
        ) {
            when {
                message.isError -> Text(
                    text = message.text,
                    color = palette.ErrorText,
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                )

                showTypingDots -> TypingDots()

                else -> {
                    val actionsEnabled = !isStreaming && finished
                    val speaking = speech.activeMessageId == message.id
                    Row(verticalAlignment = Alignment.Top) {
                        Box(Modifier.weight(1f, fill = false).padding(top = 4.dp)) {
                            SelectionContainer {
                                MarkdownText(visibleText)
                            }
                        }
                        Spacer(Modifier.width(6.dp))
                        SpeakButton(
                            speaking = speaking,
                            enabled = actionsEnabled || speaking,
                            onClick = { if (speaking) speech.stop() else speech.speak(message) }
                        )
                        CopyButton(
                            copied = copyFeedback > 0,
                            enabled = actionsEnabled,
                            onClick = {
                                clipboard.setText(AnnotatedString(message.text))
                                copyFeedback++
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeakButton(speaking: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val palette = LocalTejColors.current
    Box(
        modifier = Modifier.size(32.dp)
            .alpha(if (enabled) 1f else 0.3f)
            .clip(CircleShape)
            .semantics { contentDescription = if (speaking) "Stop reading reply" else "Read reply aloud" }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Crossfade(speaking, animationSpec = tween(160), label = "speechIcon") { playing ->
            Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                if (playing) {
                    val pulse by rememberInfiniteTransition(label = "speechPulse").animateFloat(
                        initialValue = 0f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(tween(850)),
                        label = "speechRing"
                    )
                    Canvas(Modifier.fillMaxSize()) {
                        drawCircle(
                            color = palette.Accent,
                            radius = (9f + 5f * pulse).dp.toPx(),
                            alpha = 0.65f * (1f - pulse),
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }
                    Box(Modifier.size(11.dp).background(palette.Accent, RoundedCornerShape(2.dp)))
                } else {
                    SpeakerGlyph(palette.TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun SpeakerGlyph(tint: Color) {
    Canvas(Modifier.size(17.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val cone = Path().apply {
            moveTo(w * 0.08f, h * 0.37f)
            lineTo(w * 0.24f, h * 0.37f)
            lineTo(w * 0.49f, h * 0.14f)
            lineTo(w * 0.49f, h * 0.86f)
            lineTo(w * 0.24f, h * 0.63f)
            lineTo(w * 0.08f, h * 0.63f)
            close()
        }
        drawPath(cone, tint, style = stroke)
        for (radius in listOf(0.20f, 0.35f)) {
            drawArc(
                color = tint, startAngle = -50f, sweepAngle = 100f, useCenter = false,
                topLeft = Offset(w * (0.59f - radius), h * (0.50f - radius)),
                size = Size(w * radius * 2f, h * radius * 2f), style = stroke
            )
        }
    }
}

/** Copy icon (two overlapping sheets); turns into a green check for a moment after copying. */
@Composable
private fun CopyButton(copied: Boolean, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalTejColors.current
    val pop by animateFloatAsState(
        targetValue = if (copied) 1.15f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "copyPop"
    )
    val checkProgress by animateFloatAsState(
        targetValue = if (copied) 1f else 0f,
        animationSpec = tween(190),
        label = "copyCheck"
    )
    val tint = if (copied) palette.Online else palette.TextSecondary
    Box(
        modifier = modifier
            .size(32.dp)
            .alpha(if (enabled) 1f else 0.3f)
            .clip(CircleShape)
            .semantics { contentDescription = if (copied) "Reply copied" else "Copy reply" }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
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
                val measure = PathMeasure().apply { setPath(check, forceClosed = false) }
                val visibleCheck = Path()
                measure.getSegment(0f, checkProgress * measure.length, visibleCheck)
                drawPath(
                    visibleCheck, tint,
                    style = Stroke(width = w * 1.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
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
                    color = palette.Surface,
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
    val palette = LocalTejColors.current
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
                    .background(palette.TextSecondary, CircleShape)
            )
        }
    }
}

private val ReplyEndInset = 24.dp

@Composable
private fun Suggestions(ideas: List<Suggestion>, followUps: Boolean, onPick: (String) -> Unit) {
    val palette = LocalTejColors.current
    val chip = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier.fillMaxWidth().padding(end = if (followUps) ReplyEndInset else 0.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = if (followUps) "ASK NEXT" else "TRY ASKING",
            color = palette.TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(bottom = 2.dp)
        )
        ideas.forEach { (emoji, prompt) ->
            val itemModifier = Modifier
                .then(if (followUps) Modifier.fillMaxWidth() else Modifier)
                .clip(chip)
                .background(palette.Surface)
                .border(1.dp, palette.Outline, chip)
                .clickable { onPick(prompt) }
                .padding(horizontal = 14.dp, vertical = 10.dp)
            if (followUps) {
                Row(itemModifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(emoji, fontSize = 14.sp)
                    Text(prompt, color = palette.TextPrimary, fontSize = 14.sp)
                }
            } else {
                Text("$emoji  $prompt", modifier = itemModifier, color = palette.TextPrimary, fontSize = 14.sp)
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Input
// ---------------------------------------------------------------------------------------------

@Composable
private fun LimitReachedNotice(messageLimit: Int) {
    val palette = LocalTejColors.current
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .clip(shape)
            .background(palette.Surface)
            .border(1.dp, palette.Outline, shape)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Chat locked",
            color = palette.TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "You've used all $messageLimit messages on this device. " +
                "Thanks for testing my app! I hope I'll be able to build more projects like this in the future.",
            color = palette.TextSecondary,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
    }
}

private enum class PhotoSource { CAMERA, GALLERY }

@Composable
private fun InputBar(
    conversationId: Long,
    value: String,
    onValueChange: (String) -> Unit,
    isGenerating: Boolean,
    hasImage: Boolean,
    loadingImage: Boolean,
    onChoosePhoto: () -> Unit,
    onTakePhoto: () -> Unit,
    onStop: () -> Unit,
    onSend: () -> Unit
) {
    val palette = LocalTejColors.current
    val canSend = (value.isNotBlank() || hasImage) && !isGenerating
    val barShape = RoundedCornerShape(28.dp)
    var sendRequested by remember(conversationId) { mutableStateOf(false) }
    val sendProgress = remember(conversationId) { Animatable(0f) }
    val maySend by rememberUpdatedState(canSend)
    val sendMessage by rememberUpdatedState(onSend)
    var pendingPhotoSource by remember { mutableStateOf<PhotoSource?>(null) }
    val canAttach = !isGenerating && !loadingImage && !sendRequested
    val mayLaunchAttachment by rememberUpdatedState(canAttach)
    val openCamera by rememberUpdatedState(onTakePhoto)
    val openGallery by rememberUpdatedState(onChoosePhoto)
    val photoPulse = remember { Animatable(0f) }

    fun requestSend() {
        if (canSend && !sendRequested && pendingPhotoSource == null) sendRequested = true
    }

    LaunchedEffect(conversationId, sendRequested) {
        if (!sendRequested) return@LaunchedEffect
        try {
            sendProgress.animateTo(1f, tween(durationMillis = 140))
            if (maySend) sendMessage()
            sendProgress.snapTo(0f)
        } finally {
            sendRequested = false
        }
    }

    LaunchedEffect(pendingPhotoSource) {
        val source = pendingPhotoSource ?: return@LaunchedEffect
        try {
            photoPulse.animateTo(0f, keyframes {
                durationMillis = 160
                0f at 0
                1f at 70
            })
            if (mayLaunchAttachment) {
                when (source) {
                    PhotoSource.CAMERA -> openCamera()
                    PhotoSource.GALLERY -> openGallery()
                }
            }
        } finally {
            pendingPhotoSource = null
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .clip(barShape)
            .background(palette.Surface)
            .border(1.dp, palette.Outline, barShape)
            .padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PhotoButton(
            label = "Take photo",
            enabled = canAttach,
            onClick = { if (pendingPhotoSource == null) pendingPhotoSource = PhotoSource.CAMERA }
        ) { tint ->
            CameraGlyph(tint) { if (pendingPhotoSource == PhotoSource.CAMERA) photoPulse.value else 0f }
        }
        Spacer(Modifier.width(4.dp))
        PhotoButton(
            label = "Choose from gallery",
            enabled = canAttach,
            highlighted = hasImage,
            onClick = { if (pendingPhotoSource == null) pendingPhotoSource = PhotoSource.GALLERY }
        ) { tint ->
            ImageGlyph(tint, Modifier.graphicsLayer {
                val lift = if (pendingPhotoSource == PhotoSource.GALLERY) photoPulse.value else 0f
                translationY = -3.dp.toPx() * lift
                rotationZ = -10f * lift
            })
        }

        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            textStyle = TextStyle(color = palette.TextPrimary, fontSize = 16.sp, lineHeight = 22.sp),
            cursorBrush = SolidColor(palette.Accent),
            maxLines = 5,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { requestSend() }),
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(
                            text = if (hasImage) "Ask about this image…" else "Message Tej AI…",
                            color = palette.TextSecondary,
                            fontSize = 16.sp
                        )
                    }
                    innerTextField()
                }
            }
        )

        Spacer(Modifier.width(8.dp))

        val sendBackground = if (isGenerating) {
            SolidColor(palette.UserEnd)
        } else if (canSend) {
            Brush.linearGradient(listOf(palette.UserStart, palette.UserEnd))
        } else {
            SolidColor(palette.SurfaceHigh)
        }
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(sendBackground)
                .semantics { contentDescription = if (isGenerating) "Stop response" else "Send message" }
                .clickable(enabled = isGenerating || canSend, role = Role.Button) {
                    if (isGenerating) onStop() else requestSend()
                },
            contentAlignment = Alignment.Center
        ) {
            if (isGenerating) {
                Box(Modifier.size(14.dp).background(Color.White, RoundedCornerShape(3.dp)))
            } else {
                SendArrow(
                    tint = if (canSend) Color.White else palette.TextSecondary,
                    modifier = Modifier.graphicsLayer {
                        val flight = sendProgress.value
                        translationY = -9.dp.toPx() * flight
                        scaleX = 1f + 0.12f * flight
                        scaleY = scaleX
                        alpha = 1f - 0.65f * flight
                    }
                )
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
    val palette = LocalTejColors.current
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
                    .background(palette.Surface)
                    .border(1.dp, palette.Outline, thumbShape),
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
                        color = palette.Accent
                    )
                }
            }
            if (image != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(palette.SurfaceHigh)
                        .border(1.dp, palette.Outline, CircleShape)
                        .clickable(onClick = onRemove),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "✕", color = palette.TextPrimary, fontSize = 10.sp)
                }
            }
        }

        if (image != null) {
            Spacer(Modifier.width(12.dp))
            Text(
                text = "📄 Extract text",
                color = palette.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .popIn(key = "extract-pill", from = 0.5f, delayMs = 150, origin = TransformOrigin(0f, 0.5f))
                    .alpha(if (enabled) 1f else 0.4f)
                    .clip(pill)
                    .background(palette.Surface)
                    .border(1.dp, palette.Accent, pill)
                    .clickable(enabled = enabled, onClick = onExtractText)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun PhotoButton(
    label: String,
    enabled: Boolean,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit
) {
    val palette = LocalTejColors.current
    Box(
        modifier = Modifier
            .size(40.dp)
            .alpha(if (enabled) 1f else 0.5f)
            .clip(CircleShape)
            .background(if (highlighted) palette.InlineCodeBg else palette.SurfaceHigh)
            .semantics { contentDescription = label }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        icon(if (highlighted) palette.Accent else palette.TextSecondary)
    }
}

@Composable
private fun CameraGlyph(tint: Color, shutter: () -> Float) {
    Canvas(Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val body = Path().apply {
            moveTo(w * 0.10f, h * 0.29f)
            lineTo(w * 0.30f, h * 0.29f)
            lineTo(w * 0.38f, h * 0.15f)
            lineTo(w * 0.62f, h * 0.15f)
            lineTo(w * 0.70f, h * 0.29f)
            lineTo(w * 0.90f, h * 0.29f)
            lineTo(w * 0.90f, h * 0.85f)
            lineTo(w * 0.10f, h * 0.85f)
            close()
        }
        drawPath(body, tint, style = stroke)
        val lensCenter = Offset(w * 0.5f, h * 0.56f)
        val flash = shutter()
        if (flash > 0f) {
            drawCircle(tint, radius = w * 0.15f, center = lensCenter, alpha = flash)
        }
        drawCircle(tint, radius = w * (0.16f - 0.04f * flash), center = lensCenter, style = stroke)
    }
}

@Composable
private fun ImageGlyph(tint: Color, modifier: Modifier) {
    Canvas(modifier = modifier.size(22.dp)) {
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
private fun SendArrow(tint: Color, modifier: Modifier) {
    Canvas(modifier = modifier.size(20.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 2.4.dp.toPx()
        drawLine(tint, Offset(w / 2, h * 0.85f), Offset(w / 2, h * 0.16f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.2f, h * 0.45f), Offset(w / 2, h * 0.14f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.8f, h * 0.45f), Offset(w / 2, h * 0.14f), stroke, StrokeCap.Round)
    }
}
