package com.typeday.journal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.typeday.journal.data.local.PaperTheme
import com.typeday.journal.ui.MontserratFontFamily
import com.typeday.journal.ui.TypeDayViewModel
import com.typeday.journal.ui.screens.SettingsScreen
import com.typeday.journal.ui.screens.SheetScreen

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val vm: TypeDayViewModel = viewModel()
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
            val focusManager = LocalFocusManager.current
            val keyboardController = LocalSoftwareKeyboardController.current

            LaunchedEffect(showSettings) {
                if (showSettings) {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF121212))
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Permanent Top Bar: Settings (left), Counter (center), Dark/Light toggle (right)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { showSettings = !showSettings }) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Settings",
                            tint = if (showSettings) Color(0xFFEBE6DC) else Color(0xFFA8A39A),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "${content.length} / 3 000",
                        fontFamily = MontserratFontFamily,
                        fontSize = 12.sp,
                        color = Color(0xFF8C877E),
                        letterSpacing = 0.8.sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(onClick = vm::toggleDayNightTheme) {
                        Icon(
                            imageVector = if (theme == PaperTheme.DAY) {
                                Icons.Outlined.DarkMode
                            } else {
                                Icons.Outlined.WbSunny
                            },
                            contentDescription = "Toggle Day/Night",
                            tint = Color(0xFFA8A39A),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 6.dp)
                ) {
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
                        onLampChanged = vm::updateLampSettings
                    )

                    androidx.compose.animation.AnimatedVisibility(
                        visible = showSettings,
                        enter = slideInVertically(initialOffsetY = { it }),
                        exit = slideOutVertically(targetOffsetY = { it })
                    ) {
                        SettingsScreen(
                            preferences = prefs,
                            paperTheme = theme,
                            onBack = { showSettings = false },
                            onSoundEnabled = vm::setSoundEnabled,
                            onSoundVolume = vm::setSoundVolume,
                            onHapticsEnabled = vm::setHapticsEnabled,
                            onDefaultTheme = vm::setDefaultTheme,
                            onDayStartHour = vm::setDayStartHour,
                            onExportAllText = vm::exportAllPlainText
                        )
                    }
                }
            }
        }
    }
}
