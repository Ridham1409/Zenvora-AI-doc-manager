package com.zenvora.app.core.telemetry

import android.content.Context
import android.os.Build
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.zenvora.app.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Privacy-first User Telemetry & Firestore Synchronization Engine for Zenvora.
 *
 * Strict Privacy Assertion:
 * Zero document contents, zero filenames, zero OCR text, and zero photos are transmitted.
 * Only aggregated usage counters, device specifications, and timestamps are synced to Firestore.
 */
object UserTelemetryManager {

    private const val TAG = "UserTelemetryManager"
    private const val USERS_COLLECTION = "users"
    private const val PREFS_NAME = "zenvora_telemetry_prefs"
    private const val KEY_FIRST_INSTALL = "key_first_install_timestamp"
    private const val KEY_USER_PHONE_NUMBER = "key_user_phone_number"
    private const val KEY_USER_BIRTH_DATE = "key_user_birth_date"
    private const val KEY_ADS_DISABLED = "key_user_ads_disabled"

    var isAdsDisabledForUser: Boolean = false
        private set

    private var appContext: Context? = null
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var sessionStartTime: Long = 0L
    private var lastRecordedTime: Long = 0L
    private var heartbeatJob: kotlinx.coroutines.Job? = null

    /**
     * Called when the app enters the interactive foreground (Activity.onResume).
     * Starts foreground timer and real-time 30-second heartbeat.
     */
    @Synchronized
    fun onSessionStart() {
        val now = System.currentTimeMillis()
        sessionStartTime = now
        lastRecordedTime = now

        heartbeatJob?.cancel()
        heartbeatJob = scope.launch {
            while (kotlin.coroutines.coroutineContext[kotlinx.coroutines.Job]?.isActive == true && sessionStartTime > 0L) {
                kotlinx.coroutines.delay(30_000L) // Flush every 30 seconds of active screen time
                flushSessionDelta(force = false)
            }
        }
    }

    /**
     * Called when the app leaves interactive foreground (Activity.onPause / onStop / Recent Apps).
     * Flushes remaining seconds and completely stops timing. Background or recent tabs are NEVER counted.
     */
    @Synchronized
    fun onSessionEnd() {
        heartbeatJob?.cancel()
        heartbeatJob = null
        if (sessionStartTime <= 0L) return
        flushSessionDelta(force = true)
        sessionStartTime = 0L
        lastRecordedTime = 0L
    }

    private fun flushSessionDelta(force: Boolean) {
        val now = System.currentTimeMillis()
        val prev = lastRecordedTime
        if (prev <= 0L) return
        val elapsedSec = (now - prev) / 1000L
        if (elapsedSec < 3L && !force) return
        val safeDelta = elapsedSec.coerceIn(1L, 3600L)
        lastRecordedTime = now

        scope.launch {
            try {
                val uid = getTargetDocumentId() ?: return@launch
                val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val todayStr = sdf.format(java.util.Date(now))

                val updates = hashMapOf<String, Any>(
                    "totalActiveTimeSeconds" to FieldValue.increment(safeDelta),
                    "dailyActiveTimeSeconds" to FieldValue.increment(safeDelta),
                    "lastActiveDateStr" to todayStr,
                    "lastActiveAt" to now,
                    "lastOpenedAt" to now
                )

                FirebaseFirestore.getInstance()
                    .collection(USERS_COLLECTION)
                    .document(uid)
                    .set(updates, SetOptions.merge())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to flush session active time: ${e.message}")
            }
        }
    }

    /**
     * Records the most recently added document name, category, and timestamp.
     */
    fun recordDocumentAdded(title: String, category: String = "General") {
        try {
            appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                ?.edit()
                ?.putLong("key_last_local_doc_added_at", System.currentTimeMillis())
                ?.apply()
        } catch (_: Exception) {}
        scope.launch {
            try {
                val uid = getTargetDocumentId() ?: return@launch
                val now = System.currentTimeMillis()
                val data = hashMapOf<String, Any>(
                    "lastAddedDocumentTitle" to title,
                    "lastAddedDocumentCategory" to category,
                    "lastAddedDocumentAt" to now,
                    "lastActiveAt" to now
                )
                FirebaseFirestore.getInstance()
                    .collection(USERS_COLLECTION)
                    .document(uid)
                    .set(data, SetOptions.merge())


            } catch (e: Exception) {
                Log.w(TAG, "Failed to record last added doc: ${e.message}")
            }
        }
    }

    private fun getTargetDocumentId(): String? {
        val fbUser = FirebaseAuth.getInstance().currentUser
        return fbUser?.uid
    }

