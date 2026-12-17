package com.omnikit.app

import android.app.Application
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader

class OmniKitApp : Application() {
    override fun onCreate() {
        super.onCreate()
        PDFBoxResourceLoader.init(applicationContext)
    }
}
