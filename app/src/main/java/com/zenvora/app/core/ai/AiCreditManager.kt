package com.zenvora.app.core.ai

import android.content.Context
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Manages Zen AI Query Credits, free limits, monetization refills via Rewarded Ads,
 * and WhatsApp referral rewards.
 */
object AiCreditManager {

    private const val TAG = "ZenvoraAiCredit"
    private const val PREFS_NAME = "zenvora_ai_credits_prefs"
    private const val KEY_REMAINING_CREDITS = "ai_remaining_credits"
    private const val KEY_USED_CREDITS = "ai_used_credits"
    private const val KEY_HAS_INITIALIZED = "ai_has_initialized"

    const val KEY_CLAIMED_NOTIFICATION_BONUS = "quest_claimed_notification_bonus"
    const val KEY_CLAIMED_DEFAULT_PDF_BONUS = "quest_claimed_default_pdf_bonus"
    const val KEY_CLAIMED_RATE_US_BONUS = "quest_claimed_rate_us_bonus"
    const val KEY_CLAIMED_REFERRAL_BONUS = "quest_claimed_referral_bonus"
    const val KEY_RATE_US_SUBMITTED_TIMESTAMP = "quest_rate_us_submitted_timestamp"

    // Verification delay for Rate Us: 3 minutes (180 seconds)
    const val REVIEW_VERIFICATION_MILLIS = 3 * 60 * 1000L

    const val INITIAL_FREE_CREDITS = 1
    const val NOTIFICATION_BONUS = 1
    const val DEFAULT_PDF_BONUS = 2
    const val RATE_US_BONUS = 3
    const val REWARDED_AD_BONUS = 1
    const val REFERRAL_BONUS = 5

    enum class RateUsStatus {
        NOT_STARTED,
        PENDING_REVIEW,
        CLAIMABLE,
        CLAIMED
    }

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val _remainingCredits = MutableStateFlow(INITIAL_FREE_CREDITS)
    val remainingCredits: StateFlow<Int> = _remainingCredits.asStateFlow()

    private val _usedCredits = MutableStateFlow(0)
    val usedCredits: StateFlow<Int> = _usedCredits.asStateFlow()

    private var isInitialized = false

