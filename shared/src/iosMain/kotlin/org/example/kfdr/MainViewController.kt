package org.example.kfdr

import androidx.compose.ui.window.ComposeUIViewController
import org.example.kfdr.platform.IosPlatform
import org.example.kfdr.ui.App

private val appModel by lazy { AppModel(IosPlatform()) }

fun MainViewController() = ComposeUIViewController { App(appModel) }