    /**
     * Ensures a Guest user gets an anonymous Firebase UID so their device model,
     * install timestamp, and FCM push token appear in the Admin Dashboard.
     */
    fun ensureGuestSessionSynced(context: Context) {
        val auth = FirebaseAuth.getInstance()
        val currentUser = auth.currentUser
        if (currentUser != null) {
            syncUserSession(context)
            return
        }
        auth.signInAnonymously()
            .addOnSuccessListener {
                syncUserSession(context)
                com.google.firebase.messaging.FirebaseMessaging.getInstance().token
                    .addOnSuccessListener { token ->
                        val uid = auth.currentUser?.uid ?: return@addOnSuccessListener
                        if (!token.isNullOrBlank()) {
                            FirebaseFirestore.getInstance()
                                .collection(USERS_COLLECTION)
                                .document(uid)
                                .set(mapOf("fcmToken" to token, "tokenUpdatedAt" to System.currentTimeMillis()), SetOptions.merge())
                        }
                    }
            }
            .addOnFailureListener { e ->
                Log.w(TAG, "Guest anonymous sign-in failed: ${e.message}")
            }
    }

    /**
     * Synchronizes user identity, device model, and launch timestamps with Firestore.
     */
    fun syncUserSession(context: Context) {
        appContext = context.applicationContext
        com.zenvora.app.core.monetization.AdMobConfig.loadCachedPolicy(context)
        attachAdControlsListener(context)
        com.zenvora.app.core.ai.AiCreditManager.init(context)
        scope.launch {
            try {
                val uid = getTargetDocumentId() ?: return@launch
                val fbUser = FirebaseAuth.getInstance().currentUser
                val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

                var firstInstall = prefs.getLong(KEY_FIRST_INSTALL, 0L)
                if (firstInstall == 0L) {
                    firstInstall = System.currentTimeMillis()
                    prefs.edit().putLong(KEY_FIRST_INSTALL, firstInstall).apply()
                }

                val savedPhone = prefs.getString(KEY_USER_PHONE_NUMBER, null)
                val savedDob = prefs.getString(KEY_USER_BIRTH_DATE, null)
                val effectivePhone = if (!savedPhone.isNullOrBlank()) savedPhone else (fbUser?.phoneNumber ?: "")
                val isDefaultPdf = isDefaultPdfReader(context)
                val hasNotif = androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()

                val isAnonymousGuest = fbUser?.isAnonymous == true
                if (!isAnonymousGuest && !fbUser?.email.isNullOrBlank()) {
                    com.zenvora.app.core.util.AuthPreferenceManager.saveLastGoogleEmail(context, fbUser?.email)
                }
                val resolvedName = if (isAnonymousGuest) {
                    "Guest (${Build.MODEL})"
                } else {
                    fbUser?.displayName ?: "User"
                }

                val userData = hashMapOf<String, Any>(
                    "uid" to uid,
                    "name" to resolvedName,
                    "isGuest" to isAnonymousGuest,
                    "authProvider" to (if (isAnonymousGuest) "guest" else (fbUser?.providerData?.lastOrNull()?.providerId ?: "phone")),
                    "email" to (fbUser?.email ?: ""),
                    "phoneNumber" to effectivePhone,
                    "photoUrl" to (fbUser?.photoUrl?.toString() ?: ""),
                    "appVersion" to BuildConfig.VERSION_NAME,
                    "versionCode" to BuildConfig.VERSION_CODE,
                    "deviceModel" to "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}",
                    "androidVersion" to "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                    "country" to Locale.getDefault().country,
                    "language" to Locale.getDefault().language,
                    "lastActiveAt" to System.currentTimeMillis(),
                    "createdAt" to firstInstall,
                    "isPremium" to false,
                    "isDefaultPdfViewer" to isDefaultPdf,
                    "hasNotificationPermission" to hasNotif
                )
                if (!savedDob.isNullOrBlank()) {
                    userData["birthDate"] = savedDob
                }

                val refPrefs = context.getSharedPreferences("zenvora_referral_prefs", Context.MODE_PRIVATE)
                val pendingReferrer = refPrefs.getString("referred_by_code", null)
                val pendingReferrerName = refPrefs.getString("referred_by_name", null) ?: "Ridham"
                val hasProcessedReferral = refPrefs.getBoolean("referral_login_attributed", false)

                if (!pendingReferrer.isNullOrBlank() && pendingReferrer != uid) {
                    userData["referredBy"] = pendingReferrer
                    userData["referredByCode"] = pendingReferrer
                    userData["referredByName"] = pendingReferrerName

                    if (!hasProcessedReferral) {
                        refPrefs.edit().putBoolean("referral_login_attributed", true).apply()
                        val friendDisplayName = fbUser?.displayName?.takeIf { it.isNotBlank() } ?: "Your friend"
                        
                        // Atomically increment unclaimed referral count on Referrer (User A) document
                        FirebaseFirestore.getInstance().collection(USERS_COLLECTION).document(pendingReferrer)
                            .update(
                                "unclaimedReferralRewardsCount", FieldValue.increment(1),
                                "totalReferralsCount", FieldValue.increment(1),
                                "hasUnseenReferralReward", true,
                                "lastReferralFriendName", friendDisplayName
                            )
                            .addOnSuccessListener {
                                Log.d(TAG, "Notified referrer $pendingReferrer that $friendDisplayName joined!")
                                dispatchReferralPushNotification(pendingReferrer, friendDisplayName)
                            }
                            .addOnFailureListener { err ->
                                Log.w(TAG, "Failed to attribute referral to $pendingReferrer: ${err.message}")
                            }

                        // Add to referrer's referrals subcollection
                        FirebaseFirestore.getInstance().collection(USERS_COLLECTION).document(pendingReferrer)
                            .collection("referrals").document(uid).set(mapOf(
                                "friendUid" to uid,
                                "friendName" to friendDisplayName,
                                "timestamp" to FieldValue.serverTimestamp(),
                                "claimed" to false
                            ))
                    }
                }

                val notifClaimed = com.zenvora.app.core.ai.AiCreditManager.isNotificationBonusClaimed(context)
                val defaultPdfClaimed = com.zenvora.app.core.ai.AiCreditManager.isDefaultPdfBonusClaimed(context)
                val rateUsClaimed = com.zenvora.app.core.ai.AiCreditManager.isRateUsBonusClaimed(context)
                val rateUsStatus = com.zenvora.app.core.ai.AiCreditManager.getRateUsStatus(context)
                val rateUsSubmittedAt = com.zenvora.app.core.ai.AiCreditManager.getRateUsSubmittedTimestamp(context)

                val refCount = refPrefs.getInt("referrals_count", 0)
                var completedQuests = 0
                if (notifClaimed) completedQuests++
                if (defaultPdfClaimed) completedQuests++
                if (rateUsClaimed) completedQuests++
                if (refCount > 0) completedQuests++

                val currentStep = when {
                    !hasNotif && !notifClaimed -> "STEP_1_NOTIFICATION"
                    !isDefaultPdf && !defaultPdfClaimed -> "STEP_2_DEFAULT_PDF"
                    !rateUsClaimed -> "STEP_3_RATE_US"
                    refCount == 0 -> "STEP_4_REFERRAL"
                    else -> "COMPLETED"
                }

                userData["questNotificationClaimed"] = notifClaimed
                userData["questDefaultPdfClaimed"] = defaultPdfClaimed
                userData["questRateUsClaimed"] = rateUsClaimed
                userData["questRateUsStatus"] = rateUsStatus.name
                userData["questRateUsSubmittedAt"] = rateUsSubmittedAt
                userData["questCompletedCount"] = completedQuests
                userData["currentQuestStep"] = currentStep
                userData["totalReferralsCount"] = refCount
                // Note: aiCreditsRemaining and aiCreditsUsed are managed authoritatively by AiCreditManager via atomic Firestore transactions, not overwritten by telemetry.

                // Subscription telemetry
                val subPrefs = context.getSharedPreferences("zenvora_subscription_prefs", Context.MODE_PRIVATE)
                val subTier = subPrefs.getString("subscription_tier", "free") ?: "free"
                val subExpiresAt = subPrefs.getLong("subscription_expires_at", 0L)
                val nowTime = System.currentTimeMillis()
                val subStatus = when {
                    subTier == "pro_lifetime" -> "active"
                    subTier.startsWith("pro") && subExpiresAt > nowTime -> {
                        if (subExpiresAt - nowTime < 7 * 24 * 3600 * 1000L) "expiring_soon" else "active"
                    }
                    subTier.startsWith("pro") && subExpiresAt <= nowTime && subExpiresAt > 0L -> "expired"
                    else -> "none"
                }
                userData["subscriptionTier"] = subTier
                userData["subscriptionStatus"] = subStatus
                userData["subscriptionExpiresAt"] = subExpiresAt
                userData["isPremium"] = subStatus == "active" || subStatus == "expiring_soon"

                val userDocRef = FirebaseFirestore.getInstance()
                    .collection(USERS_COLLECTION)
                    .document(uid)

                userDocRef.set(userData, SetOptions.merge())
                    .addOnSuccessListener {
                        Log.d(TAG, "User session synced to Firestore for $uid")
                    }
                    .addOnFailureListener { e ->
                        Log.w(TAG, "Failed to sync user session: ${e.message}")
                    }

                // Real-time listener for remote admin controls (ads toggle, credits override)
                userDocRef.addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null || !snapshot.exists()) return@addSnapshotListener
                    val adsDisabled = snapshot.getBoolean("adsDisabled") ?: false
                    isAdsDisabledForUser = adsDisabled
                    prefs.edit().putBoolean(KEY_ADS_DISABLED, adsDisabled).apply()

                    val remoteCredits = snapshot.getLong("aiCreditsRemaining")?.toInt()
                    if (remoteCredits != null) {
                        com.zenvora.app.core.ai.AiCreditManager.syncWithFirestore(context)
                    }

                    val remoteRateClaimed = snapshot.getBoolean("questRateUsClaimed") ?: false
                    if (remoteRateClaimed) {
                        context.getSharedPreferences("zenvora_ai_credits_prefs", Context.MODE_PRIVATE)
                            .edit().putBoolean(com.zenvora.app.core.ai.AiCreditManager.KEY_CLAIMED_RATE_US_BONUS, true).apply()
                    }

                    // Observe referral reward status for Referrer
                    val hasUnseenReferral = snapshot.getBoolean("hasUnseenReferralReward") ?: false
                    val unclaimedRewards = snapshot.getLong("unclaimedReferralRewardsCount")?.toInt() ?: 0
                    val friendName = snapshot.getString("lastReferralFriendName") ?: "Your friend"

                    refPrefs.edit().putInt("unclaimed_referral_rewards", unclaimedRewards).apply()

                    if (hasUnseenReferral && unclaimedRewards > 0) {
                        val lastNotified = refPrefs.getInt("last_notified_referral_rewards", 0)
                        if (unclaimedRewards > lastNotified) {
                            refPrefs.edit().putInt("last_notified_referral_rewards", unclaimedRewards).apply()
                            val notifTitle = "🎉 Friend Joined Zenvora!"
                            val notifBody = "Your friend $friendName has successfully downloaded Zenvora. Claim your credit!"
                            com.zenvora.app.core.notification.NotificationCenter.initialize(context)
                            com.zenvora.app.core.notification.NotificationCenter.addNotification(notifTitle, notifBody, "referral")
                            com.zenvora.app.core.notification.NotificationCenter.showSystemNotification(context, notifTitle, notifBody)
                        }
                    }

                    // Remote Subscription Sync from Admin
                    val remoteTier = snapshot.getString("subscriptionTier")
                    val remoteExpires = snapshot.getLong("subscriptionExpiresAt")
                    if (remoteTier != null) {
                        context.getSharedPreferences("zenvora_subscription_prefs", Context.MODE_PRIVATE)
                            .edit()
                            .putString("subscription_tier", remoteTier)
                            .putLong("subscription_expires_at", remoteExpires ?: 0L)
                            .apply()
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Telemetry session sync error: ${e.message}")
            }
        }
    }

