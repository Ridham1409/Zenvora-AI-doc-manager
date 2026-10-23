package com.zenvora.app.core.util

import android.app.Activity
import android.util.Log
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.UpdateAvailability

/**
 * Handles Google Play In-App Updates to ensure users can seamlessly update to the latest release.
 */
object AppUpdateHelper {

    private const val TAG = "ZenvoraAppUpdate"

    /**
     * Checks for available updates on Google Play.
     * If an update is found, automatically starts the In-App Update flow.
     */
    fun checkForUpdate(
        activity: Activity,
        onUpdateAvailable: ((AppUpdateInfo, AppUpdateManager) -> Unit)? = null,
        onNoUpdateAvailable: (() -> Unit)? = null,
        onError: ((String) -> Unit)? = null
    ) {
        try {
            val appUpdateManager = AppUpdateManagerFactory.create(activity)
            val appUpdateInfoTask = appUpdateManager.appUpdateInfo

            appUpdateInfoTask.addOnSuccessListener { appUpdateInfo ->
                if (appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE
                    && appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
                ) {
                    Log.d(TAG, "Update available: versionCode ${appUpdateInfo.availableVersionCode()}")
                    if (onUpdateAvailable != null) {
                        onUpdateAvailable(appUpdateInfo, appUpdateManager)
                    } else {
                        appUpdateManager.startUpdateFlow(
                            appUpdateInfo,
                            activity,
                            AppUpdateOptions.newBuilder(AppUpdateType.FLEXIBLE).build()
                        )
                    }
                } else {
                    Log.d(TAG, "No update available or not allowed")
                    onNoUpdateAvailable?.invoke()
                }
            }.addOnFailureListener { e ->
                Log.w(TAG, "Failed to check for app update: ${e.message}")
                onError?.invoke(e.message ?: "Unknown error")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Exception during update check: ${e.message}")
            onError?.invoke(e.message ?: "Unknown exception")
        }
    }
}
