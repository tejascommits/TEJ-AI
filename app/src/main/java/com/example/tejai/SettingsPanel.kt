package com.example.tejai

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tejai.ui.theme.AppAppearance
import com.example.tejai.ui.theme.LocalTejColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun SettingsPanel(
    appearance: AppAppearance,
    onAppearanceChange: (AppAppearance) -> Unit,
    showCreatorCredit: Boolean,
    onCreatorCreditChange: (Boolean) -> Unit,
    hasApiKey: (AiProvider) -> Boolean,
    hasSavedApiKey: (AiProvider) -> Boolean,
    onSaveApiKey: (AiProvider, String) -> Unit,
    memories: List<String>,
    onAddMemory: (String) -> Unit,
    onForgetMemory: (String) -> Unit,
    savedChatCount: Int,
    canClearHistory: Boolean,
    clearingHistory: Boolean,
    clearHistoryFailed: Boolean,
    onClearHistory: () -> Unit,
    onClose: () -> Unit
) {
    val palette = LocalTejColors.current
    var editingMemory by rememberSaveable { mutableStateOf(false) }
    var editingApiKey by rememberSaveable { mutableStateOf<AiProvider?>(null) }
    var confirmClearHistory by rememberSaveable { mutableStateOf(false) }
    var draft by rememberSaveable { mutableStateOf("") }
    val interaction = remember { MutableInteractionSource() }
    val panelShape = RoundedCornerShape(18.dp)

    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.BackgroundTop, palette.Background)))
            .clickable(interactionSource = interaction, indication = null) {}
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Settings", Modifier.weight(1f), color = palette.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            RoundIconButton(onClick = onClose, label = "Close settings") {
                Text("×", color = palette.TextPrimary, fontSize = 23.sp)
            }
        }
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("API keys", color = palette.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AiProvider.entries.forEach { provider ->
                    TextButton(onClick = { editingApiKey = provider }) {
                        Text(if (hasApiKey(provider)) "${provider.label} key set" else "Add ${provider.label} key")
                    }
                }
            }
            Text("Appearance", color = palette.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Row(
                Modifier.fillMaxWidth().selectableGroup()
                    .background(palette.Surface, panelShape)
                    .border(1.dp, palette.Outline, panelShape)
                    .padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AppAppearance.entries.forEach { option ->
                    val selected = appearance == option
                    val shape = RoundedCornerShape(13.dp)
                    val selectionFill by animateColorAsState(
                        targetValue = if (selected) palette.InlineCodeBg else Color.Transparent,
                        animationSpec = tween(180),
                        label = "appearance selection"
                    )
                    val selectionText by animateColorAsState(
                        targetValue = if (selected) palette.Accent else palette.TextSecondary,
                        animationSpec = tween(180),
                        label = "appearance label"
                    )
                    Box(
                        modifier = Modifier.weight(1f).clip(shape)
                            .background(selectionFill)
                            .selectable(selected, role = Role.RadioButton) { onAppearanceChange(option) }
                            .padding(horizontal = 4.dp, vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            option.label,
                            color = selectionText,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 14.sp
                        )
                    }
                }
            }
            SettingsToggle("Show creator credit", showCreatorCredit, onCreatorCreditChange)
            Spacer(Modifier.height(4.dp))
            Text("Personalization", color = palette.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Column(
                Modifier.fillMaxWidth()
                    .animateContentSize(tween(180))
                    .background(palette.Surface, panelShape)
                    .border(1.dp, palette.Outline, panelShape)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Saved memory", color = palette.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "Gemini and Groq use these preferences and facts across chats.",
                    color = palette.TextSecondary, fontSize = 13.sp
                )
                if (memories.isEmpty()) {
                    Text("No memories saved yet.", color = palette.TextSecondary, fontSize = 13.sp)
                }
                memories.asReversed().forEach { memory ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(memory, Modifier.weight(1f), color = palette.TextPrimary, fontSize = 14.sp)
                        TextButton(onClick = { onForgetMemory(memory) }) {
                            Text("Forget", color = palette.ErrorText)
                        }
                    }
                }
                TextButton(onClick = {
                    draft = ""
                    editingMemory = true
                }) {
                    Text("Add memory", color = palette.Accent, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(4.dp))
            Text("History", color = palette.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Column(
                Modifier.fillMaxWidth()
                    .animateContentSize(tween(180))
                    .background(palette.Surface, panelShape)
                    .border(1.dp, palette.Outline, panelShape)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val historyStatus = when {
                    clearingHistory -> "Clearing history…"
                    savedChatCount == 0 -> "No saved chats."
                    savedChatCount == 1 -> "1 saved chat"
                    else -> "$savedChatCount saved chats"
                }
                Text(historyStatus, color = palette.TextSecondary, fontSize = 13.sp)
                if (clearHistoryFailed) {
                    Text("Couldn't clear history. Try again.", color = palette.ErrorText, fontSize = 13.sp)
                }
                TextButton(enabled = canClearHistory, onClick = { confirmClearHistory = true }) {
                    Text(
                        "Clear all history",
                        color = if (canClearHistory) palette.ErrorText else palette.TextSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    editingApiKey?.let { provider ->
        var keyDraft by remember(provider) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { editingApiKey = null },
            title = { Text("${provider.label} API key") },
            text = {
                OutlinedTextField(
                    value = keyDraft,
                    onValueChange = { keyDraft = it },
                    label = { Text("Paste your API key") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )
            },
            dismissButton = {
                TextButton(onClick = { editingApiKey = null }) { Text("Cancel") }
                if (hasSavedApiKey(provider)) {
                    TextButton(onClick = {
                        onSaveApiKey(provider, "")
                        editingApiKey = null
                    }) { Text("Remove", color = palette.ErrorText) }
                }
            },
            confirmButton = {
                TextButton(enabled = keyDraft.isNotBlank(), onClick = {
                    onSaveApiKey(provider, keyDraft)
                    editingApiKey = null
                }) { Text("Save") }
            }
        )
    }
    if (editingMemory) {
        AlertDialog(
            onDismissRequest = { editingMemory = false },
            title = { Text("Add memory") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= MemoryEntryLimit) draft = it },
                    label = { Text("What should TEJ AI remember?") },
                    placeholder = { Text("Use emojis in your replies") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4
                )
            },
            dismissButton = { TextButton(onClick = { editingMemory = false }) { Text("Cancel") } },
            confirmButton = {
                TextButton(enabled = draft.isNotBlank(), onClick = {
                    onAddMemory(draft)
                    editingMemory = false
                }) { Text("Save") }
            }
        )
    }
    if (confirmClearHistory) {
        AlertDialog(
            onDismissRequest = { confirmClearHistory = false },
            title = { Text("Clear all history?") },
            text = { Text("This deletes all saved conversations on this device and starts a fresh chat.") },
            dismissButton = {
                TextButton(onClick = { confirmClearHistory = false }) { Text("Cancel") }
            },
            confirmButton = {
                TextButton(enabled = canClearHistory, onClick = {
                    confirmClearHistory = false
                    onClearHistory()
                }) {
                    Text("Clear history", color = palette.ErrorText)
                }
            }
        )
    }
}

@Composable
private fun SettingsToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val palette = LocalTejColors.current
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier.fillMaxWidth().clip(shape)
            .background(palette.Surface)
            .border(1.dp, palette.Outline, shape)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(label, Modifier.weight(1f), color = palette.TextPrimary, fontSize = 15.sp)
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
internal fun SettingsIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(19.dp)) {
        val outline = Path()
        val innerRadius = size.minDimension * 0.35f
        val outerRadius = size.minDimension * 0.45f
        val toothAngles = listOf(-0.5, -0.22, -0.15, 0.15, 0.22)
        for (tooth in 0 until 8) {
            toothAngles.forEachIndexed { point, offset ->
                val angle = (tooth + offset) * PI / 4
                val radius = if (point == 2 || point == 3) outerRadius else innerRadius
                val position = Offset(
                    center.x + cos(angle).toFloat() * radius,
                    center.y + sin(angle).toFloat() * radius
                )
                if (tooth == 0 && point == 0) outline.moveTo(position.x, position.y)
                else outline.lineTo(position.x, position.y)
            }
        }
        outline.close()
        val stroke = Stroke(width = 1.3.dp.toPx(), join = StrokeJoin.Round)
        drawPath(outline, tint, style = stroke)
        drawCircle(tint, radius = size.minDimension * 0.15f, style = stroke)
    }
}