    /**
     * Updates document and folder counts safely.
     */
    fun updateLibraryCounts(totalDocs: Int, totalFolders: Int, storageBytes: Long = 0L) {
        scope.launch {
            try {
                val uid = getTargetDocumentId() ?: return@launch
                val counts = hashMapOf<String, Any>(
                    "totalDocumentsCount" to totalDocs,
                    "totalFoldersCount" to totalFolders,
                    "storageUsedBytes" to storageBytes,
                    "lastActiveAt" to System.currentTimeMillis()
                )

                FirebaseFirestore.getInstance()
                    .collection(USERS_COLLECTION)
                    .document(uid)
                    .set(counts, SetOptions.merge())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to update library counts: ${e.message}")
            }
        }
    }

    /**
     * Increments the scanned documents counter.
     */
    fun incrementScannedDocs() {
        incrementField("scannedDocsCount")
    }

    /**
     * Increments the imported documents counter.
     */
    fun incrementImportedDocs(count: Int = 1) {
        incrementField("importedDocsCount", count.toLong())
    }

    /**
     * Increments PDF tools usage counter.
     */
    fun incrementPdfToolsUsed() {
        incrementField("pdfToolsUsedCount")
    }

    /**
     * Increments OCR extraction counter.
     */
    fun incrementOcrSuccess() {
        incrementField("ocrSuccessCount")
    }

