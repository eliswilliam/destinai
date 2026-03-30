package br.com.destinai

import android.app.Application
import br.com.destinai.core.di.AppContainer

class DestinaiApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
