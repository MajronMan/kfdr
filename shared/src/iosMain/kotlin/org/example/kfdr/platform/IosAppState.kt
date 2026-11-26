package org.example.kfdr.platform

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UIKit.UIApplicationDidEnterBackgroundNotification
import platform.UIKit.UIApplicationWillEnterForegroundNotification
import platform.UIKit.UIApplicationWillResignActiveNotification
import platform.UIKit.UIColor
import platform.UIKit.systemBackgroundColor
import platform.UIKit.UIView
import platform.UIKit.UIViewAutoresizingFlexibleHeight
import platform.UIKit.UIViewAutoresizingFlexibleWidth
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene

/**
 * App-level foreground state from UIApplication notifications, and the app-switcher cover:
 * the system snapshots the window after `willResignActive`, so a blank view added then is what
 * the switcher shows.
 */
@OptIn(ExperimentalForeignApi::class)
class IosAppState {
    private val _foreground = MutableStateFlow(true)
    val foreground: StateFlow<Boolean> = _foreground.asStateFlow()

    var privacyScreen = false
    private var cover: UIView? = null

    init {
        val center = NSNotificationCenter.defaultCenter
        val main = NSOperationQueue.mainQueue
        center.addObserverForName(UIApplicationDidEnterBackgroundNotification, null, main) { _ -> _foreground.value = false }
        center.addObserverForName(UIApplicationWillEnterForegroundNotification, null, main) { _ -> _foreground.value = true }
        center.addObserverForName(UIApplicationWillResignActiveNotification, null, main) { _ -> if (privacyScreen) showCover() }
        center.addObserverForName(UIApplicationDidBecomeActiveNotification, null, main) { _ -> hideCover() }
    }

    private fun keyWindow(): UIWindow? = UIApplication.sharedApplication.connectedScenes
        .filterIsInstance<UIWindowScene>()
        .flatMap { it.windows.filterIsInstance<UIWindow>() }
        .let { windows -> windows.firstOrNull { it.isKeyWindow() } ?: windows.firstOrNull() }

    private fun showCover() {
        if (cover != null) return
        val window = keyWindow() ?: return
        cover = UIView(frame = window.bounds).apply {
            backgroundColor = UIColor.systemBackgroundColor
            autoresizingMask = UIViewAutoresizingFlexibleWidth or UIViewAutoresizingFlexibleHeight
            window.addSubview(this)
        }
    }

    private fun hideCover() {
        cover?.removeFromSuperview()
        cover = null
    }
}