    /**
     * Initializes the credit state from local preferences and syncs with Firestore.
     */
    fun init(context: Context) {
        if (isInitialized) return
        isInitialized = true

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val hasInitialized = prefs.getBoolean(KEY_HAS_INITIALIZED, false)

        val localRemaining = if (!hasInitialized) {
            prefs.edit()
                .putBoolean(KEY_HAS_INITIALIZED, true)
                .putInt(KEY_REMAINING_CREDITS, INITIAL_FREE_CREDITS)
                .putInt(KEY_USED_CREDITS, 0)
                .apply()
            INITIAL_FREE_CREDITS
        } else {
            prefs.getInt(KEY_REMAINING_CREDITS, INITIAL_FREE_CREDITS)
        }

        val localUsed = prefs.getInt(KEY_USED_CREDITS, 0)

        _remainingCredits.value = localRemaining
        _usedCredits.value = localUsed

        // Background sync with Firestore
        scope.launch {
            try {
                val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return@launch
                val doc = FirebaseFirestore.getInstance().collection("users").document(uid).get().awaitTask()
                if (doc != null && doc.exists()) {
                    val remoteRemaining = doc.getLong("aiCreditsRemaining")?.toInt()
                    val remoteUsed = doc.getLong("aiCreditsUsed")?.toInt()

                    if (remoteRemaining != null) {
                        val reconciledRemaining = maxOf(localRemaining, remoteRemaining)
                        _remainingCredits.value = reconciledRemaining
                        prefs.edit().putInt(KEY_REMAINING_CREDITS, reconciledRemaining).apply()
                    }
                    if (remoteUsed != null) {
                        val reconciledUsed = maxOf(localUsed, remoteUsed)
                        _usedCredits.value = reconciledUsed
                        prefs.edit().putInt(KEY_USED_CREDITS, reconciledUsed).apply()
                    }

                    // Check remote quest statuses
                    val remoteRateClaimed = doc.getBoolean("questRateUsClaimed") ?: false
                    if (remoteRateClaimed) {
                        prefs.edit().putBoolean(KEY_CLAIMED_RATE_US_BONUS, true).apply()
                    }
                } else {
                    syncToFirestore(localRemaining, localUsed)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Initial credit sync error: ${e.message}")
            }
        }
    }

    /**
     * Actively syncs local credit state with remote Firestore document.
     */
    fun syncWithFirestore(context: Context) {
        scope.launch {
            try {
                val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return@launch
                val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val doc = FirebaseFirestore.getInstance().collection("users").document(uid).get().awaitTask()
                if (doc != null && doc.exists()) {
                    val remoteRemaining = doc.getLong("aiCreditsRemaining")?.toInt()
                    val remoteUsed = doc.getLong("aiCreditsUsed")?.toInt()

                    if (remoteRemaining != null) {
                        _remainingCredits.value = remoteRemaining
                        prefs.edit().putInt(KEY_REMAINING_CREDITS, remoteRemaining).apply()
                    }
                    if (remoteUsed != null) {
                        _usedCredits.value = remoteUsed
                        prefs.edit().putInt(KEY_USED_CREDITS, remoteUsed).apply()
                    }

                    val remoteRateClaimed = doc.getBoolean("questRateUsClaimed") ?: false
                    if (remoteRateClaimed) {
                        prefs.edit().putBoolean(KEY_CLAIMED_RATE_US_BONUS, true).apply()
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Credit sync with Firestore error: ${e.message}")
            }
        }
    }

    fun canQuery(): Boolean {
        return _remainingCredits.value > 0
    }

    /**
     * Consumes 1 credit if available. Returns true if consumed, false if limit reached.
     */
    fun consumeCredit(context: Context): Boolean {
        val current = _remainingCredits.value
        if (current <= 0) {
            return false
        }

        val updatedRemaining = current - 1
        val updatedUsed = _usedCredits.value + 1

        _remainingCredits.value = updatedRemaining
        _usedCredits.value = updatedUsed

        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putInt(KEY_REMAINING_CREDITS, updatedRemaining)
            .putInt(KEY_USED_CREDITS, updatedUsed)
            .apply()

        syncToFirestore(updatedRemaining, updatedUsed)
        return true
    }

    /**
     * Refills credits (e.g. +1 for watching rewarded ad, +5 for referral).
     */
    fun addCredits(context: Context, amount: Int) {
        if (amount <= 0) return
        val updatedRemaining = _remainingCredits.value + amount
        val currentUsed = _usedCredits.value

        _remainingCredits.value = updatedRemaining

        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putInt(KEY_REMAINING_CREDITS, updatedRemaining)
            .apply()

        syncToFirestore(updatedRemaining, currentUsed)
        Log.d(TAG, "Granted $amount credits! New balance: $updatedRemaining")
    }

    fun isNotificationBonusClaimed(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_CLAIMED_NOTIFICATION_BONUS, false)
    }

    fun claimNotificationBonus(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_CLAIMED_NOTIFICATION_BONUS, false)) return false
        prefs.edit().putBoolean(KEY_CLAIMED_NOTIFICATION_BONUS, true).apply()
        addCredits(context, 1)
        syncQuestToFirestore("questNotificationClaimed" to true)
        return true
    }

