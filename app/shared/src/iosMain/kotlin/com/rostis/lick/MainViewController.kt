package com.rostis.lick

import androidx.compose.ui.window.ComposeUIViewController
import com.rostis.lick.di.initKoin
import platform.UIKit.UIViewController

// TODO(mac): проверить запуск в симуляторе
fun MainViewController(): UIViewController {
    initKoin()
    return ComposeUIViewController { App() }
}
