package com.example.mama_translater.app

import android.app.Application

class MamaTranslateApp : Application() {
    // AppContainer instance used by the rest of the app to obtain dependencies
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