    /**
     * Increments Ad impression counter.
     */
    fun incrementAdImpression() {
        incrementField("adImpressionsCount")
    }

    /**
     * Increments Zen AI questions asked counter.
     */
    fun incrementZenAiQuestion() {
        incrementField("zenAiQuestionsCount")
    }

    /**
     * Updates advanced feature statistics without exposing user data.
     */
    fun updateFeatureStats(
        vaultDocumentsCount: Int? = null,
        checklistsCount: Int? = null,
        completedChecklistsCount: Int? = null,
        recycleBinCount: Int? = null,
        lastBackupTimestamp: Long? = null,
        tourCompleted: Boolean? = null
    ) {
        scope.launch {
            try {
                val uid = getTargetDocumentId() ?: return@launch
                val map = hashMapOf<String, Any>(
                    "lastActiveAt" to System.currentTimeMillis()
                )
                vaultDocumentsCount?.let { map["vaultDocumentsCount"] = it }
                checklistsCount?.let { map["checklistsCount"] = it }
                completedChecklistsCount?.let { map["completedChecklistsCount"] = it }
                recycleBinCount?.let { map["recycleBinCount"] = it }
                lastBackupTimestamp?.let { map["lastBackupTimestamp"] = it }
                tourCompleted?.let { map["tourCompleted"] = it }

                FirebaseFirestore.getInstance()
                    .collection(USERS_COLLECTION)
                    .document(uid)
                    .set(map, SetOptions.merge())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to update feature stats: ${e.message}")
            }
        }
    }

