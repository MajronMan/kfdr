package org.example.kfdr.platform

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.flow.StateFlow
import kotlinx.io.files.Path
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey
import platform.Foundation.NSUserDomainMask

class IosPlatform : Platform {
    override val dataRoot: Path = createDataRoot()

    override val imageProcessor: ImageProcessor = IosImageProcessor()

    override val location: LocationProvider = IosLocationProvider()

    override val heading: HeadingProvider = IosHeadingProvider()

    override val deviceAuth: DeviceAuth = IosDeviceAuth()

    private val appState = IosAppState()

    override val foreground: StateFlow<Boolean> get() = appState.foreground

    override fun setPrivacyScreen(enabled: Boolean) {
        appState.privacyScreen = enabled
    }
}

/**
 * `Application Support/kfdr`, flagged as excluded from iCloud and Finder backups. The flag is set
 * on every launch because restoring or migrating an app container can drop it.
 */
@OptIn(ExperimentalForeignApi::class)
private fun createDataRoot(): Path {
    val fm = NSFileManager.defaultManager
    val support = fm.URLsForDirectory(NSApplicationSupportDirectory, NSUserDomainMask).first() as NSURL
    val root = support.URLByAppendingPathComponent("kfdr", isDirectory = true)!!
    fm.createDirectoryAtURL(root, withIntermediateDirectories = true, attributes = null, error = null)
    check(root.setResourceValue(true, forKey = NSURLIsExcludedFromBackupKey, error = null)) {
        "Could not exclude $root from backups"
    }
    return Path(root.path!!)
}
