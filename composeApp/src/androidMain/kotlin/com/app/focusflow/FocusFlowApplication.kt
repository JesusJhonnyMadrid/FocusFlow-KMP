package com.app.focusflow

import android.app.Application
import com.app.data.local.DatabaseDriverFactory
import com.app.di.commonAppModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.dsl.module

class FocusFlowApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val androidModule = module {
            single { DatabaseDriverFactory(get()) }
        }
        startKoin {
            androidContext(this@FocusFlowApplication)
            modules(androidModule, commonAppModule(preferredUpdateExt = ".apk"))
        }
    }
}
