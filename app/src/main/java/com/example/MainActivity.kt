package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.i18n.getStrings
import com.example.ui.MainViewModel
import com.example.ui.ViewMode
import com.example.ui.screens.BattleScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.StyleBoardScreen
import com.example.ui.theme.EisenColors
import com.example.ui.theme.EisenkroneTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EisenkroneTheme {
                val vm: MainViewModel = viewModel()
                val ui by vm.uiState.collectAsStateWithLifecycle()
                val strings = getStrings(ui.lang)
                val layoutDir = if (ui.lang.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr

                CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = EisenColors.DeepNight,
                    ) {
                        when (ui.viewMode) {
                            ViewMode.MENU -> MainMenuScreen(ui = ui, strings = strings, vm = vm)
                            ViewMode.BATTLE -> BattleScreen(ui = ui, strings = strings, vm = vm)
                            ViewMode.STYLE_BOARD -> StyleBoardScreen(ui = ui, strings = strings, vm = vm)
                        }
                    }
                }
            }
        }
    }
}
