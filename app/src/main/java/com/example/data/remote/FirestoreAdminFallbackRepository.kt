package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.AdminManagedUser
import com.example.data.model.GlobalAnnouncement
import com.example.data.model.LoginSliderSettings
import com.example.data.model.WalletAccount
import com.example.data.model.WalletConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.util.UUID

internal fun isFunctionNotDeployed(e: Throwable): Boolean {
    var cur: Throwable? = e
    while (cur != null) {
        val msg = cur.message.orEmpty().uppercase()
        if (msg.contains("NOT_FOUND") || msg.contains("UNIMPLEMENTED") || msg.contains("UNAVAILABLE")) {
            return true
        }
        cur = cur.cause
    }
    return false
}

internal fun resolveFirestoreInstance(context: Context?): FirebaseFirestore =
    FirestoreProvider.get(context)

class FirestoreAdminFallbackRepository(
    private val context: Context? = null,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val db: FirebaseFirestore
        get() = resolveFirestoreInstance(context)

    private fun requireUid(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in first.")

    private fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$salt:$pin".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun maskAccount(number: String): String {
        val clean = number.trim()
        return if (clean.length >= 6) "${clean.take(3)}****${clean.takeLast(3)}" else clean
    }

    suspend fun getWalletDashboard(): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: return@runCatching
        val ref = db.collection("wallet_accounts").document(uid)
        val snap = ref.get().await()
        if (!snap.exists()) {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "addMoneyBalance" to 0.0,
                    "rewardBalance" to 0.0,
                    "totalBalance" to 0.0,
                    "verified" to true,
                    "hasWithdrawPin" to false,
                    "savedMethod" to "",
                    "savedAccountNumber" to "",
                    "savedAccountMasked" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun submitDepositRequest(
        provider: String,
        amount: Double,
        trxId: String,
        senderNumber: String
    ): Result<DepositSubmissionResult> = runCatching {
        val uid = requireUid()
        val cleanProv = provider.trim().lowercase()
        val cleanTrx = trxId.trim().uppercase()
        require(cleanProv in setOf("bkash", "nagad", "rocket", "upay")) { "Invalid provider" }
        require(cleanTrx.length >= 4) { "Invalid Transaction ID" }

        val cfgSnap = db.collection("app_config").document("wallet_settings").get().await()
        val cfg = cfgSnap.toObject(WalletConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: WalletConfig()
        require(cfg.walletEnabled) { "Wallet deposits are currently disabled by Admin." }
        require(cfg.methodEnabled[cleanProv] != false) {
            "${cleanProv.uppercase()} deposits are currently disabled by Admin."
        }
        require(amount >= cfg.minDeposit && amount <= cfg.maxDeposit) {
            "Amount must be between ৳${cfg.minDeposit.toInt()} and ৳${cfg.maxDeposit.toInt()}"
        }

        val reqRef = db.collection("deposit_requests").document()
        val receiptId = "RCP-${reqRef.id.take(8).uppercase()}"
        val modeAtSubmission = if (cfg.autoVerifyEnabled && cfg.depositMode != "manual") "auto" else "manual"
        val merchant = cfg.providerNumbers[cleanProv].orEmpty()
        reqRef.set(
            mapOf(
                "receiptId" to receiptId,
                "userId" to uid,
                "userEmail" to (auth.currentUser?.email ?: ""),
                "provider" to cleanProv,
                "amount" to amount,
                "trxId" to cleanTrx,
                "senderNumber" to senderNumber.trim(),
                "merchantNumber" to merchant,
                "modeAtSubmission" to modeAtSubmission,
                "verificationSource" to "manual_review",
                "status" to "pending",
                "autoVerified" to false,
                "verifiedBy" to "",
                "adminNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        val walletSnap = db.collection("wallet_accounts").document(uid).get().await()
        val currentBal = (walletSnap.getDouble("totalBalance")) ?: 0.0
        DepositSubmissionResult(
            requestId = reqRef.id,
            status = "pending",
            autoVerified = false,
            newBalance = currentBal,
            amount = amount,
            receiptId = receiptId,
            modeAtSubmission = modeAtSubmission,
            verificationSource = "manual_review"
        )
    }

    suspend fun saveWithdrawalPinAndAccount(
        provider: String,
        accountNumber: String,
        pin: String,
        currentPin: String
    ): Result<String> = runCatching {
        val uid = requireUid()
        val cleanProv = provider.trim().lowercase()
        val cleanAcc = accountNumber.trim()
        val cleanPin = pin.trim()
        require(cleanProv in setOf("bkash", "nagad", "rocket", "upay")) { "Select a valid provider" }
        require(cleanAcc.length in 10..18) { "Enter a valid mobile banking account number" }
        require(cleanPin.length in 4..6 && cleanPin.all { it.isDigit() }) { "PIN must be 4-6 digits" }

        val secRef = db.collection("wallet_security").document(uid)
        val secSnap = secRef.get().await()
        if (secSnap.exists()) {
            val oldHash = secSnap.getString("pinHash").orEmpty()
            val salt = secSnap.getString("salt").orEmpty()
            if (oldHash.isNotBlank() && hashPin(currentPin.trim(), salt) != oldHash) {
                error("Current PIN is incorrect")
            }
        }
        val newSalt = UUID.randomUUID().toString().take(12)
        val newHash = hashPin(cleanPin, newSalt)
        val masked = maskAccount(cleanAcc)

        secRef.set(
            mapOf(
                "userId" to uid,
                "salt" to newSalt,
                "pinHash" to newHash,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        val walletRef = db.collection("wallet_accounts").document(uid)
        val walletSnap = walletRef.get().await()
        if (!walletSnap.exists()) {
            walletRef.set(
                mapOf(
                    "userId" to uid,
                    "addMoneyBalance" to 0.0,
                    "rewardBalance" to 0.0,
                    "totalBalance" to 0.0,
                    "verified" to true,
                    "hasWithdrawPin" to true,
                    "savedMethod" to cleanProv,
                    "savedAccountNumber" to cleanAcc,
                    "savedAccountMasked" to masked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            walletRef.update(
                mapOf(
                    "hasWithdrawPin" to true,
                    "savedMethod" to cleanProv,
                    "savedAccountNumber" to cleanAcc,
                    "savedAccountMasked" to masked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        masked
    }

    suspend fun submitWithdrawalRequest(
        provider: String,
        accountNumber: String,
        amount: Double,
        pin: String
    ): Result<WithdrawSubmissionResult> = runCatching {
        val uid = requireUid()
        val cleanProv = provider.trim().lowercase()
        val cleanAcc = accountNumber.trim()
        val cleanPin = pin.trim()

        val cfgSnap = db.collection("app_config").document("wallet_settings").get().await()
        val cfg = cfgSnap.toObject(WalletConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: WalletConfig()
        require(cfg.walletEnabled) { "Withdrawals are disabled by Admin" }
        require(amount >= cfg.minWithdraw && amount <= cfg.maxWithdraw) {
            "Withdrawal must be between ৳${cfg.minWithdraw.toInt()} and ৳${cfg.maxWithdraw.toInt()}"
        }

        val secSnap = db.collection("wallet_security").document(uid).get().await()
        require(secSnap.exists()) { "Set your Withdrawal PIN first" }
        val expectedHash = secSnap.getString("pinHash").orEmpty()
        val salt = secSnap.getString("salt").orEmpty()
        require(hashPin(cleanPin, salt) == expectedHash) { "Incorrect Withdrawal PIN" }

        val masked = maskAccount(cleanAcc)
        val reqRef = db.collection("withdrawal_requests").document()
        val txRef = db.collection("wallet_transactions").document()
        val walletRef = db.collection("wallet_accounts").document(uid)

        val newBal = db.runTransaction { tx ->
            val wSnap = tx.get(walletRef)
            val w = wSnap.toObject(WalletAccount::class.java) ?: WalletAccount(id = uid, userId = uid)
            require(w.totalBalance >= amount) { "Insufficient wallet balance" }
            val deductAdd = minOf(w.addMoneyBalance, amount)
            val deductReward = amount - deductAdd
            val nextAdd = (w.addMoneyBalance - deductAdd).coerceAtLeast(0.0)
            val nextRew = (w.rewardBalance - deductReward).coerceAtLeast(0.0)
            val nextTotal = (nextAdd + nextRew).coerceAtLeast(0.0)

            tx.update(
                walletRef,
                mapOf(
                    "addMoneyBalance" to nextAdd,
                    "rewardBalance" to nextRew,
                    "totalBalance" to nextTotal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            tx.set(
                reqRef,
                mapOf(
                    "userId" to uid,
                    "userEmail" to (auth.currentUser?.email ?: ""),
                    "provider" to cleanProv,
                    "accountNumber" to cleanAcc,
                    "accountMasked" to masked,
                    "amount" to amount,
                    "status" to "pending",
                    "adminNote" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            tx.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "type" to "withdraw_request",
                    "direction" to "debit",
                    "amount" to amount,
                    "provider" to cleanProv,
                    "trxId" to reqRef.id,
                    "titleEn" to "Withdrawal Request",
                    "titleBn" to "টাকা উত্তোলন অনুরোধ",
                    "status" to "pending",
                    "refId" to reqRef.id,
                    "balanceAfter" to nextTotal,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            nextTotal
        }.await()

        WithdrawSubmissionResult(
            requestId = reqRef.id,
            status = "pending",
            amount = amount,
            newBalance = newBal,
            accountMasked = masked
        )
    }

    suspend fun unlockQuizWithWallet(sheetId: String): Result<Double> = runCatching {
        val uid = requireUid()
        val sheetRef = db.collection("quiz_sheets").document(sheetId)
        val unlockRef = db.collection("pack_unlocks").document("${uid}_$sheetId")
        val walletRef = db.collection("wallet_accounts").document(uid)
        val txRef = db.collection("wallet_transactions").document()

        db.runTransaction { tx ->
            val sheetSnap = tx.get(sheetRef)
            val price = sheetSnap.getDouble("priceBdt") ?: 0.0
            val titleEn = sheetSnap.getString("titleEn").orEmpty()
            val existingUnlock = tx.get(unlockRef)
            val wSnap = tx.get(walletRef)
            val w = wSnap.toObject(WalletAccount::class.java) ?: WalletAccount(id = uid, userId = uid)
            if (existingUnlock.exists() && existingUnlock.getBoolean("active") == true) {
                return@runTransaction w.totalBalance
            }
            require(w.totalBalance >= price) { "Insufficient wallet balance" }
            val deductAdd = minOf(w.addMoneyBalance, price)
            val deductRew = price - deductAdd
            val nextAdd = (w.addMoneyBalance - deductAdd).coerceAtLeast(0.0)
            val nextRew = (w.rewardBalance - deductRew).coerceAtLeast(0.0)
            val nextTotal = (nextAdd + nextRew).coerceAtLeast(0.0)

            tx.update(
                walletRef,
                mapOf(
                    "addMoneyBalance" to nextAdd,
                    "rewardBalance" to nextRew,
                    "totalBalance" to nextTotal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            tx.set(
                unlockRef,
                mapOf(
                    "userId" to uid,
                    "sheetId" to sheetId,
                    "source" to "wallet",
                    "referenceId" to txRef.id,
                    "priceBdtSnapshot" to price,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            tx.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "type" to "unlock_quiz",
                    "direction" to "debit",
                    "amount" to price,
                    "provider" to "wallet",
                    "trxId" to txRef.id,
                    "titleEn" to "Unlocked: $titleEn",
                    "titleBn" to "আনলক করা হয়েছে: $titleEn",
                    "status" to "completed",
                    "refId" to sheetId,
                    "balanceAfter" to nextTotal,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            nextTotal
        }.await()
    }

    suspend fun reviewDepositRequest(requestId: String, action: String, adminNote: String): Result<Unit> = runCatching {
        val adminUid = requireUid()
        val approve = action.equals("approve", ignoreCase = true)
        val depRef = db.collection("deposit_requests").document(requestId)
        db.runTransaction { tx ->
            val depSnap = tx.get(depRef)
            require(depSnap.exists()) { "Deposit request not found" }
            if (depSnap.getString("status") != "pending") return@runTransaction
            val userId = depSnap.getString("userId").orEmpty()
            val amount = depSnap.getDouble("amount") ?: 0.0
            val provider = depSnap.getString("provider").orEmpty()
            val trxId = depSnap.getString("trxId").orEmpty()
            val receiptId = depSnap.getString("receiptId").orEmpty().ifBlank { "RCP-${requestId.take(8).uppercase()}" }
            val senderNumber = depSnap.getString("senderNumber").orEmpty()
            val merchantNumber = depSnap.getString("merchantNumber").orEmpty()
            val modeAtSubmission = depSnap.getString("modeAtSubmission").orEmpty().ifBlank { "manual" }
            val resolvedNote = adminNote.trim().ifBlank { if (approve) "Approved by admin" else "Rejected by admin" }
            val wRef = db.collection("wallet_accounts").document(userId)
            val wSnap = if (approve) tx.get(wRef) else null

            tx.update(
                depRef,
                mapOf(
                    "receiptId" to receiptId,
                    "verificationSource" to "manual_admin",
                    "status" to if (approve) "approved" else "rejected",
                    "verifiedBy" to adminUid,
                    "adminNote" to resolvedNote,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (approve && wSnap != null) {
                val cur = wSnap.toObject(WalletAccount::class.java) ?: WalletAccount(id = userId, userId = userId)
                val nextAdd = cur.addMoneyBalance + amount
                val nextTotal = nextAdd + cur.rewardBalance
                tx.set(
                    wRef,
                    mapOf(
                        "userId" to userId,
                        "addMoneyBalance" to nextAdd,
                        "rewardBalance" to cur.rewardBalance,
                        "totalBalance" to nextTotal,
                        "verified" to true,
                        "hasWithdrawPin" to cur.hasWithdrawPin,
                        "savedMethod" to cur.savedMethod,
                        "savedAccountNumber" to cur.savedAccountNumber,
                        "savedAccountMasked" to cur.savedAccountMasked,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                )
                val txDoc = db.collection("wallet_transactions").document("dep_$requestId")
                tx.set(
                    txDoc,
                    mapOf(
                        "receiptId" to receiptId,
                        "userId" to userId,
                        "type" to "deposit",
                        "direction" to "credit",
                        "amount" to amount,
                        "provider" to provider,
                        "trxId" to trxId,
                        "senderNumber" to senderNumber,
                        "merchantNumber" to merchantNumber,
                        "modeAtSubmission" to modeAtSubmission,
                        "verificationSource" to "manual_admin",
                        "titleEn" to "Deposit Approved (${provider.uppercase()})",
                        "titleBn" to "ডিপোজিট অনুমোদিত",
                        "status" to "completed",
                        "refId" to requestId,
                        "adminNote" to resolvedNote,
                        "balanceAfter" to nextTotal,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }.await()
    }

    suspend fun reviewWithdrawalRequest(requestId: String, action: String, adminNote: String): Result<Unit> = runCatching {
        requireUid()
        val approve = action.equals("approve", ignoreCase = true)
        val wdRef = db.collection("withdrawal_requests").document(requestId)
        db.runTransaction { tx ->
            val snap = tx.get(wdRef)
            require(snap.exists()) { "Withdrawal request not found" }
            if (snap.getString("status") != "pending") return@runTransaction
            val userId = snap.getString("userId").orEmpty()
            val amount = snap.getDouble("amount") ?: 0.0
            val wRef = db.collection("wallet_accounts").document(userId)
            val wSnap = if (!approve) tx.get(wRef) else null

            tx.update(
                wdRef,
                mapOf(
                    "status" to if (approve) "approved" else "rejected",
                    "adminNote" to adminNote.trim(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (!approve && wSnap != null) {
                val cur = wSnap.toObject(WalletAccount::class.java) ?: WalletAccount(id = userId, userId = userId)
                val nextAdd = cur.addMoneyBalance + amount
                val nextTotal = nextAdd + cur.rewardBalance
                tx.update(
                    wRef,
                    mapOf(
                        "addMoneyBalance" to nextAdd,
                        "totalBalance" to nextTotal,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val refundTx = db.collection("wallet_transactions").document()
                tx.set(
                    refundTx,
                    mapOf(
                        "userId" to userId,
                        "type" to "withdraw_refund",
                        "direction" to "credit",
                        "amount" to amount,
                        "provider" to (snap.getString("provider") ?: ""),
                        "trxId" to requestId,
                        "titleEn" to "Withdrawal Refunded",
                        "titleBn" to "উইথড্র ফেরত",
                        "status" to "completed",
                        "refId" to requestId,
                        "balanceAfter" to nextTotal,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }.await()
    }

    suspend fun updateWalletConfig(
        walletEnabled: Boolean,
        autoVerifyEnabled: Boolean,
        minDeposit: Double,
        maxDeposit: Double,
        defaultDepositAmount: Double,
        minWithdraw: Double,
        maxWithdraw: Double,
        providerNumbers: Map<String, String>,
        depositMode: String? = null,
        methodEnabled: Map<String, Boolean>? = null
    ): Result<Unit> = runCatching {
        requireUid()
        val resolvedMode = (depositMode ?: if (autoVerifyEnabled) "auto" else "manual").trim().lowercase()
        val resolvedAuto = resolvedMode != "manual" && autoVerifyEnabled
        val payload = mutableMapOf<String, Any>(
            "walletEnabled" to walletEnabled,
            "autoVerifyEnabled" to resolvedAuto,
            "depositMode" to if (resolvedAuto) "auto" else "manual",
            "minDeposit" to minDeposit,
            "maxDeposit" to maxDeposit,
            "defaultDepositAmount" to defaultDepositAmount,
            "minWithdraw" to minWithdraw,
            "maxWithdraw" to maxWithdraw,
            "quickDepositAmounts" to listOf(50.0, 100.0, 200.0, 500.0),
            "providerNumbers" to providerNumbers.mapValues { it.value.trim() },
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (methodEnabled != null) {
            payload["methodEnabled"] = methodEnabled
        }
        val batch = db.batch()
        batch.set(db.collection("app_config").document("wallet_settings"), payload, SetOptions.merge())
        batch.set(
            db.collection("app_config").document("public_settings"),
            mapOf("walletEnabled" to walletEnabled, "updatedAt" to FieldValue.serverTimestamp()),
            SetOptions.merge()
        )
        batch.commit().await()
    }

    suspend fun saveLoginSliderSettings(settings: LoginSliderSettings): Result<Unit> = runCatching {
        requireUid()
        db.collection("app_config").document("login_slider_settings").set(
            mapOf(
                "enabled" to settings.enabled,
                "showOnLogin" to settings.showOnLogin,
                "showOnRegister" to settings.showOnRegister,
                "autoPlay" to settings.autoPlay,
                "intervalSeconds" to settings.intervalSeconds.coerceIn(2, 15),
                "transitionEffect" to if (settings.transitionEffect == "fade") "fade" else "slide",
                "swipeEnabled" to settings.swipeEnabled,
                "showIndicators" to settings.showIndicators,
                "infiniteLoop" to settings.infiniteLoop,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
    }

    suspend fun addAutoPaymentRecord(
        provider: String,
        trxId: String,
        amount: Double,
        senderNumber: String
    ): Result<Unit> = runCatching {
        requireUid()
        val cleanProv = provider.trim().lowercase()
        val cleanTrx = trxId.trim().uppercase()
        require(cleanTrx.length >= 4 && amount > 0.0) { "Valid TrxID and amount required" }
        db.collection("auto_payment_records").document("${cleanProv}_$cleanTrx").set(
            mapOf(
                "provider" to cleanProv,
                "trxId" to cleanTrx,
                "amount" to amount,
                "senderNumber" to senderNumber.trim(),
                "status" to "unused",
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun syncMyAdminClaims(): Result<Boolean> = runCatching {
        val user = auth.currentUser ?: return@runCatching false
        val uid = user.uid
        if (RealtimeDatabaseManager.isBootstrapAdminUid(uid)) return@runCatching true
        val adminDoc = db.collection("admins").document(uid).get().await()
        if (adminDoc.exists() && adminDoc.getBoolean("active") != false) return@runCatching true
        val roleDoc = db.collection("roles").document(uid).get().await()
        if (roleDoc.exists() && roleDoc.getBoolean("active") == true &&
            roleDoc.getString("role") in setOf("admin", "super_admin", "quiz_editor")
        ) {
            return@runCatching true
        }
        val rtdbSnap = runCatching { RealtimeDatabaseManager.adminsRef().child(uid).get().await() }.getOrNull()
        rtdbSnap != null && RealtimeDatabaseManager.isAdminSnapshot(rtdbSnap)
    }

    suspend fun grantOrRevokeAdmin(emailOrUid: String, role: String, active: Boolean): Result<String> = runCatching {
        val actorUid = requireUid()
        val clean = emailOrUid.trim()
        val isEmail = clean.contains("@")
        val targetSnap = if (isEmail) {
            val res = db.collection("users").whereEqualTo("email", clean.lowercase()).limit(1).get().await()
            if (!res.isEmpty) res.documents.first()
            else {
                val resRaw = db.collection("users").whereEqualTo("email", clean).limit(1).get().await()
                resRaw.documents.firstOrNull()
            }
        } else {
            db.collection("users").document(clean).get().await().takeIf { it.exists() }
        }
        val targetUid = targetSnap?.id ?: if (!isEmail) clean else error("User with email $clean has not signed in yet.")
        require(!RealtimeDatabaseManager.isBootstrapAdminUid(targetUid) || active) {
            "Bootstrap Super Admin cannot be revoked."
        }
        val targetEmail = targetSnap?.getString("email") ?: if (isEmail) clean.lowercase() else ""
        val nextRole = if (active) role else "user"

        val batch = db.batch()
        batch.set(
            db.collection("roles").document(targetUid),
            mapOf(
                "userId" to targetUid,
                "email" to targetEmail,
                "role" to nextRole,
                "active" to active,
                "assignedBy" to actorUid,
                "createdAt" to (targetSnap?.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        )
        if (active) {
            batch.set(
                db.collection("admins").document(targetUid),
                mapOf(
                    "uid" to targetUid,
                    "email" to targetEmail,
                    "role" to nextRole,
                    "active" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )
        } else {
            batch.delete(db.collection("admins").document(targetUid))
        }
        if (targetSnap != null) {
            batch.update(
                db.collection("users").document(targetUid),
                mapOf("role" to nextRole, "updatedAt" to FieldValue.serverTimestamp())
            )
        }
        batch.commit().await()

        runCatching {
            val rtdbRef = RealtimeDatabaseManager.adminsRef().child(targetUid)
            if (active) rtdbRef.setValue(true).await() else rtdbRef.removeValue().await()
        }
        targetEmail.ifBlank { targetUid }
    }

    suspend fun adminListUsers(): Result<List<AdminManagedUser>> = runCatching {
        requireUid()
        coroutineScope {
            val usersDef = async { db.collection("users").limit(200).get().await() }
            val rolesDef = async { runCatching { db.collection("roles").get().await() }.getOrNull() }
            val adminsDef = async { runCatching { db.collection("admins").get().await() }.getOrNull() }

            val usersSnap = usersDef.await()
            val rolesSnap = rolesDef.await()
            val adminsSnap = adminsDef.await()

            buildListFromSnaps(usersSnap, rolesSnap, adminsSnap)
        }
    }

    private fun buildListFromSnaps(
        usersSnap: com.google.firebase.firestore.QuerySnapshot,
        rolesSnap: com.google.firebase.firestore.QuerySnapshot?,
        adminsSnap: com.google.firebase.firestore.QuerySnapshot?
    ): List<AdminManagedUser> {

        val roleMap = mutableMapOf<String, String>()
        rolesSnap?.documents?.forEach { doc ->
            if (doc.getBoolean("active") == true) {
                roleMap[doc.id] = doc.getString("role") ?: "admin"
            }
        }
        adminsSnap?.documents?.forEach { doc ->
            if (doc.getBoolean("active") != false) {
                roleMap.putIfAbsent(doc.id, doc.getString("role") ?: "admin")
            }
        }

        val list = usersSnap.documents.map { doc ->
            val uid = doc.id
            val resolvedRole = roleMap[uid]
                ?: if (RealtimeDatabaseManager.isBootstrapAdminUid(uid)) "super_admin" else (doc.getString("role") ?: "user")
            val status = doc.getString("status") ?: doc.getString("accountStatus") ?: "active"
            AdminManagedUser(
                uid = uid,
                email = doc.getString("email").orEmpty(),
                displayName = doc.getString("fullName")?.ifBlank { null }
                    ?: doc.getString("displayName").orEmpty().ifBlank { "Student" },
                photoUrl = doc.getString("photoURL") ?: doc.getString("photoUrl").orEmpty(),
                role = resolvedRole,
                status = status,
                emailVerified = doc.getBoolean("emailVerified") ?: false,
                disabled = status == "suspended",
                createdAtMs = doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L
            )
        }.toMutableList()

        // Ensure current admin / bootstrap admin always appears even if profile wasn't listed
        val knownIds = list.map { it.uid }.toSet()
        auth.currentUser?.let { cur ->
            if (cur.uid !in knownIds) {
                list += AdminManagedUser(
                    uid = cur.uid,
                    email = cur.email.orEmpty(),
                    displayName = cur.displayName ?: "Admin",
                    photoUrl = cur.photoUrl?.toString().orEmpty(),
                    role = if (RealtimeDatabaseManager.isBootstrapAdminUid(cur.uid)) "super_admin" else (roleMap[cur.uid] ?: "admin"),
                    status = "active",
                    emailVerified = cur.isEmailVerified,
                    disabled = false,
                    createdAtMs = System.currentTimeMillis()
                )
            }
        }
        return list.sortedByDescending { it.createdAtMs }
    }

    suspend fun adminSetUserStatus(targetUid: String, banned: Boolean): Result<String> = runCatching {
        requireUid()
        require(!RealtimeDatabaseManager.isBootstrapAdminUid(targetUid)) { "Cannot ban Bootstrap Super Admin" }
        val nextStatus = if (banned) "suspended" else "active"
        db.collection("users").document(targetUid).update(
            mapOf(
                "status" to nextStatus,
                "accountStatus" to nextStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        runCatching {
            RealtimeDatabaseManager.usersRef().child(targetUid)
                .updateChildren(mapOf("status" to nextStatus, "updatedAt" to System.currentTimeMillis()))
                .await()
        }
        nextStatus
    }

    suspend fun adminDeleteUser(targetUid: String): Result<Unit> = runCatching {
        requireUid()
        require(!RealtimeDatabaseManager.isBootstrapAdminUid(targetUid)) { "Cannot delete Bootstrap Super Admin" }
        val batch = db.batch()
        batch.delete(db.collection("users").document(targetUid))
        batch.delete(db.collection("roles").document(targetUid))
        batch.delete(db.collection("admins").document(targetUid))
        batch.commit().await()
        runCatching {
            RealtimeDatabaseManager.usersRef().child(targetUid).removeValue().await()
            RealtimeDatabaseManager.adminsRef().child(targetUid).removeValue().await()
        }
    }

    suspend fun configureFirebaseBackup(connected: Boolean, schedule: String): Result<Unit> = runCatching {
        requireUid()
        val batch = db.batch()
        batch.set(
            db.collection("app_config").document("public_settings"),
            mapOf("backupConnected" to connected, "updatedAt" to FieldValue.serverTimestamp()),
            SetOptions.merge()
        )
        batch.set(
            db.collection("integration_status").document("backup"),
            mapOf(
                "provider" to "backup",
                "status" to if (connected) "connected" else "disconnected",
                "schedule" to schedule,
                "lastMessage" to if (connected) "Connected ($schedule)" else "Disconnected",
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        )
        batch.commit().await()
    }

    suspend fun runFirebaseBackupSync(): Result<String> = runCatching {
        val uid = requireUid()
        val (
            usersCount,
            subjectsCount,
            sheetsCount,
            questionsCount,
            bannersCount,
            pendingDep,
            pendingWd,
            totalBal
        ) = coroutineScope {
            val uDef = async { db.collection("users").get().await().size().toLong() }
            val sDef = async { db.collection("subjects").get().await().size().toLong() }
            val qSheetsDef = async { db.collection("quiz_sheets").get().await().size().toLong() }
            val qDef = async { runCatching { db.collection("questions").get().await().size().toLong() }.getOrDefault(0L) }
            val bDef = async { db.collection("banners").get().await().size().toLong() }
            val depDef = async { db.collection("deposit_requests").whereEqualTo("status", "pending").get().await().size().toLong() }
            val wdDef = async { db.collection("withdrawal_requests").whereEqualTo("status", "pending").get().await().size().toLong() }
            val wDef = async { db.collection("wallet_accounts").get().await() }
            val bal = wDef.await().documents.sumOf { it.getDouble("totalBalance") ?: 0.0 }
            listOf(
                uDef.await(),
                sDef.await(),
                qSheetsDef.await(),
                qDef.await(),
                bDef.await(),
                depDef.await(),
                wdDef.await()
            ) to bal
        }.let { (counts, bal) ->
            BackupCounts(counts[0], counts[1], counts[2], counts[3], counts[4], counts[5], counts[6], bal)
        }

        val ref = db.collection("system_backups").document()
        ref.set(
            mapOf(
                "usersCount" to usersCount,
                "subjectsCount" to subjectsCount,
                "quizSheetsCount" to sheetsCount,
                "questionsCount" to questionsCount,
                "bannersCount" to bannersCount,
                "pendingDepositsCount" to pendingDep,
                "pendingWithdrawalsCount" to pendingWd,
                "totalWalletBalanceBdt" to totalBal,
                "triggeredBy" to (auth.currentUser?.email ?: uid),
                "syncedAtMs" to System.currentTimeMillis(),
                "status" to "completed",
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        ref.id
    }

    private data class BackupCounts(
        val users: Long,
        val subjects: Long,
        val sheets: Long,
        val questions: Long,
        val banners: Long,
        val pendingDep: Long,
        val pendingWd: Long,
        val totalBal: Double
    )

    suspend fun adminUpdatePublicSettings(
        walletEnabled: Boolean,
        sliderEnabled: Boolean,
        leaderboardEnabled: Boolean,
        maintenanceMode: Boolean,
        showWalletShortcut: Boolean
    ): Result<Unit> = runCatching {
        requireUid()
        db.collection("app_config").document("public_settings").set(
            mapOf(
                "walletEnabled" to walletEnabled,
                "sliderEnabled" to sliderEnabled,
                "leaderboardEnabled" to leaderboardEnabled,
                "maintenanceMode" to maintenanceMode,
                "showWalletShortcut" to showWalletShortcut,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
    }

    suspend fun publishInAppNotice(
        titleEn: String,
        titleBn: String,
        bodyEn: String,
        bodyBn: String
    ): Result<Int> = publishOrScheduleNotification(
        titleEn = titleEn,
        titleBn = titleBn,
        bodyEn = bodyEn,
        bodyBn = bodyBn,
        category = "announcements",
        deepLink = "",
        scheduledAtMs = 0L,
        targetAudience = "all",
        targetUserId = ""
    ).map { it.deliveredCount.toInt() }

    private suspend fun resolveTargetUids(targetAudience: String, targetUserInput: String): List<String> {
        if (targetAudience == "user") {
            val clean = targetUserInput.trim()
            require(clean.isNotBlank()) { "Target User UID or Email is required" }
            if (clean.contains("@")) {
                val res = db.collection("users").whereEqualTo("email", clean.lowercase()).limit(1).get().await()
                val doc = res.documents.firstOrNull()
                    ?: db.collection("users").whereEqualTo("email", clean).limit(1).get().await().documents.firstOrNull()
                return listOfNotNull(doc?.id).also {
                    require(it.isNotEmpty()) { "User with email $clean not found" }
                }
            }
            return listOf(clean)
        }
        return db.collection("users").get().await().documents.map { it.id }
    }

    private suspend fun fanOutNotificationToUsers(
        noticeId: String,
        titleEn: String,
        titleBn: String,
        bodyEn: String,
        bodyBn: String,
        category: String,
        deepLink: String,
        targetUids: List<String>,
        targetAudience: String = "all",
        targetUserId: String = "",
        versionMs: Long = System.currentTimeMillis()
    ): Int {
        var delivered = 0
        targetUids.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { uid ->
                val itemRef = db.collection("user_notifications")
                    .document(uid)
                    .collection("items")
                    .document(noticeId)
                val payload = mutableMapOf<String, Any>(
                    "titleEn" to titleEn,
                    "titleBn" to titleBn,
                    "bodyEn" to bodyEn,
                    "bodyBn" to bodyBn,
                    "category" to category,
                    "read" to false,
                    "archived" to false,
                    "versionMs" to versionMs,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (deepLink.isNotBlank()) {
                    payload["deepLink"] = deepLink
                }
                batch.set(itemRef, payload, SetOptions.merge())
                delivered++
            }
            batch.commit().await()
        }
        runCatching {
            RealtimeDatabaseManager.pushEventsRef().child(noticeId).setValue(
                mapOf(
                    "noticeId" to noticeId,
                    "title" to titleEn,
                    "titleBn" to titleBn,
                    "body" to bodyEn,
                    "bodyBn" to bodyBn,
                    "category" to category,
                    "deepLink" to deepLink,
                    "targetAudience" to targetAudience,
                    "targetUserId" to targetUserId,
                    "targetCount" to delivered,
                    "pushedAtMs" to versionMs,
                    "versionMs" to versionMs
                )
            ).await()
        }
        return delivered
    }

    suspend fun publishOrScheduleNotification(
        titleEn: String,
        titleBn: String,
        bodyEn: String,
        bodyBn: String,
        category: String = "announcements",
        deepLink: String = "",
        scheduledAtMs: Long = 0L,
        targetAudience: String = "all",
        targetUserId: String = ""
    ): Result<GlobalAnnouncement> = runCatching {
        val actorUid = requireUid()
        val cleanTitleEn = titleEn.trim().take(140)
        val cleanTitleBn = titleBn.trim().ifBlank { cleanTitleEn }.take(140)
        val cleanBodyEn = bodyEn.trim().take(1000)
        val cleanBodyBn = bodyBn.trim().ifBlank { cleanBodyEn }.take(1000)
        val safeCat = category.trim().ifBlank { "announcements" }
        val safeLink = deepLink.trim()
        val safeAudience = if (targetAudience == "user") "user" else "all"
        val resolvedTargetUids = resolveTargetUids(safeAudience, targetUserId)
        val resolvedSingleTargetUid = if (safeAudience == "user") resolvedTargetUids.firstOrNull().orEmpty() else ""

        val nowMs = System.currentTimeMillis()
        val isScheduledFuture = scheduledAtMs > nowMs + 2_000L
        val status = if (isScheduledFuture) "scheduled" else "sent"

        val noticeRef = db.collection("notifications").document()
        val docData = mutableMapOf<String, Any>(
            "titleEn" to cleanTitleEn,
            "titleBn" to cleanTitleBn,
            "bodyEn" to cleanBodyEn,
            "bodyBn" to cleanBodyBn,
            "category" to safeCat,
            "deepLink" to safeLink,
            "status" to status,
            "targetAudience" to safeAudience,
            "targetUserId" to resolvedSingleTargetUid,
            "scheduledAtMs" to if (isScheduledFuture) scheduledAtMs else 0L,
            "sentAtMs" to if (isScheduledFuture) 0L else nowMs,
            "deliveredCount" to 0L,
            "versionMs" to nowMs,
            "createdBy" to (auth.currentUser?.email ?: actorUid),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        noticeRef.set(docData).await()

        var delivered = 0
        if (!isScheduledFuture) {
            delivered = fanOutNotificationToUsers(
                noticeId = noticeRef.id,
                titleEn = cleanTitleEn,
                titleBn = cleanTitleBn,
                bodyEn = cleanBodyEn,
                bodyBn = cleanBodyBn,
                category = safeCat,
                deepLink = safeLink,
                targetUids = resolvedTargetUids,
                targetAudience = safeAudience,
                targetUserId = resolvedSingleTargetUid,
                versionMs = nowMs
            )
            noticeRef.update(
                mapOf(
                    "deliveredCount" to delivered.toLong(),
                    "sentAtMs" to nowMs,
                    "versionMs" to nowMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        GlobalAnnouncement(
            id = noticeRef.id,
            titleEn = cleanTitleEn,
            titleBn = cleanTitleBn,
            bodyEn = cleanBodyEn,
            bodyBn = cleanBodyBn,
            category = safeCat,
            deepLink = safeLink.ifBlank { null },
            status = status,
            targetAudience = safeAudience,
            targetUserId = resolvedSingleTargetUid,
            scheduledAtMs = if (isScheduledFuture) scheduledAtMs else 0L,
            sentAtMs = if (isScheduledFuture) 0L else nowMs,
            deliveredCount = delivered.toLong(),
            versionMs = nowMs
        )
    }

    suspend fun editNotification(
        notificationId: String,
        titleEn: String,
        titleBn: String,
        bodyEn: String,
        bodyBn: String,
        category: String = "announcements",
        deepLink: String = "",
        scheduledAtMs: Long = 0L,
        forceSendNow: Boolean = false,
        targetAudience: String? = null,
        targetUserId: String? = null,
        resendPush: Boolean = false
    ): Result<GlobalAnnouncement> = runCatching {
        requireUid()
        val ref = db.collection("notifications").document(notificationId)
        val existingSnap = ref.get().await()
        require(existingSnap.exists()) { "Notification not found" }

        val existingStatus = existingSnap.getString("status") ?: "sent"
        val safeAudience = when (targetAudience) {
            "user" -> "user"
            "all" -> "all"
            else -> existingSnap.getString("targetAudience") ?: "all"
        }
        val rawTargetInput = targetUserId ?: existingSnap.getString("targetUserId").orEmpty()
        val resolvedTargetUids = resolveTargetUids(safeAudience, rawTargetInput)
        val resolvedSingleTargetUid = if (safeAudience == "user") resolvedTargetUids.firstOrNull().orEmpty() else ""

        val cleanTitleEn = titleEn.trim().take(140)
        val cleanTitleBn = titleBn.trim().ifBlank { cleanTitleEn }.take(140)
        val cleanBodyEn = bodyEn.trim().take(1000)
        val cleanBodyBn = bodyBn.trim().ifBlank { cleanBodyEn }.take(1000)
        val safeCat = category.trim().ifBlank { "announcements" }
        val safeLink = deepLink.trim()
        val nowMs = System.currentTimeMillis()

        val nextStatus = when {
            forceSendNow || resendPush -> "sent"
            scheduledAtMs > nowMs + 2_000L -> "scheduled"
            existingStatus == "sent" -> "sent"
            else -> "sent"
        }
        val nextScheduledAtMs = if (nextStatus == "scheduled") scheduledAtMs else 0L
        val nextSentAtMs = if (nextStatus == "sent") {
            if (forceSendNow || resendPush) nowMs
            else existingSnap.getLong("sentAtMs")?.takeIf { it > 0L } ?: nowMs
        } else 0L

        ref.update(
            mapOf(
                "titleEn" to cleanTitleEn,
                "titleBn" to cleanTitleBn,
                "bodyEn" to cleanBodyEn,
                "bodyBn" to cleanBodyBn,
                "category" to safeCat,
                "deepLink" to safeLink,
                "targetAudience" to safeAudience,
                "targetUserId" to resolvedSingleTargetUid,
                "status" to nextStatus,
                "scheduledAtMs" to nextScheduledAtMs,
                "sentAtMs" to nextSentAtMs,
                "versionMs" to nowMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        var delivered = (existingSnap.getLong("deliveredCount") ?: 0L).toInt()
        if (nextStatus == "sent") {
            delivered = fanOutNotificationToUsers(
                noticeId = notificationId,
                titleEn = cleanTitleEn,
                titleBn = cleanTitleBn,
                bodyEn = cleanBodyEn,
                bodyBn = cleanBodyBn,
                category = safeCat,
                deepLink = safeLink,
                targetUids = resolvedTargetUids,
                targetAudience = safeAudience,
                targetUserId = resolvedSingleTargetUid,
                versionMs = nowMs
            )
            ref.update("deliveredCount", delivered.toLong()).await()
        }

        GlobalAnnouncement(
            id = notificationId,
            titleEn = cleanTitleEn,
            titleBn = cleanTitleBn,
            bodyEn = cleanBodyEn,
            bodyBn = cleanBodyBn,
            category = safeCat,
            deepLink = safeLink.ifBlank { null },
            status = nextStatus,
            targetAudience = safeAudience,
            targetUserId = resolvedSingleTargetUid,
            scheduledAtMs = nextScheduledAtMs,
            sentAtMs = nextSentAtMs,
            deliveredCount = delivered.toLong(),
            versionMs = nowMs
        )
    }

    suspend fun deleteNotification(notificationId: String): Result<Unit> = runCatching {
        requireUid()
        val ref = db.collection("notifications").document(notificationId)
        val snap = ref.get().await()
        val safeAudience = snap.getString("targetAudience") ?: "all"
        val targetUid = snap.getString("targetUserId").orEmpty()

        val uids = if (safeAudience == "user" && targetUid.isNotBlank()) {
            listOf(targetUid)
        } else {
            db.collection("users").get().await().documents.map { it.id }
        }
        uids.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { uid ->
                val itemRef = db.collection("user_notifications")
                    .document(uid)
                    .collection("items")
                    .document(notificationId)
                batch.delete(itemRef)
            }
            runCatching { batch.commit().await() }
        }
        ref.delete().await()
        runCatching { RealtimeDatabaseManager.pushEventsRef().child(notificationId).removeValue().await() }
        Unit
    }

    suspend fun dispatchDueScheduledNotifications(): Result<List<GlobalAnnouncement>> = runCatching {
        requireUid()
        val nowMs = System.currentTimeMillis()
        val scheduledSnap = db.collection("notifications")
            .whereEqualTo("status", "scheduled")
            .get()
            .await()

        val dueDocs = scheduledSnap.documents.filter { doc ->
            val schedMs = doc.getLong("scheduledAtMs") ?: 0L
            schedMs in 1L..nowMs
        }
        val dispatched = mutableListOf<GlobalAnnouncement>()
        dueDocs.forEach { doc ->
            val notice = doc.toObject(GlobalAnnouncement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return@forEach
            val targetUids = runCatching {
                resolveTargetUids(notice.targetAudience, notice.targetUserId.orEmpty())
            }.getOrDefault(emptyList())
            val delivered = if (targetUids.isNotEmpty()) {
                fanOutNotificationToUsers(
                    noticeId = doc.id,
                    titleEn = notice.titleEn,
                    titleBn = notice.titleBn,
                    bodyEn = notice.bodyEn,
                    bodyBn = notice.bodyBn,
                    category = notice.category,
                    deepLink = notice.deepLink.orEmpty(),
                    targetUids = targetUids,
                    targetAudience = notice.targetAudience,
                    targetUserId = notice.targetUserId.orEmpty(),
                    versionMs = nowMs
                )
            } else {
                0
            }
            doc.reference.update(
                mapOf(
                    "status" to "sent",
                    "sentAtMs" to nowMs,
                    "versionMs" to nowMs,
                    "deliveredCount" to delivered.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            dispatched += notice.copy(
                id = doc.id,
                status = "sent",
                sentAtMs = nowMs,
                versionMs = nowMs,
                deliveredCount = delivered.toLong()
            )
        }
        dispatched
    }

    suspend fun savePushConfig(
        webPushVapidKey: String,
        pushEnabled: Boolean,
        autoDispatchScheduled: Boolean
    ): Result<Unit> = runCatching {
        requireUid()
        val cleanKey = webPushVapidKey.trim()
        require(cleanKey.length >= 20) { "Invalid Web Push VAPID certificate key" }
        db.collection("app_config").document("push_settings").set(
            mapOf(
                "webPushVapidKey" to cleanKey,
                "pushEnabled" to pushEnabled,
                "autoDispatchScheduled" to autoDispatchScheduled,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
    }

    suspend fun saveBrandingConfig(
        branding: com.example.data.model.BrandingConfig
    ): Result<Unit> = runCatching {
        requireUid()
        db.collection("app_config").document("branding").set(
            mapOf(
                "brandName" to branding.brandName.trim().take(120),
                "appDisplayName" to branding.appDisplayName.trim().take(120),
                "logoUrl" to branding.logoUrl.trim().take(1000),
                "ownerName" to branding.ownerName.trim().take(120),
                "organizationName" to branding.organizationName.trim().take(160),
                "address" to branding.address.trim().take(240),
                "contactPhone" to branding.contactPhone.trim().take(40),
                "contactEmail" to branding.contactEmail.trim().take(160),
                "websiteUrl" to branding.websiteUrl.trim().take(400),
                "supportUrl" to branding.supportUrl.trim().take(400),
                "termsUrl" to branding.termsUrl.trim().take(400),
                "privacyUrl" to branding.privacyUrl.trim().take(400),
                "reportHeader" to branding.reportHeader.trim().take(240),
                "reportFooter" to branding.reportFooter.trim().take(240),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
    }

    suspend fun saveFeatureFlagsConfig(
        flags: com.example.data.model.FeatureFlagsConfig
    ): Result<Unit> = runCatching {
        requireUid()
        val batch = db.batch()
        batch.set(
            db.collection("app_config").document("feature_flags"),
            mapOf(
                "maintenanceMode" to flags.maintenanceMode,
                "maintenanceMessageEn" to flags.maintenanceMessageEn.trim().take(400),
                "maintenanceMessageBn" to flags.maintenanceMessageBn.trim().take(400),
                "slidersEnabled" to flags.slidersEnabled,
                "aiEnabled" to flags.aiEnabled,
                "leaderboardEnabled" to flags.leaderboardEnabled,
                "rewardsEnabled" to flags.rewardsEnabled,
                "walletEnabled" to flags.walletEnabled,
                "savedQuestionsEnabled" to flags.savedQuestionsEnabled,
                "achievementsEnabled" to flags.achievementsEnabled,
                "manualPaymentEnabled" to flags.manualPaymentEnabled,
                "autoPaymentEnabled" to flags.autoPaymentEnabled,
                "screenProtectionDefault" to flags.screenProtectionDefault,
                "watermarkDefault" to flags.watermarkDefault,
                "reportDownloadDefault" to flags.reportDownloadDefault,
                "requirePhoneOnRegister" to flags.requirePhoneOnRegister,
                "defaultLanguage" to if (flags.defaultLanguage == "bn") "bn" else "en",
                "minVersionCode" to flags.minVersionCode.coerceAtLeast(1L),
                "latestVersionCode" to flags.latestVersionCode.coerceAtLeast(1L),
                "forceUpdate" to flags.forceUpdate,
                "updateMessageEn" to flags.updateMessageEn.trim().take(400),
                "updateMessageBn" to flags.updateMessageBn.trim().take(400),
                "updateUrl" to flags.updateUrl.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        )
        batch.set(
            db.collection("app_config").document("public_settings"),
            mapOf(
                "maintenanceMode" to flags.maintenanceMode,
                "sliderEnabled" to flags.slidersEnabled,
                "leaderboardEnabled" to flags.leaderboardEnabled,
                "rewardsEnabled" to flags.rewardsEnabled,
                "walletEnabled" to flags.walletEnabled,
                "requirePhoneOnRegister" to flags.requirePhoneOnRegister,
                "defaultLanguage" to if (flags.defaultLanguage == "bn") "bn" else "en",
                "minVersionCode" to flags.minVersionCode.coerceAtLeast(1L),
                "latestVersionCode" to flags.latestVersionCode.coerceAtLeast(1L),
                "forceUpdate" to flags.forceUpdate,
                "updateMessageEn" to flags.updateMessageEn.trim().take(400),
                "updateMessageBn" to flags.updateMessageBn.trim().take(400),
                "updateUrl" to flags.updateUrl.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        )
        batch.set(
            db.collection("app_config").document("wallet_settings"),
            mapOf(
                "walletEnabled" to flags.walletEnabled,
                "manualPaymentEnabled" to flags.manualPaymentEnabled,
                "autoPaymentEnabled" to flags.autoPaymentEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        )
        batch.commit().await()
    }

    suspend fun moderateLeaderboardResult(
        resultId: String,
        suspended: Boolean,
        reason: String
    ): Result<Unit> = runCatching {
        requireUid()
        db.collection("quiz_results").document(resultId).update(
            mapOf(
                "leaderboardSuspended" to suspended,
                "moderationReason" to reason.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }
}