    fun isDefaultPdfBonusClaimed(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_CLAIMED_DEFAULT_PDF_BONUS, false)
    }

    fun claimDefaultPdfBonus(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_CLAIMED_DEFAULT_PDF_BONUS, false)) return false
        prefs.edit().putBoolean(KEY_CLAIMED_DEFAULT_PDF_BONUS, true).apply()
        addCredits(context, DEFAULT_PDF_BONUS)
        syncQuestToFirestore("questDefaultPdfClaimed" to true)
        return true
    }

    fun isRateUsBonusClaimed(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_CLAIMED_RATE_US_BONUS, false)
    }

    fun getRateUsSubmittedTimestamp(context: Context): Long {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getLong(KEY_RATE_US_SUBMITTED_TIMESTAMP, 0L)
    }

    fun getRateUsStatus(context: Context): RateUsStatus {
        if (isRateUsBonusClaimed(context)) {
            return RateUsStatus.CLAIMED
        }
        val submittedAt = getRateUsSubmittedTimestamp(context)
        if (submittedAt <= 0L) {
            return RateUsStatus.NOT_STARTED
        }
        val elapsed = System.currentTimeMillis() - submittedAt
        return if (elapsed >= REVIEW_VERIFICATION_MILLIS) {
            RateUsStatus.CLAIMABLE
        } else {
            RateUsStatus.PENDING_REVIEW
        }
    }

    fun getRateUsRemainingSeconds(context: Context): Int {
        val submittedAt = getRateUsSubmittedTimestamp(context)
        if (submittedAt <= 0L) return 0
        val remainingMillis = (submittedAt + REVIEW_VERIFICATION_MILLIS) - System.currentTimeMillis()
        return if (remainingMillis > 0) ((remainingMillis + 999) / 1000).toInt() else 0
    }

    /**
     * Submits the review for verification. Sets timestamp and status to PENDING_REVIEW in local prefs & Firestore.
     */
    fun submitRateUsForReview(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        prefs.edit().putLong(KEY_RATE_US_SUBMITTED_TIMESTAMP, now).apply()

        syncQuestToFirestore(
            "questRateUsStatus" to RateUsStatus.PENDING_REVIEW.name,
            "questRateUsSubmittedAt" to now,
            "questRateUsClaimed" to false
        )
    }

    /**
     * Claims the Rate Us bonus (+3 Credits). Allowed when user has waited the verification cooldown or admin approved.
     */
    fun claimRateUsBonus(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_CLAIMED_RATE_US_BONUS, false)) return false
        prefs.edit().putBoolean(KEY_CLAIMED_RATE_US_BONUS, true).apply()
        addCredits(context, RATE_US_BONUS)
        syncQuestToFirestore(
            "questRateUsClaimed" to true,
            "questRateUsStatus" to RateUsStatus.CLAIMED.name,
            "questRateUsClaimedAt" to System.currentTimeMillis()
        )
        return true
    }

    fun syncQuestToFirestore(vararg entries: Pair<String, Any>) {
        scope.launch {
            try {
                val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return@launch
                FirebaseFirestore.getInstance().collection("users").document(uid).set(
                    entries.toMap(),
                    SetOptions.merge()
                )
            } catch (e: Exception) {
                Log.w(TAG, "Failed to sync quest to Firestore: ${e.message}")
            }
        }
    }

    private fun syncToFirestore(remaining: Int, used: Int) {
        scope.launch {
            try {
                val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return@launch
                FirebaseFirestore.getInstance().collection("users").document(uid).set(
                    mapOf(
                        "aiCreditsRemaining" to remaining,
                        "aiCreditsUsed" to used,
                        "lastCreditUpdated" to System.currentTimeMillis()
                    ),
                    SetOptions.merge()
                )
            } catch (e: Exception) {
                Log.w(TAG, "Failed to sync credits to Firestore: ${e.message}")
            }
        }
    }

    private suspend fun <T> com.google.android.gms.tasks.Task<T>.awaitTask(): T? {
        return kotlinx.coroutines.suspendCancellableCoroutine { cont ->
            addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    cont.resume(task.result, null)
                } else {
                    cont.resume(null, null)
                }
            }
        }
    }
}
