package com.foliospace

class ReturningUserApp : android.app.Application() {
    override fun onCreate() {
        super.onCreate()
        getSharedPreferences("folio_about",0).edit().putBoolean(introKey,true).commit()
    }
}
