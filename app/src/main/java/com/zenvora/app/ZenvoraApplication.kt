package com.zenvora.app

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.memory.MemoryCache
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class ZenvoraApplication : Application(), SingletonImageLoader.Factory {

    override fun onCreate() {
        super.onCreate()
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val crashFile = java.io.File(filesDir, "crash_log.txt")
                crashFile.writeText("Thread: ${thread.name}\nException: ${throwable.stackTraceToString()}\n")
                getExternalFilesDir(null)?.let { extDir ->
                    java.io.File(extDir, "crash_log.txt").writeText("Thread: ${thread.name}\nException: ${throwable.stackTraceToString()}\n")
                }
            } catch (_: Exception) {
            }
            defaultHandler?.uncaughtException(thread, throwable)
        }
        try {
            PDFBoxResourceLoader.init(applicationContext)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        try {
            com.google.android.gms.ads.MobileAds.initialize(this) {
                com.zenvora.app.core.monetization.AdMobInterstitialManager.preloadAd(this)
                com.zenvora.app.core.monetization.AppOpenAdManager.loadAd(this)
            }
        } catch (_: Exception) {
            // Safe fallback if ads SDK initialization is deferred
        }
        try {
            com.google.firebase.perf.FirebasePerformance.getInstance().isPerformanceCollectionEnabled = true
        } catch (_: Exception) {
            // Fallback if running in an environment without Google Play Services
        }
        try {
            com.zenvora.app.core.notification.ZenvoraFirebaseMessagingService.createNotificationChannel(this)
            com.zenvora.app.core.notification.NotificationCenter.initialize(this)
        } catch (_: Exception) {
            // Safe fallback
        }
        try {
            com.zenvora.app.core.ai.AiCreditManager.init(this)
        } catch (_: Exception) {
            // Safe fallback
        }
    }


    override fun newImageLoader(context: PlatformContext): ImageLoader {
        return ImageLoader.Builder(context)
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.25)
                    .build()
            }
            .build()
    }
}
