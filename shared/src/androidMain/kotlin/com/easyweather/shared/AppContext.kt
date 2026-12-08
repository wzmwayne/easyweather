package com.easyweather.shared

import android.content.Context

object AppContext {
    private var application: Context? = null

    fun init(context: Context) {
        application = context.applicationContext
    }

    fun get(): Context {
        return application ?: throw IllegalStateException("AppContext 未初始化")
    }
}
