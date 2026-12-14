package com.app

import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.app.data.local.DatabaseDriverFactory
import com.app.di.commonAppModule
import com.app.domain.repository.NotificationDispatcher
import com.app.platform.DesktopNotificationDispatcher
import com.app.ui.state.MainAppViewModel
import com.app.ui.state.MainUiEvent
import org.jetbrains.skia.Image
import org.koin.core.context.startKoin
import org.koin.dsl.module
import org.koin.mp.KoinPlatform

fun main() = application {
    val desktopModule = module {
        single { DatabaseDriverFactory() }
        single<NotificationDispatcher> { DesktopNotificationDispatcher() }
    }
    startKoin {
        modules(desktopModule, commonAppModule(preferredUpdateExt = ".msi"))
    }

    val viewModel = KoinPlatform.getKoin().get<MainAppViewModel>()
    val windowState = rememberWindowState(width = 1220.dp, height = 780.dp)
    val windowIcon = runCatching {
        val bytes = MainAppViewModel::class.java.classLoader
            ?.getResourceAsStream("app_icon.png")
            ?.readBytes()
        bytes?.let { BitmapPainter(Image.makeFromEncoded(it).toComposeImageBitmap()) }
    }.getOrNull()

    Window(
        onCloseRequest = ::exitApplication,
        state = windowState,
        title = "Tasks and Projects",
        icon = windowIcon,
        onPreviewKeyEvent = { event ->
            if (event.type == KeyEventType.KeyDown && event.isCtrlPressed && event.key == Key.K) {
                viewModel.onEvent(MainUiEvent.SetQuickCaptureOpen(true))
                true
            } else {
                false
            }
        },
    ) {
        window.minimumSize = java.awt.Dimension(420, 620)
        FocusFlowApp(
            isWindowVisible = !windowState.isMinimized,
            viewModel = viewModel,
        )
    }
}
