package com.radioplayer.app

import android.app.Application

class App : Application() {
    lateinit var store: Store
    override fun onCreate() {
        super.onCreate()
        Fonts.init(this)
        Scanner.init(this)
        store = Store(this)
        store.load()
    }
}
