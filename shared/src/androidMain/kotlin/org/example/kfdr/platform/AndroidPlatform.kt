package org.example.kfdr.platform

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.view.WindowManager
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.io.files.Path
import java.lang.ref.WeakReference

/** Must be created before the first activity starts (it is, from MainActivity.onCreate). */
class AndroidPlatform(private val app: Application) : Platform, Application.ActivityLifecycleCallbacks {
    /** Under `filesDir`, which backups exclude via the manifest's `dataExtractionRules`. */
    override val dataRoot: Path = Path(app.filesDir.absolutePath, "kfdr")

    override val imageProcessor: ImageProcessor = AndroidImageProcessor()

    override val location: LocationProvider = AndroidLocationProvider(app)

    override val heading: HeadingProvider = AndroidHeadingProvider(app)

    private var activity = WeakReference<FragmentActivity>(null)

    override val deviceAuth: DeviceAuth = AndroidDeviceAuth(app) { activity.get() }

    private var started = 0
    private val _foreground = MutableStateFlow(true)
    override val foreground: StateFlow<Boolean> = _foreground.asStateFlow()

    private var privacyScreen = false

    init {
        app.registerActivityLifecycleCallbacks(this)
    }

    override fun setPrivacyScreen(enabled: Boolean) {
        privacyScreen = enabled
        activity.get()?.applyPrivacyScreen()
    }

    private fun Activity.applyPrivacyScreen() {
        if (privacyScreen) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }

    /** Called by the activity that hosts the UI, from its onCreate. */
    fun attach(host: FragmentActivity) {
        activity = WeakReference(host)
        host.applyPrivacyScreen()
    }

    override fun onActivityStarted(a: Activity) {
        started++
        _foreground.value = true
    }

    override fun onActivityStopped(a: Activity) {
        started--
        if (started <= 0 && !a.isChangingConfigurations) _foreground.value = false
    }

    override fun onActivityCreated(a: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityResumed(a: Activity) = Unit
    override fun onActivityPaused(a: Activity) = Unit
    override fun onActivitySaveInstanceState(a: Activity, outState: Bundle) = Unit
    override fun onActivityDestroyed(a: Activity) = Unit
}
