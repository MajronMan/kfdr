package org.example.kfdr

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import org.example.kfdr.platform.AndroidPlatform
import org.example.kfdr.ui.App

/** A FragmentActivity because BiometricPrompt needs one. */
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Paper behind the system bars, dark icons on it.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(SHEET, SHEET),
        )
        super.onCreate(savedInstanceState)
        // Android 15+ ignores bar colours and lays a contrast scrim over the button bar instead;
        // without it the paper drawn behind the bar shows through.
        window.isNavigationBarContrastEnforced = false
        val model = (application as KfdrApplication).model
        (model.platform as AndroidPlatform).attach(this)
        setContent { App(model) }
    }
}

private const val SHEET = 0xFFECEEEF.toInt()
