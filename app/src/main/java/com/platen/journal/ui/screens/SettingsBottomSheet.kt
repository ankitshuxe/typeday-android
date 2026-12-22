package com.platen.journal.ui.screens

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.platen.journal.data.local.CapsuleSkin
import com.platen.journal.data.local.PaperTheme
import com.platen.journal.data.local.UserPreferences
import com.platen.journal.ui.typewriter.ShareCardExporter
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
    preferences: UserPreferences,
    isSupabaseConfigured: Boolean,
    onDismiss: () -> Unit,
    onSoundEnabled: (Boolean) -> Unit,
    onSoundVolume: (Float) -> Unit,
    onHapticsEnabled: (Boolean) -> Unit,
    onDefaultTheme: (PaperTheme) -> Unit,
    onCapsuleSkin: (CapsuleSkin) -> Unit,
    onCompileMonthPdf: ((File) -> Unit) -> Unit,
    onExportAllText: suspend () -> String,
    onSyncNow: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFFF5F1E8),
        contentColor = Color(0xFF1F1D1A)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "MACHINE SETTINGS",
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                letterSpacing = 1.6.sp,
                color = Color(0xFF7D766A)
            )

            SettingSwitchRow(
                title = "Typewriter Sound",
                checked = preferences.soundEnabled,
                onCheckedChange = onSoundEnabled
            )

            if (preferences.soundEnabled) {
                Column {
                    Text(
                        text = "SOUND VOLUME",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = Color(0xFF7D766A)
                    )
                    Slider(
                        value = preferences.soundVolume,
                        onValueChange = onSoundVolume,
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFF1F1D1A),
                            activeTrackColor = Color(0xFF4F4A42)
                        )
                    )
                }
            }

            SettingSwitchRow(
                title = "Mechanical Haptics",
                checked = preferences.hapticsEnabled,
                onCheckedChange = onHapticsEnabled
            )

            HorizontalDivider(color = Color(0xFFE2DDD1))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Default Paper", fontFamily = FontFamily.Monospace, fontSize = 14.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ChipOption(
                        label = "DAY",
                        selected = preferences.defaultTheme == PaperTheme.DAY,
                        onClick = { onDefaultTheme(PaperTheme.DAY) }
                    )
                    ChipOption(
                        label = "NIGHT",
                        selected = preferences.defaultTheme == PaperTheme.NIGHT,
                        onClick = { onDefaultTheme(PaperTheme.NIGHT) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Capsule Skin", fontFamily = FontFamily.Monospace, fontSize = 14.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ChipOption(
                        label = "CREAM",
                        selected = preferences.capsuleSkin == CapsuleSkin.CREAM_CERAMIC,
                        onClick = { onCapsuleSkin(CapsuleSkin.CREAM_CERAMIC) }
                    )
                    ChipOption(
                        label = "OLIVE",
                        selected = preferences.capsuleSkin == CapsuleSkin.MATTE_OLIVE,
                        onClick = { onCapsuleSkin(CapsuleSkin.MATTE_OLIVE) }
                    )
                }
            }

            HorizontalDivider(color = Color(0xFFE2DDD1))

            Text(
                text = if (isSupabaseConfigured) "CLOUD ARCHIVE: SUPABASE READY" else "CLOUD ARCHIVE: LOCAL ONLY (ADD KEYS IN local.properties)",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = Color(0xFF7D766A),
                modifier = Modifier.clickable { if (isSupabaseConfigured) onSyncNow() }
            )

            Text(
                text = "Compile this month's PDF manuscript →",
                fontFamily = FontFamily.Monospace,
                fontSize = 14.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onCompileMonthPdf { pdf ->
                            ShareCardExporter.openPdfFile(context, pdf)
                        }
                    }
                    .padding(vertical = 4.dp)
            )

            Text(
                text = "Export all pages as plain text →",
                fontFamily = FontFamily.Monospace,
                fontSize = 14.sp,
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

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontFamily = FontFamily.Monospace, fontSize = 14.sp)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFFF5F1E8),
                checkedTrackColor = Color(0xFF1F1D1A)
            )
        )
    }
}

@Composable
private fun ChipOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Text(
        text = if (selected) "[$label]" else label,
        fontFamily = FontFamily.Monospace,
        fontSize = 12.sp,
        color = if (selected) Color(0xFF1F1D1A) else Color(0xFF8C8577),
        modifier = Modifier
            .clickable { onClick() }
            .padding(horizontal = 4.dp, vertical = 4.dp)
    )
}
