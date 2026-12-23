package com.denmark.assistant.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.default.Chat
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.denmark.assistant.model.ChatMessage
import com.denmark.assistant.model.DenmarkAction
import com.denmark.assistant.ui.theme.DenmarkSurface

@Composable
fun ChatBubble(
    message: ChatMessage,
    modifier: Modifier = Modifier,
    onActionClick: (DenmarkAction) -> Unit = {}
) {
    val isUser = message.isUser
    val showAction = message.action != null && message.action !is DenmarkAction.None
    var expanded by remember { mutableStateOf(false) }
    
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .animateContentSize(animationSpec = spring(dampingRatio = 0.8f, stiffness = 150f)),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Column(
            crossAxisSize = androidx.compose.foundation.layout.CrossAxisSize.Wrap,
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
        ) {
            // Message bubble
            DenmarkSurface(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .padding(bottom = if (showAction && expanded) 4.dp else 0.dp),
                shape = RoundedCornerShape(20.dp),
                color = if (isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                contentColor = if (isUser) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                border = if (!isUser) androidx.compose.ui.graphics.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    crossAxisSize = androidx.compose.foundation.layout.CrossAxisSize.Wrap
                ) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (isUser) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Action badge
            if (showAction) {
                val action = message.action
                if (action != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .padding(top = 4.dp),
                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                    ) {
                        ActionBadge(
                            action = action,
                            result = message.actionResult,
                            onClick = { onActionClick(action) },
                            expanded = expanded,
                            onExpandClick = { expanded = !expanded }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ActionBadge(
    action: DenmarkAction,
    result: String?,
    onClick: () -> Unit,
    expanded: Boolean,
    onExpandClick: () -> Unit
) {
    val (icon, label, color) = getActionInfo(action)
    
    DenmarkSurface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        color = color.copy(alpha = 0.15f),
        contentColor = color,
        border = androidx.compose.ui.graphics.BorderStroke(1.dp, color.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(16.dp).padding(end = 8.dp)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = color
                    )
                }
                if (result != null) {
                    Icon(
                        imageVector = if (expanded) ExpandLess else ExpandMore,
                        contentDescription = "Expand",
                        tint = color.copy(alpha = 0.7f),
                        modifier = Modifier
                            .size(20.dp)
                            .fillMaxWidth()
                            .wrapContentSize(Alignment.End)
                            .clickable { onExpandClick() }
                            .padding(start = 8.dp)
                    )
                }
            }
            
            if (expanded && result != null) {
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Text(
                        text = result,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        maxLines = 5,
                        overflow = androidx.compose.ui.text.TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun getActionInfo(action: DenmarkAction): Pair<ImageVector, String, Color> {
    return when (action) {
        is DenmarkAction.YouTubeSearch, is DenmarkAction.YouTubePlay ->
            PlayCircle to "YouTube" to MaterialTheme.colorScheme.primary
        is DenmarkAction.OpenApp ->
            Apps to "Open App" to MaterialTheme.colorScheme.secondary
        is DenmarkAction.Dial, is DenmarkAction.Call ->
            Call to "Call" to MaterialTheme.colorScheme.tertiary
        is DenmarkAction.Sms ->
            Message to "SMS" to MaterialTheme.colorScheme.tertiary
        is DenmarkAction.WhatsApp ->
            Chat to "WhatsApp" to Color(0xFF25D366)
        is DenmarkAction.WebSearch, is DenmarkAction.OpenUrl ->
            Language to "Web" to MaterialTheme.colorScheme.primary
        is DenmarkAction.MapsNavigate ->
            Map to "Maps" to MaterialTheme.colorScheme.secondary
        is DenmarkAction.Torch, is DenmarkAction.Volume, is DenmarkAction.SetAlarm, is DenmarkAction.SetTimer,
             is DenmarkAction.OpenSettings, is DenmarkAction.SystemGlobal ->
            Settings to "System" to MaterialTheme.colorScheme.primary
        is DenmarkAction.AccessibilityClick, is DenmarkAction.AccessibilityTap, is DenmarkAction.AccessibilitySwipe,
             is DenmarkAction.AccessibilityScroll, is DenmarkAction.AccessibilityType ->
            TouchApp to "Accessibility" to MaterialTheme.colorScheme.secondary
        else ->
            Info to "Action" to MaterialTheme.colorScheme.onSurfaceVariant
    }
}