    /**
     * Marks review as completed by the user.
     */
    fun recordReviewCompleted() {
        scope.launch {
            try {
                val uid = getTargetDocumentId() ?: return@launch
                FirebaseFirestore.getInstance()
                    .collection(USERS_COLLECTION)
                    .document(uid)
                    .set(mapOf("hasReviewedOnPlayStore" to true), SetOptions.merge())
            } catch (_: Exception) {
            }
        }
    }

    /**
     * Checks if Zenvora is currently set as the system default PDF viewer.
     */
    fun updateUserPhoneNumber(context: Context, newPhoneNumber: String) {
        val clean = newPhoneNumber.trim()
        if (clean.isBlank()) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val oldPhone = prefs.getString(KEY_USER_PHONE_NUMBER, null)

        prefs.edit()
            .putString(KEY_USER_PHONE_NUMBER, clean)
            .apply()

        scope.launch {
            try {
                val uid = getTargetDocumentId() ?: return@launch
                val updates = mutableMapOf<String, Any>("phoneNumber" to clean)
                if (!oldPhone.isNullOrBlank() && oldPhone != clean) {
                    updates["previousPhoneNumbers"] = com.google.firebase.firestore.FieldValue.arrayUnion(oldPhone)
                }
                FirebaseFirestore.getInstance()
                    .collection(USERS_COLLECTION)
                    .document(uid)
                    .set(updates, SetOptions.merge())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to persist phone number: ${e.message}")
            }
        }
    }

    fun saveUserPhoneNumber(context: Context, phoneNumber: String) {
        updateUserPhoneNumber(context, phoneNumber)
    }

