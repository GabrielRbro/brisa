package com.gabrielrbro.brisa

import android.app.Application

class BrisaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Central.iniciar(this)
    }
}
