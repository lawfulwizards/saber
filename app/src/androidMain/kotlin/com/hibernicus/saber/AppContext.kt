package com.hibernicus.saber

import android.content.Context

lateinit var appContext: Context
    private set

fun installContext(c: Context) { appContext = c.applicationContext }
