package org.miryolove.miryonotes

import android.app.Application

class MiryoApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppGraph.init(this)
    }
}
