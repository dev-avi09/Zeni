package com.zeni.app

import android.app.Application
import android.content.Context
import com.zeni.app.di.AppContainer

class ZeniApplication : Application() {

    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
    }

    companion object {
        fun container(context: Context): AppContainer =
            (context.applicationContext as ZeniApplication).container
    }
}
