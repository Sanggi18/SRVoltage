// Copyright (C) 2026 Sanggi18
// SPDX-License-Identifier: GPL-3.0-or-later

package com.srvoltage.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.srvoltage.R
import com.srvoltage.measure.RootKernelReader
import com.srvoltage.notification.PowerNotificationService
import com.srvoltage.settings.SettingsStore
import com.srvoltage.settings.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class ItemPosition { TOP, MIDDLE, BOTTOM, SINGLE }

private fun groupItemShape(
    position: ItemPosition,
    cornerRadius: Dp = 20.dp,
    innerRadius: Dp = 4.dp
): RoundedCornerShape = when (position) {
    ItemPosition.SINGLE -> RoundedCornerShape(cornerRadius)
    ItemPosition.TOP -> RoundedCornerShape(cornerRadius, cornerRadius, innerRadius, innerRadius)
    ItemPosition.MIDDLE -> RoundedCornerShape(innerRadius)
    ItemPosition.BOTTOM -> RoundedCornerShape(innerRadius, innerRadius, cornerRadius, cornerRadius)
}

@Composable
private fun FlatGroupCard(
    shape: RoundedCornerShape,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        content()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(settingsStore: SettingsStore, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val settings by settingsStore.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    var showLanguageDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        settingsStore.setNotificationEnabled(granted)
        if (granted) PowerNotificationService.start(appContext)
        else PowerNotificationService.stop(appContext)
    }

    fun toggleNotification(enabled: Boolean) {
        if (!enabled) {
            settingsStore.setNotificationEnabled(false)
            PowerNotificationService.stop(appContext)
            return
        }
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            settingsStore.setNotificationEnabled(true)
            PowerNotificationService.start(appContext)
        }
    }

    fun toggleRoot(enabled: Boolean) {
        if (!enabled) {
            settingsStore.setRootEnabled(false)
            return
        }
        scope.launch {
            val granted = withContext(Dispatchers.IO) {
                RootKernelReader.requestRootAccess()
            }
            settingsStore.setRootEnabled(granted)
            if (!granted) {
                Toast.makeText(
                    context,
                    context.getString(R.string.superuser_denied),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SettingSingleCard(
                    title = stringResource(R.string.superuser),
                    subtitle = stringResource(R.string.superuser_subtitle),
                    icon = Icons.Rounded.AdminPanelSettings,
                    highlighted = settings.rootEnabled,
                    onClick = { toggleRoot(!settings.rootEnabled) },
                    trailing = {
                        Switch(
                            checked = settings.rootEnabled,
                            onCheckedChange = ::toggleRoot,
                            modifier = Modifier.scale(0.85f)
                        )
                    }
                )

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    SelectableGroupRow(
                        position = ItemPosition.TOP,
                        label = stringResource(R.string.follow_system),
                        icon = Icons.Rounded.BrightnessAuto,
                        selected = settings.themeMode == ThemeMode.SYSTEM,
                        onClick = { settingsStore.setThemeMode(ThemeMode.SYSTEM) }
                    )
                    SelectableGroupRow(
                        position = ItemPosition.MIDDLE,
                        label = stringResource(R.string.light_mode),
                        icon = Icons.Rounded.LightMode,
                        selected = settings.themeMode == ThemeMode.LIGHT,
                        onClick = { settingsStore.setThemeMode(ThemeMode.LIGHT) }
                    )
                    SelectableGroupRow(
                        position = ItemPosition.BOTTOM,
                        label = stringResource(R.string.dark_mode),
                        icon = Icons.Rounded.DarkMode,
                        selected = settings.themeMode == ThemeMode.DARK,
                        onClick = { settingsStore.setThemeMode(ThemeMode.DARK) }
                    )
                }

                SettingSingleCard(
                    title = stringResource(R.string.notification),
                    subtitle = stringResource(R.string.notification_subtitle),
                    icon = Icons.Rounded.Notifications,
                    highlighted = settings.notificationEnabled,
                    onClick = { toggleNotification(!settings.notificationEnabled) },
                    trailing = {
                        Switch(
                            checked = settings.notificationEnabled,
                            onCheckedChange = ::toggleNotification,
                            modifier = Modifier.scale(0.85f)
                        )
                    }
                )

                SettingSingleCard(
                    title = stringResource(R.string.language),
                    subtitle = languageDisplayName(settings.languageCode),
                    icon = Icons.Rounded.Language,
                    onClick = { showLanguageDialog = true },
                    trailing = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                )

                Spacer(modifier = Modifier.weight(1f))

                Text(
                    text = stringResource(R.string.footer_copyright),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }
        }
    }

    if (showLanguageDialog) {
        LanguageDialog(
            current = settings.languageCode,
            onSelect = { code ->
                settingsStore.setLanguage(code)
                showLanguageDialog = false
            },
            onDismiss = { showLanguageDialog = false }
        )
    }
}

@Composable
private fun SettingIconBadge(
    icon: ImageVector,
    highlighted: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (highlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.size(34.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SelectableGroupRow(
    position: ItemPosition,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    cornerRadius: Dp = 20.dp,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer
) {
    FlatGroupCard(
        shape = groupItemShape(position, cornerRadius = cornerRadius),
        containerColor = containerColor,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                SettingIconBadge(icon = icon, highlighted = selected)
                Spacer(modifier = Modifier.width(12.dp))
            }
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}

@Composable
private fun SettingSingleCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    icon: ImageVector,
    highlighted: Boolean = false,
    trailing: @Composable () -> Unit
) {
    FlatGroupCard(
        shape = groupItemShape(ItemPosition.SINGLE),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SettingIconBadge(icon = icon, highlighted = highlighted)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun LanguageDialog(current: String?, onSelect: (String?) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = stringResource(R.string.language),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                listOf(
                    Triple(ItemPosition.TOP, stringResource(R.string.follow_system_language), null),
                    Triple(ItemPosition.MIDDLE, stringResource(R.string.indonesian), "in"),
                    Triple(ItemPosition.BOTTOM, stringResource(R.string.english), "en")
                ).forEach { (pos, label, code) ->
                    val selected = current == code
                    SelectableGroupRow(
                        position = pos,
                        label = label,
                        selected = selected,
                        onClick = { onSelect(code) },
                        cornerRadius = 16.dp,
                        containerColor = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        }
                    )
                }
            }
        },
        confirmButton = {}
    )
}

@Composable
fun languageDisplayName(code: String?): String = when (code) {
    "in" -> stringResource(R.string.indonesian)
    "en" -> stringResource(R.string.english)
    else -> stringResource(R.string.follow_system_language)
}
