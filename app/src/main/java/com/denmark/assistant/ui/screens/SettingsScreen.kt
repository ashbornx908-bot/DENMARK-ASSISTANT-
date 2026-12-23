package com.denmark.assistant.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.denmark.assistant.model.ApiTestResult
import com.denmark.assistant.ui.theme.DenmarkSurface
import com.denmark.assistant.ui.theme.DenmarkTheme

@Composable
fun SettingsScreen(
    geminiApiKey: String,
    geminiModel: String,
    elevenLabsApiKey: String,
    elevenLabsVoiceId: String,
    forceAndroidTts: Boolean,
    speechLanguage: String,
    ttsPitch: Float,
    ttsRate: Float,
    autoClickYouTube: Boolean,
    useDirectCall: Boolean,
    isAccessibilityConnected: Boolean,
    geminiApiKeyStatus: ApiTestResult?,
    elevenLabsApiKeyStatus: ApiTestResult?,
    onGeminiKeyChange: (String) -> Unit,
    onGeminiModelChange: (String) -> Unit,
    onElevenLabsKeyChange: (String) -> Unit,
    onElevenLabsVoiceIdChange: (String) -> Unit,
    onForceAndroidTtsChange: (Boolean) -> Unit,
    onSpeechLanguageChange: (String) -> Unit,
    onTtsPitchChange: (Float) -> Unit,
    onTtsRateChange: (Float) -> Unit,
    onAutoClickYouTubeChange: (Boolean) -> Unit,
    onUseDirectCallChange: (Boolean) -> Unit,
    onTestGeminiKey: () -> Unit,
    onTestElevenLabsKey: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onClearConversation: () -> Unit,
    onClearMemory: () -> Unit,
    onClose: () -> Unit
) {
    val showGeminiKey by remember { mutableStateOf(false) }
    val showElevenLabsKey by remember { mutableStateOf(false) }
    
    var geminiKeyText by remember { mutableStateOf(geminiApiKey) }
    var elevenLabsKeyText by remember { mutableStateOf(elevenLabsApiKey) }
    var geminiModelText by remember { mutableStateOf(geminiModel) }
    var voiceIdText by remember { mutableStateOf(elevenLabsVoiceId) }

    Box(modifier = Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {}

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Top
        ) {
            // Header
            SettingsHeader(onClose = onClose)

            // Content
            androidx.compose.foundation.layout.Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .verticalScroll(androidx.compose.foundation.rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Gemini AI Brain
                SettingsCard(
                    title = "Gemini AI Brain",
                    icon = Icons.Filled.Psychology,
                    expanded = true
                ) {
                    SettingsSection(
                        title = "API Key",
                        description = "Your Google Gemini API key"
                    ) {
                        ApiKeyInput(
                            value = geminiKeyText,
                            onValueChange = { text ->
                                geminiKeyText = text
                                onGeminiKeyChange(text)
                            },
                            showPassword = showGeminiKey,
                            onShowPasswordChange = { showGeminiKey = it },
                            testResult = geminiApiKeyStatus,
                            onTestClick = onTestGeminiKey,
                            placeholder = "Enter Gemini API Key"
                        )
                    }

                    SettingsSection(
                        title = "Model",
                        description = "Gemini model to use"
                    ) {
                        ModelSelector(
                            selectedModel = geminiModelText,
                            onModelChange = { model ->
                                geminiModelText = model
                                onGeminiModelChange(model)
                            }
                        )
                    }
                }

                // Voice Engine
                SettingsCard(
                    title = "Voice Engine",
                    icon = Icons.Filled.GraphicEq,
                    expanded = true
                ) {
                    SettingsSection(
                        title = "ElevenLabs API Key",
                        description = "Optional - for premium voice synthesis"
                    ) {
                        ApiKeyInput(
                            value = elevenLabsKeyText,
                            onValueChange = { text ->
                                elevenLabsKeyText = text
                                onElevenLabsKeyChange(text)
                            },
                            showPassword = showElevenLabsKey,
                            onShowPasswordChange = { showElevenLabsKey = it },
                            testResult = elevenLabsApiKeyStatus,
                            onTestClick = onTestElevenLabsKey,
                            placeholder = "Enter ElevenLabs API Key (Optional)"
                        )
                    }

                    SettingsSection(
                        title = "Voice ID",
                        description = "ElevenLabs voice ID (default: EXAVITQu4vr4xnSDxMaL)"
                    ) {
                        OutlinedTextField(
                            value = voiceIdText,
                            onValueChange = { text ->
                                voiceIdText = text
                                onElevenLabsVoiceIdChange(text)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = androidx.compose.ui.text.input.KeyboardOptions(keyboardType = KeyboardType.Text),
                            colors = TextFieldDefaults.outlinedTextFieldColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                placeholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        )
                    }

                    SettingsSection(
                        title = "Force Android TTS",
                        description = "Use built-in Android TTS instead of ElevenLabs"
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "Use Android TTS", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = forceAndroidTts,
                                onCheckedChange = onForceAndroidTtsChange,
                                colors = androidx.compose.material3.SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }

                // Speech & Language
                SettingsCard(
                    title = "Speech & Language",
                    icon = Icons.Filled.Language,
                    expanded = true
                ) {
                    SettingsSection(
                        title = "Speech Language",
                        description = "Language for voice recognition"
                    ) {
                        LanguageSelector(
                            selectedLanguage = speechLanguage,
                            onLanguageChange = onSpeechLanguageChange
                        )
                    }

                    SettingsSection(
                        title = "TTS Pitch",
                        description = "Voice pitch (0.7 - 1.3)"
                    ) {
                        SliderRow(
                            value = ttsPitch,
                            min = 0.7f,
                            max = 1.3f,
                            onValueChange = onTtsPitchChange,
                            valueText = "%.2f".format(ttsPitch)
                        )
                    }

                    SettingsSection(
                        title = "TTS Rate",
                        description = "Voice speed (0.7 - 1.4)"
                    ) {
                        SliderRow(
                            value = ttsRate,
                            min = 0.7f,
                            max = 1.4f,
                            onValueChange = onTtsRateChange,
                            valueText = "%.2f".format(ttsRate)
                        )
                    }
                }

                // Automation & Accessibility
                SettingsCard(
                    title = "Automation & Accessibility",
                    icon = Icons.Filled.TouchApp,
                    expanded = true
                ) {
                    SettingsSection(
                        title = "Auto-click YouTube",
                        description = "Automatically click first search result"
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(crossAxisSize = androidx.compose.foundation.layout.CrossAxisSize.Wrap) {
                                Text(text = "Auto-click first result", style = MaterialTheme.typography.bodyMedium)
                                Text(text = "Clicks first video after ~1.2s delay", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = autoClickYouTube,
                                onCheckedChange = onAutoClickYouTubeChange,
                                colors = androidx.compose.material3.SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }

                    SettingsSection(
                        title = "Direct Call",
                        description = "Use CALL_PHONE permission instead of dialer"
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(crossAxisSize = androidx.compose.foundation.layout.CrossAxisSize.Wrap) {
                                Text(text = "Call directly", style = MaterialTheme.typography.bodyMedium)
                                Text(text = "Requires CALL_PHONE permission", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = useDirectCall,
                                onCheckedChange = onUseDirectCallChange,
                                colors = androidx.compose.material3.SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }

                    SettingsSection(
                        title = "Accessibility Service",
                        description = isAccessibilityConnected ? "Connected and ready" : "Not enabled"
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            androidx.compose.material3.Text(
                                text = if (isAccessibilityConnected) "✓ Connected" else "✗ Disabled",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isAccessibilityConnected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
                            )
                            if (!isAccessibilityConnected) {
                                Button(onClick = onOpenAccessibilitySettings) {
                                    Text(text = "Enable")
                                }
                            }
                        }
                    }
                }

                // Memory & Maintenance
                SettingsCard(
                    title = "Memory & Maintenance",
                    icon = Icons.Filled.Storage,
                    expanded = true
                ) {
                    SettingsSection(
                        title = "Clear Conversation",
                        description = "Remove all chat history"
                    ) {
                        Button(
                            onClick = onClearConversation,
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(text = "Clear Conversation History")
                        }
                    }

                    SettingsSection(
                        title = "Clear Long-term Memory",
                        description = "Remove stored preferences and learned data"
                    ) {
                        Button(
                            onClick = onClearMemory,
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(text = "Clear Memory")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsHeader(onClose: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .height(56.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        IconButton(onClick = onClose) {
            Icon(
                imageVector = Close,
                contentDescription = "Close",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun SettingsCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    expanded: Boolean,
    content: @Composable () -> Unit
) {
    var isExpanded by remember { mutableStateOf(expanded) }
    
    DenmarkSurface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = spring(dampingRatio = 0.8f, stiffness = 150f)),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = androidx.compose.ui.graphics.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .clickable { isExpanded = !isExpanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp).padding(end = 12.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                    )
                }
                Icon(
                    imageVector = if (isExpanded) ExpandLess else ExpandMore,
                    contentDescription = "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
            }

            // Content
            if (isExpanded) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, bottom = 16.dp)
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
fun SettingsSection(
    title: String,
    description: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            crossAxisSize = androidx.compose.foundation.layout.CrossAxisSize.Wrap
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
            Text(text = description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        content()
    }
}

@Composable
fun ApiKeyInput(
    value: String,
    onValueChange: (String) -> Unit,
    showPassword: Boolean,
    onShowPasswordChange: (Boolean) -> Unit,
    testResult: ApiTestResult?,
    onTestClick: () -> Unit,
    placeholder: String
) {
    val maskedValue = if (showPassword) value else value.replace(/.(?=.{4})/, "•")
    
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = maskedValue,
            onValueChange = { onValueChange(it) },
            modifier = Modifier.fillMaxWidth().weight(1f),
            singleLine = true,
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = androidx.compose.ui.text.input.KeyboardOptions(keyboardType = KeyboardType.Text),
            colors = TextFieldDefaults.outlinedTextFieldColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                placeholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            ),
            placeholder = { Text(text = placeholder, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)) }
        )

        IconButton(onClick = { onShowPasswordChange(!showPassword) }) {
            Icon(
                imageVector = if (showPassword) VisibilityOff else Visibility,
                contentDescription = if (showPassword) "Hide" else "Show",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
        }

        Button(onClick = onTestClick) {
            Text(text = "Test")
        }
    }

    // Test result
    testResult?.let { result ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, start = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = when (result) {
                    is ApiTestResult.Success -> CheckCircle
                    is ApiTestResult.Error -> Error
                    is ApiTestResult.NetworkError -> WifiOff
                    else -> Help
                },
                contentDescription = null,
                tint = when (result) {
                    is ApiTestResult.Success -> MaterialTheme.colorScheme.tertiary
                    else -> MaterialTheme.colorScheme.error
                },
                modifier = Modifier.size(16.dp).padding(end = 8.dp)
            )
            Text(
                text = when (result) {
                    is ApiTestResult.Success -> "Valid (${result.message})"
                    is ApiTestResult.Error -> "Error ${result.code}: ${result.message}"
                    is ApiTestResult.NetworkError -> "Network: ${result.message}"
                    else -> "Unknown"
                },
                style = MaterialTheme.typography.bodySmall,
                color = when (result) {
                    is ApiTestResult.Success -> MaterialTheme.colorScheme.tertiary
                    else -> MaterialTheme.colorScheme.error
                }
            )
        }
    }
}

class PasswordVisualTransformation : VisualTransformation {
    override fun filter(text: androidx.compose.ui.text.AnnotatedString): androidx.compose.ui.text.TransformedText {
        val masked = text.text.replace(/.(?=.{4})/, "•")
        return androidx.compose.ui.text.TransformedText(
            androidx.compose.ui.text.AnnotatedString(masked),
            object : androidx.compose.ui.text.input.OffsetMapping {
                override fun originalToTransformed(offset: Int): Int = offset
                override fun transformedToOriginal(offset: Int): Int = offset
            }
        )
    }
}

@Composable
fun ModelSelector(selectedModel: String, onModelChange: (String) -> Unit) {
    val models = listOf(
        "gemini-2.5-flash" to "Gemini 2.5 Flash (Latest)",
        "gemini-2.0-flash" to "Gemini 2.0 Flash"
    )
    
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        models.forEach { (model, label) ->
            val isSelected = selectedModel == model
            DenmarkSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clickable { onModelChange(model) },
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                border = if (isSelected) androidx.compose.ui.graphics.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = label, style = MaterialTheme.typography.bodyMedium)
                    if (isSelected) {
                        Icon(
                            imageVector = Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LanguageSelector(selectedLanguage: String, onLanguageChange: (String) -> Unit) {
    val languages = listOf(
        "en-IN" to "English (India)",
        "hi-IN" to "हिंदी (India)",
        "en-US" to "English (US)"
    )
    
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        languages.forEach { (lang, label) ->
            val isSelected = selectedLanguage == lang
            DenmarkSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clickable { onLanguageChange(lang) },
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                border = if (isSelected) androidx.compose.ui.graphics.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = label, style = MaterialTheme.typography.bodyMedium)
                    if (isSelected) {
                        Icon(
                            imageVector = Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SliderRow(
    value: Float,
    min: Float,
    max: Float,
    onValueChange: (Float) -> Unit,
    valueText: String
) {
    var sliderValue by remember { mutableStateOf(value) }
    
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.material3.Slider(
                value = sliderValue,
                onValueChange = { v ->
                    sliderValue = v
                    onValueChange(v)
                },
                valueRange = min..max,
                steps = ((max - min) * 10).toInt(),
                modifier = Modifier.fillMaxWidth().weight(1f).padding(end = 16.dp),
                colors = androidx.compose.material3.SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant
                )
            )
            Text(text = valueText, style = MaterialTheme.typography.bodyMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
        }
    }
}