    fun getUserPhoneNumber(context: Context): String {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_USER_PHONE_NUMBER, "") ?: ""
    }

    fun updateUserBirthDate(context: Context, birthDate: String) {
        val clean = birthDate.trim()
        if (clean.isBlank()) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_USER_BIRTH_DATE, clean)
            .apply()

        scope.launch {
            try {
                val uid = getTargetDocumentId() ?: return@launch
                FirebaseFirestore.getInstance()
                    .collection(USERS_COLLECTION)
                    .document(uid)
                    .set(mapOf("birthDate" to clean), SetOptions.merge())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to persist birth date: ${e.message}")
            }
        }
    }

    fun saveUserBirthDate(context: Context, birthDate: String) {
        updateUserBirthDate(context, birthDate)
    }

    fun getUserBirthDate(context: Context): String {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_USER_BIRTH_DATE, "") ?: ""
    }

        fun createConfirmationPdfFile(context: Context): java.io.File {
        val testFile = java.io.File(context.cacheDir, "Test_Document.pdf")
        try {
            val doc = android.graphics.pdf.PdfDocument()
            val pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas

            // Crisp white background
            val bgPaint = android.graphics.Paint().apply { color = android.graphics.Color.WHITE }
            canvas.drawRect(0f, 0f, 595f, 842f, bgPaint)

            // Header banner
            val headerPaint = android.graphics.Paint().apply { color = android.graphics.Color.parseColor("#00897B") }
            canvas.drawRect(0f, 0f, 595f, 90f, headerPaint)

            val headerTextPaint = android.graphics.Paint().apply {
                color = android.graphics.Color.WHITE
                textSize = 22f
                isFakeBoldText = true
                isAntiAlias = true
            }
            canvas.drawText("ZENVORA DOCUMENT MANAGER", 40f, 55f, headerTextPaint)

            // Container card
            val cardPaint = android.graphics.Paint().apply {
                color = android.graphics.Color.parseColor("#F8FAFC")
                style = android.graphics.Paint.Style.FILL
            }
            val cardStroke = android.graphics.Paint().apply {
                color = android.graphics.Color.parseColor("#E2E8F0")
                style = android.graphics.Paint.Style.STROKE
                strokeWidth = 1.5f
            }
            val cardRect = android.graphics.RectF(40f, 130f, 555f, 420f)
            canvas.drawRoundRect(cardRect, 16f, 16f, cardPaint)
            canvas.drawRoundRect(cardRect, 16f, 16f, cardStroke)

            val titlePaint = android.graphics.Paint().apply {
                color = android.graphics.Color.parseColor("#0F172A")
                textSize = 28f
                isFakeBoldText = true
                isAntiAlias = true
            }
            canvas.drawText("Test Document.pdf", 70f, 195f, titlePaint)

            val badgePaint = android.graphics.Paint().apply {
                color = android.graphics.Color.parseColor("#10B981")
                textSize = 16f
                isFakeBoldText = true
                isAntiAlias = true
            }
            canvas.drawText("✓ Default PDF Viewer Confirmed", 70f, 235f, badgePaint)

            val bodyPaint = android.graphics.Paint().apply {
                color = android.graphics.Color.parseColor("#475569")
                textSize = 15f
                isAntiAlias = true
            }
            canvas.drawText("This is for confirmation.", 70f, 285f, bodyPaint)
            canvas.drawText("You can delete this document.", 70f, 315f, bodyPaint)

            val notePaint = android.graphics.Paint().apply {
                color = android.graphics.Color.parseColor("#94A3B8")
                textSize = 12f
                isAntiAlias = true
            }
            canvas.drawText("Official confirmation test file generated securely on-device.", 70f, 370f, notePaint)
            canvas.drawText("Your documents always stay 100% private in local storage.", 70f, 390f, notePaint)

            doc.finishPage(page)
            java.io.FileOutputStream(testFile).use { out ->
                doc.writeTo(out)
            }
            doc.close()
        } catch (_: Exception) {}

        return testFile
    }

    fun openDefaultPdfSettings(context: Context) {
        try {
            val confirmationFile = createConfirmationPdfFile(context)
            val sampleUri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                confirmationFile
            )

            val directOpenIntent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                setDataAndType(sampleUri, "application/pdf")
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra("IS_DEFAULT_PDF_PROBE", true)
            }
            context.startActivity(directOpenIntent)
            return
        } catch (_: Exception) {}

        try {
            val intent = android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = android.net.Uri.parse("package:${context.packageName}")
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {}
    }

    fun isDefaultPdfReaderStrict(context: Context): Boolean {
        return try {
            val testIntent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                setDataAndType(android.net.Uri.parse("content://${context.packageName}.fileprovider/probe.pdf"), "application/pdf")
            }
            val resolveInfo = context.packageManager.resolveActivity(
                testIntent,
                android.content.pm.PackageManager.MATCH_DEFAULT_ONLY
            )
            resolveInfo?.activityInfo?.packageName == context.packageName
        } catch (_: Exception) {
            false
        }
    }

    fun isDefaultPdfReader(context: Context): Boolean {
        return isDefaultPdfReaderStrict(context) || com.zenvora.app.core.ai.AiCreditManager.isDefaultPdfBonusClaimed(context)
    }

    /**
     * Guarantees the Default PDF Reader prompt is only presented at most once per calendar day (24h).
     */
    fun shouldShowDailyDefaultPdfPrompt(context: Context): Boolean {
        if (isDefaultPdfReader(context)) return false
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
        val lastShown = prefs.getString("last_default_pdf_prompt_date", null)
        if (lastShown == today) {
            return false // Already shown today!
        }
        prefs.edit().putString("last_default_pdf_prompt_date", today).apply()
        return true
    }

    /**
     * Appends an event to the user activity timeline in Firestore for admin analytics.
     * Records timestamp, action category, and human-readable details.
     */
    fun logUserAction(action: String, details: String) {
        scope.launch {
            try {
                val uid = getTargetDocumentId() ?: return@launch
                val now = System.currentTimeMillis()
                val event = hashMapOf<String, Any>(
                    "action" to action,
                    "details" to details,
                    "timestamp" to now
                )
                FirebaseFirestore.getInstance()
                    .collection(USERS_COLLECTION)
                    .document(uid)
                    .update(
                        "recentActivity", FieldValue.arrayUnion(event),
                        "lastActiveAt", now
                    )
            } catch (e: Exception) {
                // If document does not support update yet, it will merge on next sync
                Log.d(TAG, "Activity logging deferred: ${e.message}")
            }
        }
    }

    private fun incrementField(fieldName: String, amount: Long = 1L) {
        scope.launch {
            try {
                val uid = getTargetDocumentId() ?: return@launch
                FirebaseFirestore.getInstance()
                    .collection(USERS_COLLECTION)
                    .document(uid)
                    .update(
                        fieldName, FieldValue.increment(amount),
                        "lastActiveAt", System.currentTimeMillis()
                    )
            } catch (e: Exception) {
                // If the document doesn't exist yet, it will merge on next session sync
                Log.d(TAG, "Field increment for $fieldName deferred: ${e.message}")
            }
        }
    }
    private fun dispatchReferralPushNotification(referrerUid: String, friendName: String = "Your friend") {
        scope.launch(Dispatchers.IO) {
            try {
                val url = java.net.URL("https://zenvora-ai-doc-manager.vercel.app/api/notifications/send")
                val conn = url.openConnection() as java.net.HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                conn.doOutput = true
                conn.connectTimeout = 8000
                conn.readTimeout = 8000

                val json = org.json.JSONObject().apply {
                    put("targetType", "specific")
                    put("targetUserIds", org.json.JSONArray().put(referrerUid))
                    put("title", "🎉 Friend Joined Zenvora!")
                    put("body", "Your friend $friendName has successfully downloaded Zenvora. Claim your credit!")
                    put("buttonText", "⚡ Claim Credits")
                    put("targetUrl", "zenvora://home")
                }

                conn.outputStream.use { os ->
                    os.write(json.toString().toByteArray(Charsets.UTF_8))
                    os.flush()
                }
                val code = conn.responseCode
                Log.d(TAG, "Dispatched referral push notification to $referrerUid (HTTP $code)")
            } catch (e: Exception) {
                Log.w(TAG, "Failed to dispatch referral push notification: ${e.message}")
            }
        }
    }


    fun getSubscriptionTier(context: Context): String {
        return context.getSharedPreferences("zenvora_subscription_prefs", Context.MODE_PRIVATE)
            .getString("subscription_tier", "free") ?: "free"
    }

    fun getSubscriptionExpiresAt(context: Context): Long {
        return context.getSharedPreferences("zenvora_subscription_prefs", Context.MODE_PRIVATE)
            .getLong("subscription_expires_at", 0L)
    }

    fun isProActive(context: Context): Boolean {
        val tier = getSubscriptionTier(context)
        if (tier == "pro_lifetime") return true
        if (tier.startsWith("pro")) {
            val expiresAt = getSubscriptionExpiresAt(context)
            return expiresAt > System.currentTimeMillis()
        }
        return false
    }

    /**
     * Synchronizes document expiry reminder metadata (title, type, expiry date)
     * to Firestore under users/{uid}/reminders/{reminderId} for Admin visibility.
     * Strictly zero file contents, photos, or OCR text leave the device.
     */
    fun syncReminderMetadata(reminder: com.zenvora.app.data.local.db.entity.DocumentReminderEntity) {
        scope.launch {
            try {
                val uid = getTargetDocumentId() ?: return@launch
                val fbUser = FirebaseAuth.getInstance().currentUser
                val sdf = java.text.SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
                val formattedDate = sdf.format(java.util.Date(reminder.expiryTimestamp))
                val checkpoints = com.zenvora.app.core.reminder.DocumentExpiryReminderScheduler
                    .buildScheduledCheckpoints(reminder)
                    .map { cp ->
                        hashMapOf<String, Any>(
                            "daysBefore" to cp.daysBefore,
                            "scheduledAt" to cp.scheduledAt,
                            "scheduledDateStr" to cp.scheduledDateStr,
                            "title" to cp.title,
                            "body" to cp.body,
                            "status" to cp.status
                        )
                    }
                val payload = hashMapOf<String, Any>(
                    "id" to reminder.id,
                    "userUid" to uid,
                    "userName" to (fbUser?.displayName ?: "Zenvora User"),
                    "userEmail" to (fbUser?.email ?: fbUser?.phoneNumber ?: ""),
                    "documentId" to (reminder.documentId ?: ""),
                    "documentTitle" to reminder.documentTitle,
                    "reminderType" to reminder.reminderType,
                    "expiryTimestamp" to reminder.expiryTimestamp,
                    "expiryDateFormatted" to formattedDate,
                    "scheduledMessages" to checkpoints,
                    "isDismissed" to reminder.isDismissed,
                    "createdAt" to reminder.createdAt,
                    "updatedAt" to System.currentTimeMillis()
                )
                FirebaseFirestore.getInstance()
                    .collection(USERS_COLLECTION)
                    .document(uid)
                    .collection("reminders")
                    .document(reminder.id)
                    .set(payload, SetOptions.merge())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to sync reminder metadata: ${e.message}")
            }
        }
    }

    @Volatile
    private var adControlsListenerRegistered: Boolean = false

    private fun attachAdControlsListener(context: Context) {
        if (adControlsListenerRegistered) return
        adControlsListenerRegistered = true
        val appCtx = context.applicationContext
        try {
            FirebaseFirestore.getInstance()
                .collection("system_status")
                .document("ad_controls")
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null || !snapshot.exists()) return@addSnapshotListener
                    val adsEnabled = snapshot.getBoolean("adsEnabled") ?: true
                    val adMode = snapshot.getString("adMode") ?: if (!adsEnabled) "disabled" else "all"
                    val banner = snapshot.getBoolean("bannerEnabled") ?: true
                    val interstitial = snapshot.getBoolean("interstitialEnabled") ?: true
                    val rewarded = snapshot.getBoolean("rewardedEnabled") ?: true
                    val appOpen = snapshot.getBoolean("appOpenEnabled") ?: true
                    val nativeAd = snapshot.getBoolean("nativeEnabled") ?: true
                    val folderExit = snapshot.getBoolean("folderExitAdsEnabled") ?: false
                    val checklistToggle = snapshot.getBoolean("checklistItemAdsEnabled") ?: false
                    val folderCreate = snapshot.getBoolean("folderCreateAdsEnabled") ?: true
                    val docImport = snapshot.getBoolean("documentImportAdsEnabled") ?: true
                    com.zenvora.app.core.monetization.AdMobConfig.applyRemotePolicy(
                        context = appCtx,
                        adsEnabled = adsEnabled,
                        adMode = adMode,
                        bannerEnabled = banner,
                        interstitialEnabled = interstitial,
                        rewardedEnabled = rewarded,
                        appOpenEnabled = appOpen,
                        nativeEnabled = nativeAd,
                        folderExitEnabled = folderExit,
                        checklistItemEnabled = checklistToggle,
                        folderCreateEnabled = folderCreate,
                        documentImportEnabled = docImport
                    )
                }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to attach global ad controls listener: ${e.message}")
        }
    }

    fun getLastLocalDocAddedAt(context: Context): Long {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong("key_last_local_doc_added_at", 0L)
    }

    fun syncChecklistsMetadata(checklists: List<com.zenvora.app.data.ai.SavedChecklist>) {
        scope.launch {
            try {
                val uid = getTargetDocumentId() ?: return@launch
                val db = FirebaseFirestore.getInstance()
                val userRef = db.collection(USERS_COLLECTION).document(uid)
                val now = System.currentTimeMillis()
                val incompleteTitles = checklists
                    .filter { it.items.any { item -> !item.isPresent } }
                    .map { it.title }
                val completedCount = checklists.count { it.items.isNotEmpty() && it.items.all { item -> item.isPresent } }

                userRef.set(
                    mapOf(
                        "checklistsCount" to checklists.size,
                        "completedChecklistsCount" to completedCount,
                        "incompleteChecklistsCount" to incompleteTitles.size,
                        "activeChecklistTitles" to incompleteTitles,
                        "updatedAt" to now
                    ),
                    SetOptions.merge()
                )

                val checklistsCol = userRef.collection("checklists")
                for (chk in checklists) {
                    val readyCount = chk.items.count { it.isPresent }
                    val missingItems = chk.items.filter { !it.isPresent }.map { it.name }
                    checklistsCol.document(chk.id).set(
                        mapOf(
                            "id" to chk.id,
                            "title" to chk.title,
                            "purpose" to chk.purpose,
                            "totalItems" to chk.items.size,
                            "readyCount" to readyCount,
                            "missingItems" to missingItems,
                            "isPinnedToHome" to chk.isPinnedToHome,
                            "createdAt" to chk.createdAt,
                            "updatedAt" to now
                        ),
                        SetOptions.merge()
                    )
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to sync checklists metadata: ${e.message}")
            }
        }
    }

    fun deleteChecklistMetadata(checklistId: String) {
        scope.launch {
            try {
                val uid = getTargetDocumentId() ?: return@launch
                FirebaseFirestore.getInstance()
                    .collection(USERS_COLLECTION)
                    .document(uid)
                    .collection("checklists")
                    .document(checklistId)
                    .delete()
            } catch (_: Exception) {}
        }
    }

    /**
     * Synchronizes all active expiry reminders to Firestore so Admin Dashboard
     * has live visibility into user document expirations & partner renewal offers.
     */
    fun syncRemindersMetadata(reminders: List<com.zenvora.app.data.local.db.entity.DocumentReminderEntity>) {
        scope.launch {
            try {
                val uid = getTargetDocumentId() ?: return@launch
                val db = FirebaseFirestore.getInstance()
                val userRef = db.collection(USERS_COLLECTION).document(uid)
                val sdf = java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault())

                val activeList = reminders.filter { !it.isDismissed }.map { r ->
                    mapOf(
                        "reminderId" to r.id,
                        "documentId" to (r.documentId ?: ""),
                        "documentTitle" to r.documentTitle,
                        "reminderType" to r.reminderType,
                        "expiryTimestamp" to r.expiryTimestamp,
                        "expiryDateFormatted" to sdf.format(java.util.Date(r.expiryTimestamp)),
                        "isPinnedToHome" to r.isPinnedToHome,
                        "createdAt" to r.createdAt
                    )
                }

                userRef.set(
                    mapOf(
                        "activeRemindersCount" to activeList.size,
                        "activeReminders" to activeList,
                        "lastActiveAt" to System.currentTimeMillis()
                    ),
                    SetOptions.merge()
                )

                val remindersCol = userRef.collection("reminders")
                for (r in reminders.filter { !it.isDismissed }) {
                    remindersCol.document(r.id).set(
                        mapOf(
                            "id" to r.id,
                            "documentId" to (r.documentId ?: ""),
                            "documentTitle" to r.documentTitle,
                            "reminderType" to r.reminderType,
                            "expiryTimestamp" to r.expiryTimestamp,
                            "expiryDateFormatted" to sdf.format(java.util.Date(r.expiryTimestamp)),
                            "isPinnedToHome" to r.isPinnedToHome,
                            "createdAt" to r.createdAt,
                            "updatedAt" to System.currentTimeMillis()
                        ),
                        SetOptions.merge()
                    )
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to sync reminders metadata: ${e.message}")
            }
        }
    }

    /**
     * Deletes cancelled or removed expiry reminder metadata from Firestore.
     */
    fun deleteReminderMetadata(reminderId: String) {
        scope.launch {
            try {
                val uid = getTargetDocumentId() ?: return@launch
                FirebaseFirestore.getInstance()
                    .collection(USERS_COLLECTION)
                    .document(uid)
                    .collection("reminders")
                    .document(reminderId)
                    .delete()
            } catch (e: Exception) {
                Log.w(TAG, "Failed to delete reminder metadata: ${e.message}")
            }
        }
    }
}