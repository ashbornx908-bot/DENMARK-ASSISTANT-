package com.denmark.assistant.ui.screens

import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.denmark.assistant.model.AssistantState
import com.denmark.assistant.model.DenmarkUiState
import com.denmark.assistant.ui.components.ChatBubble
import com.denmark.assistant.ui.components.InputBar
import com.denmark.assistant.ui.components.LiveOrb
import com.denmark.assistant.ui.components.QuickActionChips
import com.denmark.assistant.ui.theme.DenmarkSurface

@Composable
fun MainScreen(
    uiState: DenmarkUiState,
    onSendMessage: (String) -> Unit,
    onMicClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onAccessibilitySettingsClick: () -> Unit,
    onQuickAction: (String) -> Unit
) {
    val scrollState = rememberScrollState()
    val showAccessibilityPrompt = !uiState.isAccessibilityConnected && uiState.assistantState != AssistantState.IDLE
    
    Box(modifier = Modifier.fillMaxSize()) {
        // Background
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {}

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Top
        ) {
            // Top Bar
            TopBar(
                uiState = uiState,
                onSettingsClick = onSettingsClick,
                onAccessibilityClick = onAccessibilitySettingsClick
            )

            // Main Content
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Live Orb
                LiveOrb(
                    modifier = Modifier.fillMaxWidth().height(200.dp).padding(top = 8.dp),
                    state = uiState.assistantState,
                    rmsLevel = uiState.rmsLevel,
                    onClick = onMicClick
                )

                // Partial transcript when listening
                if (uiState.partialText.isNotBlank() && uiState.assistantState == AssistantState.LISTENING) {
                    PartialTranscript(text = uiState.partialText)
                }

                // Error banner
                uiState.errorMessage?.let { error ->
                    ErrorBanner(message = error, onDismiss = { /* handled by viewmodel */ })
                }

                // Chat history
                ChatHistory(
                    messages = uiState.messages,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(top = 8.dp, bottom = 8.dp)
                )

                // Quick actions
                QuickActionChips(onActionClick = onQuickAction)
            }

            // Input Bar
            InputBar(
                modifier = Modifier.fillMaxWidth(),
                hint = "Type or tap mic to speak…",
                onSend = onSendMessage,
                onMicClick = onMicClick,
                onSettingsClick = onSettingsClick,
                isListening = uiState.assistantState == AssistantState.LISTENING,
                partialText = uiState.partialText
            )
        }

        // Accessibility prompt overlay
        if (showAccessibilityPrompt) {
            AccessibilityPrompt(onClick = onAccessibilitySettingsClick)
        }
    }
}

@Composable
fun TopBar(
    uiState: DenmarkUiState,
    onSettingsClick: () -> Unit,
    onAccessibilityClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Title
        Column(
            crossAxisSize = androidx.compose.foundation.layout.CrossAxisSize.Wrap
        ) {
            Text(
                text = "DENMARK",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = getStatusText(uiState),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Status indicators
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Accessibility indicator
            Box(
                modifier = Modifier.size(8.dp),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.foundation.Canvas(modifier = Modifier.size(8.dp)) {
                    drawCircle(
                        color = if (uiState.isAccessibilityConnected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline,
                        center = androidx.compose.ui.geometry.Offset(4.dp.toPx(), 4.dp.toPx()),
                        radius = 4.dp.toPx()
                    )
                }
            }

            // Settings button
            IconButton(onClick = onSettingsClick) {
                Icon(
                    imageVector = Settings,
                    contentDescription = "Settings",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
fun PartialTranscript(text: String) {
    DenmarkSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(16.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
fun ErrorBanner(message: String, onDismiss: () -> Unit) {
    DenmarkSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .animateContentSize(animationSpec = tween(300)),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Close,
                    contentDescription = "Dismiss",
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun ChatHistory(messages: List<com.denmark.assistant.model.ChatMessage>, modifier: Modifier = Modifier) {
    androidx.compose.foundation.lazy.LazyColumn(
        modifier = modifier,
        reverseLayout = false,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(messages) { message ->
            ChatBubble(message = message)
        }
    }
}

@Composable
fun AccessibilityPrompt(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC000000)),
        contentAlignment = Alignment.Center
    ) {
        DenmarkSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = AccessibilityNew,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp).padding(bottom = 16.dp)
                )
                Text(
                    text = "Accessibility Required",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(top = 8.dp, bottom = 16.dp))
                Text(
                    text = "Enable Denmark Accessibility Service to use screen automation features like auto-click, swipe, and text input.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(top = 24.dp))
                androidx.compose.material3.Button(
                    onClick = onClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "Open Accessibility Settings", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

private fun getStatusText(uiState: DenmarkUiState): String {
    return when (uiState.assistantState) {
        AssistantState.IDLE -> if (uiState.isAccessibilityConnected) "Ready" else "Ready • Accessibility off"
        AssistantState.LISTENING -> "Listening…"
        AssistantState.THINKING -> "Thinking…"
        AssistantState.SPEAKING -> "Speaking…"
        AssistantState.ERROR -> "Error"
    }
}