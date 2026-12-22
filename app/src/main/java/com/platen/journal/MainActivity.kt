package com.platen.journal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.platen.journal.ui.PlatenViewModel
import com.platen.journal.ui.screens.FolioArchiveScreen
import com.platen.journal.ui.screens.SettingsBottomSheet
import com.platen.journal.ui.screens.SheetScreen

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val startInArchive = intent?.getBooleanExtra("open_archive", false) == true

        setContent {
            val vm: PlatenViewModel = viewModel()
            val prefs by vm.preferences.collectAsState()
            val epochDay by vm.activeEpochDay.collectAsState()
            val content by vm.activeContent.collectAsState()
            val theme by vm.activeTheme.collectAsState()
            val strikeTrigger by vm.strikeTrigger.collectAsState()
            val allSheets by vm.allSheets.collectAsState()
            val manuscripts by vm.manuscripts.collectAsState()

            var showArchive by remember { mutableStateOf(startInArchive) }
            var showSettings by remember { mutableStateOf(false) }

            if (showArchive) {
                FolioArchiveScreen(
                    sheets = allSheets,
                    manuscripts = manuscripts,
                    onOpenToday = {
                        vm.openTodaySheet()
                        showArchive = false
                    },
                    onOpenSheet = { day ->
                        vm.openSheet(day)
                        showArchive = false
                    },
                    onOpenSettings = { showSettings = true }
                )
            } else {
                SheetScreen(
                    epochDay = epochDay,
                    content = content,
                    paperTheme = theme,
                    capsuleSkin = prefs.capsuleSkin,
                    lampLight = prefs.lampLight,
                    lampSpread = prefs.lampSpread,
                    lampReach = prefs.lampReach,
                    strikeTrigger = strikeTrigger,
                    onTextEdited = vm::onTextEdited,
                    onToggleTheme = vm::toggleDayNightTheme,
                    onLampChanged = vm::updateLampSettings,
                    onOpenArchive = {
                        vm.refreshManuscripts()
                        showArchive = true
                    }
                )
            }

            if (showSettings) {
                SettingsBottomSheet(
                    preferences = prefs,
                    isSupabaseConfigured = vm.isSupabaseConfigured,
                    onDismiss = { showSettings = false },
                    onSoundEnabled = vm::setSoundEnabled,
                    onSoundVolume = vm::setSoundVolume,
                    onHapticsEnabled = vm::setHapticsEnabled,
                    onDefaultTheme = vm::setDefaultTheme,
                    onCapsuleSkin = vm::setCapsuleSkin,
                    onCompileMonthPdf = vm::compileCurrentMonthNow,
                    onExportAllText = vm::exportAllPlainText,
                    onSyncNow = vm::triggerSyncNow
                )
            }
        }
    }
}
