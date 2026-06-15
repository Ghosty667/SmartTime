package com.example.smarttime.ui.screens.profile

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.toArgb
import com.example.smarttime.R
import com.example.smarttime.ui.viewmodel.ProfileViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: ProfileViewModel,
    onNavigateBack: () -> Unit
) {
    val user by viewModel.currentUser.collectAsState()
    var showThemeDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showColorDialog by remember { mutableStateOf(false) }
    
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding())
                .statusBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.close),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))

            Text(stringResource(R.string.appearance_section), style = MaterialTheme.typography.titleMedium)
            
            // Theme Setting
            SettingItem(
                label = stringResource(R.string.theme_setting),
                value = when(user?.theme) {
                    "Light" -> stringResource(R.string.theme_light)
                    "Dark" -> stringResource(R.string.theme_dark)
                    else -> stringResource(R.string.theme_system)
                },
                onClick = { showThemeDialog = true }
            )

            // Accent Color Setting
            SettingItem(
                label = stringResource(R.string.accent_color_setting),
                colorPreview = user?.accentColor?.let { androidx.compose.ui.graphics.Color(it) },
                onClick = { showColorDialog = true }
            )

            Spacer(modifier = Modifier.height(16.dp))
            Text(stringResource(R.string.localization_section), style = MaterialTheme.typography.titleMedium)

            // Language Setting
            SettingItem(
                label = stringResource(R.string.language_setting),
                value = when(user?.language) {
                    "ru" -> "Русский"
                    "kk" -> "Қазақ"
                    "en" -> "English"
                    else -> stringResource(R.string.theme_system)
                },
                onClick = { showLanguageDialog = true }
            )
        }
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text(stringResource(R.string.select_theme)) },
            text = {
                Column {
                    listOf("System", "Light", "Dark").forEach { theme ->
                        val themeLabel = when(theme) {
                            "Light" -> stringResource(R.string.theme_light)
                            "Dark" -> stringResource(R.string.theme_dark)
                            else -> stringResource(R.string.theme_system)
                        }
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.updateTheme(theme)
                                    showThemeDialog = false
                                }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = (user?.theme ?: "System") == theme, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Text(themeLabel)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showThemeDialog = false }) { Text(stringResource(R.string.close)) } }
        )
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text(stringResource(R.string.select_language)) },
            text = {
                Column {
                    mapOf("en" to "English", "ru" to "Русский", "kk" to "Қазақ").forEach { (code, name) ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.updateLanguage(code)
                                    showLanguageDialog = false
                                }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = user?.language == code, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Text(name)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showLanguageDialog = false }) { Text(stringResource(R.string.close)) } }
        )
    }

    if (showColorDialog) {
        val colors = listOf(
            androidx.compose.ui.graphics.Color(0xFF006C4C), // Default Green
            androidx.compose.ui.graphics.Color(0xFF6200EE), // Purple
            androidx.compose.ui.graphics.Color(0xFF03DAC5), // Teal
            androidx.compose.ui.graphics.Color(0xFFB00020), // Red
            androidx.compose.ui.graphics.Color(0xFFFFC107)  // Amber
        )
        AlertDialog(
            onDismissRequest = { showColorDialog = false },
            title = { Text(stringResource(R.string.select_accent_color)) },
            text = {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    colors.forEach { color ->
                        Surface(
                            modifier = Modifier
                                .size(40.dp)
                                .clickable {
                                    viewModel.updateAccentColor(color.toArgb())
                                    showColorDialog = false
                                },
                            color = color,
                            shape = androidx.compose.foundation.shape.CircleShape,
                            border = if (user?.accentColor == color.toArgb()) 
                                androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface) 
                                else null
                        ) {}
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showColorDialog = false }) { Text(stringResource(R.string.close)) } }
        )
    }
}

@Composable
fun SettingItem(
    label: String,
    value: String = "",
    colorPreview: androidx.compose.ui.graphics.Color? = null,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = androidx.compose.ui.graphics.Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .padding(vertical = 16.dp, horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyLarge)
            if (colorPreview != null) {
                Surface(
                    modifier = Modifier.size(24.dp),
                    shape = androidx.compose.foundation.shape.CircleShape,
                    color = colorPreview,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {}
            } else {
                Text(text = value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
