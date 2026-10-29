package com.zenvora.app.core.ai

import android.content.Context
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Manages Zen AI Query Credits, authoritative remote persistence with Firebase Firestore,
 * atomic transactions, audit logging in users/{uid}/credit_transactions, monetization refills
 * via Rewarded Ads, and WhatsApp referral rewards.
 *
 * GOOGLE PLAY COMPLIANT: Ratings & Reviews are completely voluntary and unrewarded (0 credits).
 * FIRESTORE AUTHORITATIVE: Remote Firestore is the single source of truth; local cache never
 * overwrites remote admin adjustments.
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
    const val KEY_ALL_QUESTS_COMPLETED = "all_quests_completed_hidden"
    const val KEY_RATE_US_SUBMITTED_TIMESTAMP = "quest_rate_us_submitted_timestamp"

    const val REVIEW_VERIFICATION_MILLIS = 0L // Google Play policy compliant: no arbitrary timers

    const val INITIAL_FREE_CREDITS = 1
    const val NOTIFICATION_BONUS = 1
    const val DEFAULT_PDF_BONUS = 2
    const val RATE_US_BONUS = 0 // Google Play policy compliant: unrewarded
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
    private var firestoreListenerRegistration: ListenerRegistration? = null

    /**
     * Initializes credit state with local preferences and attaches authoritative real-time
     * listener to Firebase Firestore.
     */
    fun init(context: Context) {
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

        attachFirestoreListener(context)

        // Background reconciliation with Firestore
        scope.launch {
            try {
                val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return@launch
                val doc = FirebaseFirestore.getInstance().collection("users").document(uid).get().awaitTask()
                if (doc != null && doc.exists()) {
                    val remoteRemaining = doc.getLong("aiCreditsRemaining")?.toInt()
                    val remoteUsed = doc.getLong("aiCreditsUsed")?.toInt()

                    // Firestore is authoritative source of truth. NEVER overwrite remote with local maxOf!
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
                } else {
                    initUserCreditsInFirestore(uid, localRemaining, localUsed)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Initial credit sync error: ${e.message}")
            }
        }
    }

    /**
     * Attaches authoritative real-time Firestore snapshot listener for the authenticated user.
     * When an admin edits credits directly in Firebase Console, the app receives the change immediately.
     */
    fun attachFirestoreListener(context: Context) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        try {
            firestoreListenerRegistration?.remove()
            val userDocRef = FirebaseFirestore.getInstance().collection("users").document(uid)
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

            firestoreListenerRegistration = userDocRef.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Real-time credit snapshot listener error: ${error.message}")
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    val remoteRemaining = snapshot.getLong("aiCreditsRemaining")?.toInt()
                    val remoteUsed = snapshot.getLong("aiCreditsUsed")?.toInt()

                    if (remoteRemaining != null) {
                        _remainingCredits.value = remoteRemaining
                        prefs.edit().putInt(KEY_REMAINING_CREDITS, remoteRemaining).apply()
                    }
                    if (remoteUsed != null) {
                        _usedCredits.value = remoteUsed
                        prefs.edit().putInt(KEY_USED_CREDITS, remoteUsed).apply()
                    }

                    val remoteRateClaimed = snapshot.getBoolean("questRateUsClaimed") ?: false
                    if (remoteRateClaimed) {
                        prefs.edit().putBoolean(KEY_CLAIMED_RATE_US_BONUS, true).apply()
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error setting up credit snapshot listener: ${e.message}")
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
     * Consumes 1 credit atomically if available.
     * Uses atomic Firestore transaction and logs to users/{uid}/credit_transactions.
     */
    fun consumeCredit(context: Context): Boolean {
        val current = _remainingCredits.value
        if (current <= 0) {
            return false
        }

        // Optimistic local update
        val updatedRemaining = current - 1
        val updatedUsed = _usedCredits.value + 1
        _remainingCredits.value = updatedRemaining
        _usedCredits.value = updatedUsed

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt(KEY_REMAINING_CREDITS, updatedRemaining)
            .putInt(KEY_USED_CREDITS, updatedUsed)
            .apply()

        // Authoritative atomic Firestore transaction & audit log
        scope.launch {
            val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return@launch
            try {
                val firestore = FirebaseFirestore.getInstance()
                val userRef = firestore.collection("users").document(uid)
                val txRef = userRef.collection("credit_transactions").document()

                firestore.runTransaction { transaction ->
                    val snapshot = transaction.get(userRef)
                    val remoteRemaining = snapshot.getLong("aiCreditsRemaining")?.toInt() ?: updatedRemaining
                    val remoteUsed = (snapshot.getLong("aiCreditsUsed")?.toInt() ?: 0) + 1
                    val newRemaining = (remoteRemaining - 1).coerceAtLeast(0)

                    transaction.update(userRef, mapOf(
                        "aiCreditsRemaining" to newRemaining,
                        "aiCreditsUsed" to remoteUsed,
                        "lastCreditUpdated" to FieldValue.serverTimestamp()
                    ))

                    transaction.set(txRef, mapOf(
                        "transactionId" to txRef.id,
                        "type" to "CONSUME",
                        "amount" to -1,
                        "balanceAfter" to newRemaining,
                        "reason" to "Zen AI Query",
                        "timestamp" to FieldValue.serverTimestamp()
                    ))
                }.awaitTask()
            } catch (e: Exception) {
                Log.w(TAG, "Firestore credit consumption transaction error: ${e.message}")
            }
        }

        return true
    }

    /**
     * Refills credits atomically (e.g. +1 for watching rewarded ad, +5 for referral).
     * Uses atomic Firestore transaction and logs to users/{uid}/credit_transactions audit collection.
     */
    fun addCredits(context: Context, amount: Int, reason: String = "Bonus Credit") {
        if (amount <= 0) return

        // Optimistic local update
        val updatedRemaining = _remainingCredits.value + amount
        _remainingCredits.value = updatedRemaining

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt(KEY_REMAINING_CREDITS, updatedRemaining)
            .apply()

        // Authoritative atomic Firestore transaction & audit log
        scope.launch {
            val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return@launch
            try {
                val firestore = FirebaseFirestore.getInstance()
                val userRef = firestore.collection("users").document(uid)
                val txRef = userRef.collection("credit_transactions").document()

                firestore.runTransaction { transaction ->
                    val snapshot = transaction.get(userRef)
                    val remoteRemaining = snapshot.getLong("aiCreditsRemaining")?.toInt() ?: (_remainingCredits.value - amount)
                    val newRemaining = remoteRemaining + amount

                    transaction.set(userRef, mapOf(
                        "aiCreditsRemaining" to newRemaining,
                        "lastCreditUpdated" to FieldValue.serverTimestamp()
                    ), SetOptions.merge())

                    transaction.set(txRef, mapOf(
                        "transactionId" to txRef.id,
                        "type" to "GRANT",
                        "amount" to amount,
                        "balanceAfter" to newRemaining,
                        "reason" to reason,
                        "timestamp" to FieldValue.serverTimestamp()
                    ))
                }.awaitTask()
                Log.d(TAG, "Atomically granted $amount credits! Reason: $reason")
            } catch (e: Exception) {
                Log.w(TAG, "Firestore addCredits transaction error: ${e.message}")
            }
        }
    }

    fun isNotificationBonusClaimed(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_CLAIMED_NOTIFICATION_BONUS, false)
    }

    fun claimNotificationBonus(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_CLAIMED_NOTIFICATION_BONUS, false)) return false
        prefs.edit().putBoolean(KEY_CLAIMED_NOTIFICATION_BONUS, true).apply()
        addCredits(context, NOTIFICATION_BONUS, "Quest: Notification Permission")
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
        addCredits(context, DEFAULT_PDF_BONUS, "Quest: Default PDF Reader")
        syncQuestToFirestore("questDefaultPdfClaimed" to true)
        return true
    }

    // Google Play Policy Compliance: Rate Us is voluntary and unrewarded (0 credits, no fake timers)
    fun isRateUsBonusClaimed(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_CLAIMED_RATE_US_BONUS, false)
    }

    fun getRateUsSubmittedTimestamp(context: Context): Long = 0L

    fun getRateUsStatus(context: Context): RateUsStatus {
        return if (isRateUsBonusClaimed(context)) RateUsStatus.CLAIMED else RateUsStatus.NOT_STARTED
    }

    fun getRateUsRemainingSeconds(context: Context): Int = 0

    fun submitRateUsForReview(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_CLAIMED_RATE_US_BONUS, true).apply()
        syncQuestToFirestore("questRateUsClaimed" to true)
    }

    fun claimRateUsBonus(context: Context): Boolean {
        // Unrewarded for Google Play compliance
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_CLAIMED_RATE_US_BONUS, true).apply()
        syncQuestToFirestore("questRateUsClaimed" to true)
        return true
    }

    fun isReferralBonusClaimed(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_CLAIMED_REFERRAL_BONUS, false)
    }

    fun claimReferralBonus(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_CLAIMED_REFERRAL_BONUS, false)) return false
        prefs.edit().putBoolean(KEY_CLAIMED_REFERRAL_BONUS, true).apply()
        addCredits(context, REFERRAL_BONUS, "Quest: Referral Bonus")
        syncQuestToFirestore("questReferralClaimed" to true)
        return true
    }

    fun isAllQuestsCompleted(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_ALL_QUESTS_COMPLETED, false)) return true

        val questPrefs = context.getSharedPreferences("zenvora_quest_prefs", Context.MODE_PRIVATE)
        if (questPrefs.getBoolean(KEY_ALL_QUESTS_COMPLETED, false)) return true

        val notif = isNotificationBonusClaimed(context)
        val defaultPdf = isDefaultPdfBonusClaimed(context)
        val referral = isReferralBonusClaimed(context) || questPrefs.getBoolean("quest_referral_done", false)

        if (notif && defaultPdf && referral) {
            setAllQuestsCompleted(context)
            return true
        }
        return false
    }

    fun setAllQuestsCompleted(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_ALL_QUESTS_COMPLETED, true).apply()
        val questPrefs = context.getSharedPreferences("zenvora_quest_prefs", Context.MODE_PRIVATE)
        questPrefs.edit().putBoolean(KEY_ALL_QUESTS_COMPLETED, true).apply()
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

    private fun initUserCreditsInFirestore(uid: String, remaining: Int, used: Int) {
        scope.launch {
            try {
                val firestore = FirebaseFirestore.getInstance()
                val userRef = firestore.collection("users").document(uid)
                val txRef = userRef.collection("credit_transactions").document()

                firestore.runTransaction { transaction ->
                    transaction.set(userRef, mapOf(
                        "aiCreditsRemaining" to remaining,
                        "aiCreditsUsed" to used,
                        "lastCreditUpdated" to FieldValue.serverTimestamp()
                    ), SetOptions.merge())

                    transaction.set(txRef, mapOf(
                        "transactionId" to txRef.id,
                        "type" to "INITIAL_GRANT",
                        "amount" to remaining,
                        "balanceAfter" to remaining,
                        "reason" to "New User Free Credit",
                        "timestamp" to FieldValue.serverTimestamp()
                    ))
                }.awaitTask()
            } catch (e: Exception) {
                Log.w(TAG, "Failed to initialize credits in Firestore: ${e.message}")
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
