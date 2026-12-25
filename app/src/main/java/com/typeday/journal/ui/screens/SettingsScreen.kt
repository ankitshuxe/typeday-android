package com.typeday.journal.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.typeday.journal.data.local.PaperTheme
import com.typeday.journal.data.local.UserPreferences
import com.typeday.journal.ui.MontserratFontFamily
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    paperTheme: PaperTheme,
    onBack: () -> Unit,
    onSoundEnabled: (Boolean) -> Unit,
    onSoundVolume: (Float) -> Unit,
    onHapticsEnabled: (Boolean) -> Unit,
    onDefaultTheme: (PaperTheme) -> Unit,
    onDayStartHour: (Int) -> Unit,
    onExportAllText: suspend () -> String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = paperTheme == PaperTheme.NIGHT

    val bgColor = if (isDark) Color(0xFF1A1A19) else Color(0xFFF5F1E8)
    val menuBgColor = if (isDark) Color(0xFF252422) else Color(0xFFF5F1E8)
    val primaryTextColor = if (isDark) Color(0xFFEBE6DC) else Color(0xFF1F1D1A)
    val secondaryTextColor = if (isDark) Color(0xFF9E978B) else Color(0xFF7D766A)
    val dividerColor = if (isDark) Color(0xFF2E2D2A) else Color(0xFFE2DDD1)
    val borderColor = if (isDark) Color(0xFF3A3834) else Color(0xFFD0C9BA)
    val iconColor = if (isDark) Color(0xFFA8A39A) else Color(0xFF5A554C)

    BackHandler(onBack = onBack)

    val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(sheetShape)
            .background(bgColor)
    ) {
        // Sheet Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 12.dp, top = 14.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SETTINGS",
                fontFamily = MontserratFontFamily,
                fontSize = 13.sp,
                letterSpacing = 2.sp,
                color = secondaryTextColor
            )
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Close Settings",
                    tint = iconColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        HorizontalDivider(color = dividerColor)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            SettingSwitchRow(
                title = "Typewriter Sound",
                checked = preferences.soundEnabled,
                onCheckedChange = onSoundEnabled,
                primaryTextColor = primaryTextColor,
                isDark = isDark
            )

            if (preferences.soundEnabled) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SOUND VOLUME",
                            fontFamily = MontserratFontFamily,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp,
                            color = secondaryTextColor
                        )
                        Text(
                            text = "${(preferences.soundVolume * 100).roundToInt()}%",
                            fontFamily = MontserratFontFamily,
                            fontSize = 11.sp,
                            color = secondaryTextColor
                        )
                    }
                    Slider(
                        value = preferences.soundVolume,
                        onValueChange = onSoundVolume,
                        colors = SliderDefaults.colors(
                            thumbColor = primaryTextColor,
                            activeTrackColor = if (isDark) Color(0xFFB5AEA0) else Color(0xFF4F4A42),
                            inactiveTrackColor = dividerColor
                        )
                    )
                }
            }

            SettingSwitchRow(
                title = "Mechanical Haptics",
                checked = preferences.hapticsEnabled,
                onCheckedChange = onHapticsEnabled,
                primaryTextColor = primaryTextColor,
                isDark = isDark
            )

            HorizontalDivider(color = dividerColor)

            SettingDropdownRow(
                title = "Theme",
                selectedLabel = if (preferences.defaultTheme == PaperTheme.DAY) "Day" else "Night",
                options = listOf(
                    "Day" to PaperTheme.DAY,
                    "Night" to PaperTheme.NIGHT
                ),
                onSelect = onDefaultTheme,
                primaryTextColor = primaryTextColor,
                secondaryTextColor = secondaryTextColor,
                borderColor = borderColor,
                iconColor = iconColor,
                menuBgColor = menuBgColor
            )

            HorizontalDivider(color = dividerColor)

            val dayStartOptions = (0..5).map { hour ->
                val label = if (hour == 0) "12:00 AM" else "$hour:00 AM"
                label to hour
            }
            val selectedDayStartLabel = if (preferences.dayStartHour == 0) {
                "12:00 AM"
            } else {
                "${preferences.dayStartHour}:00 AM"
            }

            SettingDropdownRow(
                title = "End of Day",
                subtitle = "Start a new sheet after this time",
                selectedLabel = selectedDayStartLabel,
                options = dayStartOptions,
                onSelect = onDayStartHour,
                primaryTextColor = primaryTextColor,
                secondaryTextColor = secondaryTextColor,
                borderColor = borderColor,
                iconColor = iconColor,
                menuBgColor = menuBgColor
            )

            HorizontalDivider(color = dividerColor)

            Text(
                text = "Export all pages as plain text →",
                fontFamily = MontserratFontFamily,
                fontSize = 14.sp,
                color = primaryTextColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        scope.launch {
                            val text = onExportAllText()
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "TypeDay Backup")
                                putExtra(Intent.EXTRA_TEXT, text.ifBlank { "No entries yet." })
                            }
                            context.startActivity(Intent.createChooser(intent, "Export TypeDay"))
                        }
                    }
                    .padding(vertical = 4.dp)
            )

            HorizontalDivider(color = dividerColor)

            Text(
                text = "Privacy Policy →",
                fontFamily = MontserratFontFamily,
                fontSize = 14.sp,
                color = primaryTextColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://ankitshuxe.github.io/typeday-android/")
                        )
                        context.startActivity(intent)
                    }
                    .padding(vertical = 4.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    primaryTextColor: Color,
    isDark: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontFamily = MontserratFontFamily,
            fontSize = 14.sp,
            color = primaryTextColor
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = if (isDark) Color(0xFF1A1A19) else Color(0xFFF5F1E8),
                checkedTrackColor = if (isDark) Color(0xFFEBE6DC) else Color(0xFF1F1D1A),
                uncheckedThumbColor = if (isDark) Color(0xFF9E978B) else Color(0xFF7D766A),
                uncheckedTrackColor = if (isDark) Color(0xFF2E2D2A) else Color(0xFFE2DDD1)
            )
        )
    }
}

@Composable
private fun <T> SettingDropdownRow(
    title: String,
    subtitle: String? = null,
    selectedLabel: String,
    options: List<Pair<String, T>>,
    onSelect: (T) -> Unit,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    borderColor: Color,
    iconColor: Color,
    menuBgColor: Color
) {
    var expanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = MontserratFontFamily,
                fontSize = 14.sp,
                color = primaryTextColor
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    fontFamily = MontserratFontFamily,
                    fontSize = 11.sp,
                    color = secondaryTextColor
                )
            }
        }

        Box {
            Row(
                modifier = Modifier
                    .border(1.dp, borderColor, RoundedCornerShape(6.dp))
                    .clickable { expanded = true }
                    .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedLabel,
                    fontFamily = MontserratFontFamily,
                    fontSize = 13.sp,
                    color = primaryTextColor
                )
                Icon(
                    imageVector = Icons.Outlined.ArrowDropDown,
                    contentDescription = "Select $title",
                    tint = iconColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = menuBgColor
            ) {
                options.forEach { (label, value) ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = label,
                                fontFamily = MontserratFontFamily,
                                fontSize = 13.sp,
                                color = primaryTextColor
                            )
                        },
                        onClick = {
                            expanded = false
                            onSelect(value)
                        }
                    )
                }
            }
        }
    }
}
