package com.platen.journal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.platen.journal.ui.PlatenViewModel
import com.platen.journal.ui.screens.SettingsBottomSheet
import com.platen.journal.ui.screens.SheetScreen

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val vm: PlatenViewModel = viewModel()
            val prefs by vm.preferences.collectAsState()
            val epochDay by vm.activeEpochDay.collectAsState()
            val content by vm.activeContent.collectAsState()
            val theme by vm.activeTheme.collectAsState()
            val strikeTrigger by vm.strikeTrigger.collectAsState()

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        vm.checkMidnightRollover()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            var showSettings by remember { mutableStateOf(false) }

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
                onOpenSettings = { showSettings = true }
            )

            if (showSettings) {
                SettingsBottomSheet(
                    preferences = prefs,
                    onDismiss = { showSettings = false },
                    onSoundEnabled = vm::setSoundEnabled,
                    onSoundVolume = vm::setSoundVolume,
                    onHapticsEnabled = vm::setHapticsEnabled,
                    onDefaultTheme = vm::setDefaultTheme,
                    onCapsuleSkin = vm::setCapsuleSkin,
                    onCompileMonthTranscripts = vm::compileCurrentMonthNow,
                    onExportAllText = vm::exportAllPlainText
                )
            }
        }
    }
}
