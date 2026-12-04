package com.rostis.lick

import android.app.Application
import com.rostis.lick.di.initKoin
import org.koin.android.ext.koin.androidContext

class LickApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin { androidContext(this@LickApplication) }
    }
}
