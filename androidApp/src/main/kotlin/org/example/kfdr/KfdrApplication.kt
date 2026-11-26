package org.example.kfdr

import android.app.Application
import org.example.kfdr.platform.AndroidPlatform

class KfdrApplication : Application() {
    val model: AppModel by lazy { AppModel(AndroidPlatform(this)) }
}
