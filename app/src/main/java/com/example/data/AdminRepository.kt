package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.round

class AdminRepository(private val db: FirebaseFirestore) {
    private val auth = Firebase.auth

    private fun requireAdminUid(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Admin must be signed in.")

    private fun <T> Flow<T>.guardErrors(op: OperationType, path: String, uid: String): Flow<T> =
        catch { error ->
            val fsError = unwrapFirestoreError(error)
            if (fsError == null && error is CancellationException) throw error
            val ex = fsError ?: (error as? Exception)
            if (ex != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(ex, op, path)
            }
            throw error
        }

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        val uid = requireAdminUid()
        emitAll(
            db.collection("users").snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .guardErrors(OperationType.LIST, "users", uid)
        )
    }

    fun observeAllTransactions(): Flow<List<LedgerTransaction>> = flow {
        val uid = requireAdminUid()
        emitAll(
            db.collection("transactions").snapshots()
                .map { snap ->
                    snap.toObjects(LedgerTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .guardErrors(OperationType.LIST, "transactions", uid)
        )
    }

    fun observeAllBankRequests(): Flow<List<BankChangeRequest>> = flow {
        val uid = requireAdminUid()
        emitAll(
            db.collection("bank_change_requests").snapshots()
                .map { snap ->
                    snap.toObjects(BankChangeRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .guardErrors(OperationType.LIST, "bank_change_requests", uid)
        )
    }

    fun observeAllReferrals(): Flow<List<ReferralRecord>> = flow {
        val uid = requireAdminUid()
        emitAll(
            db.collection("referrals").snapshots()
                .map { snap ->
                    snap.toObjects(ReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .guardErrors(OperationType.LIST, "referrals", uid)
        )
    }

    fun observeAllProducts(): Flow<List<FinancialProduct>> = flow {
        val uid = requireAdminUid()
        emitAll(
            db.collection("products").snapshots()
                .map { snap ->
                    snap.toObjects(FinancialProduct::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .guardErrors(OperationType.LIST, "products", uid)
        )
    }

    fun observeAllPasswordResets(): Flow<List<PasswordResetRequest>> = flow {
        val uid = requireAdminUid()
        emitAll(
            db.collection("password_reset_requests").snapshots()
                .map { snap ->
                    snap.toObjects(PasswordResetRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .guardErrors(OperationType.LIST, "password_reset_requests", uid)
        )
    }

    fun observeAllSupportChats(): Flow<List<SupportChat>> = flow {
        val uid = requireAdminUid()
        emitAll(
            db.collection("support_chats").snapshots()
                .map { snap ->
                    snap.toObjects(SupportChat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .guardErrors(OperationType.LIST, "support_chats", uid)
        )
    }

    suspend fun updateOnboardingStatus(userId: String, status: String): Result<Unit> =
        runAdminWrite(OperationType.UPDATE, "users/$userId") {
            db.collection("users").document(userId).update(
                mapOf("onboardingStatus" to status, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun updateKycStatus(userId: String, status: String, remark: String): Result<Unit> =
        runAdminWrite(OperationType.UPDATE, "users/$userId") {
            db.collection("users").document(userId).update(
                mapOf(
                    "kycStatus" to status,
                    "kycRemark" to remark.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun resolveBankChangeRequest(
        req: BankChangeRequest,
        approve: Boolean,
        remark: String
    ): Result<Unit> = runAdminWrite(OperationType.WRITE, "bank_change_requests/${req.id}") {
        val batch = db.batch()
        batch.update(
            db.collection("bank_change_requests").document(req.id),
            mapOf(
                "status" to if (approve) "APPROVED" else "REJECTED",
                "adminRemark" to remark.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        if (approve) {
            batch.update(
                db.collection("users").document(req.userId),
                mapOf(
                    "bankAccountNumber" to req.newAccountNumber,
                    "bankIfsc" to req.newIfsc,
                    "bankAccountName" to req.newAccountName,
                    "bankName" to req.newBankName,
                    "upiId" to req.newUpiId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
    }

    /**
     * Approves or rejects BUY_USDT / SELL_USDT transactions.
     * On approved deposit, credits customer balance AND automatically pays 0.3% bonus to referrer!
     */
    suspend fun reviewDepositTransaction(
        tx: LedgerTransaction,
        approve: Boolean,
        remark: String
    ): Result<Unit> = runAdminWrite(OperationType.WRITE, "transactions/${tx.id}") {
        if (!approve) {
            db.collection("transactions").document(tx.id).update(
                mapOf(
                    "status" to "REJECTED",
                    "adminRemark" to remark.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            return@runAdminWrite
        }

        val userRef = db.collection("users").document(tx.userId)
        val userSnap = userRef.get().await()
        val currentInr = (userSnap.get("inrBalance") as? Number)?.toDouble() ?: 0.0
        val currentUsdt = (userSnap.get("usdtBalance") as? Number)?.toDouble() ?: 0.0
        val referredByUid = userSnap.getString("referredByUid") ?: ""
        val referredByCode = userSnap.getString("referredByCode") ?: ""

        val batch = db.batch()
        batch.update(
            db.collection("transactions").document(tx.id),
            mapOf(
                "status" to "APPROVED",
                "adminRemark" to remark.trim().take(500),
                "statementVerified" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        if (tx.type == "BUY_USDT") {
            batch.update(
                userRef,
                mapOf(
                    "usdtBalance" to round((currentUsdt + tx.usdtAmount) * 100.0) / 100.0,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        } else if (tx.type == "SELL_USDT") {
            batch.update(
                userRef,
                mapOf(
                    "inrBalance" to round((currentInr + tx.inrAmount) * 100.0) / 100.0,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

        // Automatic 0.3% Referral Bonus on successful deposit
        if (referredByUid.isNotBlank() && referredByUid != tx.userId && tx.inrAmount > 0) {
            val bonusInr = round(tx.inrAmount * REFERRAL_BONUS_RATE * 100.0) / 100.0
            if (bonusInr > 0) {
                val refUserRef = db.collection("users").document(referredByUid)
                val refUserSnap = refUserRef.get().await()
                if (refUserSnap.exists()) {
                    val refBal = (refUserSnap.get("inrBalance") as? Number)?.toDouble() ?: 0.0
                    val refName = refUserSnap.getString("name") ?: "Referrer"
                    val refEmail = refUserSnap.getString("email") ?: "referrer@indivault"
                    batch.update(
                        refUserRef,
                        mapOf(
                            "inrBalance" to round((refBal + bonusInr) * 100.0) / 100.0,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    batch.set(
                        db.collection("referrals").document(),
                        mapOf(
                            "referrerUid" to referredByUid,
                            "referrerCode" to referredByCode,
                            "referredUid" to tx.userId,
                            "referredName" to tx.userName,
                            "sourceTxId" to tx.id,
                            "depositInrAmount" to tx.inrAmount,
                            "bonusInrAmount" to bonusInr,
                            "dateKey" to todayDateKey(),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    batch.set(
                        db.collection("transactions").document(),
                        mapOf(
                            "userId" to referredByUid,
                            "userName" to refName,
                            "userEmail" to refEmail,
                            "type" to "REFERRAL_BONUS",
                            "mode" to "SYSTEM",
                            "inrAmount" to bonusInr,
                            "usdtAmount" to 0.0,
                            "exchangeRate" to 0.0,
                            "status" to "APPROVED",
                            "referenceNo" to "REF-0.3%-${tx.id.take(6)}",
                            "txHash" to "",
                            "receiptB64" to "",
                            "payoutUtr" to "",
                            "payoutTimestampText" to "",
                            "adminRemark" to "0.3% bonus from ${tx.userName}'s deposit",
                            "statementVerified" to true,
                            "referredFromUid" to tx.userId,
                            "dateKey" to todayDateKey(),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
        }
        batch.commit().await()
    }

    suspend fun reviewWithdrawal(
        tx: LedgerTransaction,
        approve: Boolean,
        utr: String,
        payoutDateTime: String,
        remark: String
    ): Result<Unit> = runAdminWrite(OperationType.WRITE, "transactions/${tx.id}") {
        val batch = db.batch()
        if (approve) {
            val userRef = db.collection("users").document(tx.userId)
            val userSnap = userRef.get().await()
            val curInr = (userSnap.get("inrBalance") as? Number)?.toDouble() ?: 0.0
            val newBal = maxOf(0.0, round((curInr - tx.inrAmount) * 100.0) / 100.0)
            batch.update(
                userRef,
                mapOf("inrBalance" to newBal, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.update(
                db.collection("transactions").document(tx.id),
                mapOf(
                    "status" to "APPROVED",
                    "payoutUtr" to utr.trim().take(120),
                    "payoutTimestampText" to payoutDateTime.trim().take(80),
                    "adminRemark" to remark.trim().take(500),
                    "statementVerified" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        } else {
            batch.update(
                db.collection("transactions").document(tx.id),
                mapOf(
                    "status" to "REJECTED",
                    "adminRemark" to remark.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
    }

    suspend fun toggleStatementVerified(txId: String, verified: Boolean): Result<Unit> =
        runAdminWrite(OperationType.UPDATE, "transactions/$txId") {
            db.collection("transactions").document(txId).update(
                mapOf(
                    "statementVerified" to verified,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun savePlatformConfig(config: PlatformPaymentConfig): Result<Unit> =
        runAdminWrite(OperationType.WRITE, "platform_config/payment") {
            db.collection("platform_config").document("payment").set(
                mapOf(
                    "companyBankName" to config.companyBankName.trim(),
                    "companyAccountName" to config.companyAccountName.trim(),
                    "companyAccountNumber" to config.companyAccountNumber.trim(),
                    "companyIfsc" to config.companyIfsc.trim().uppercase(),
                    "companyUpiId" to config.companyUpiId.trim(),
                    "usdtAddress" to config.usdtAddress.trim(),
                    "usdtNetwork" to config.usdtNetwork.trim(),
                    "usdtQrB64" to config.usdtQrB64,
                    "usdtBuyRate" to config.usdtBuyRate,
                    "usdtSellRate" to config.usdtSellRate,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun saveProduct(product: FinancialProduct): Result<Unit> =
        runAdminWrite(OperationType.WRITE, "products") {
            val isNew = product.id.isBlank()
            val ref = if (isNew) db.collection("products").document() else db.collection("products").document(product.id)
            if (isNew) {
                ref.set(
                    mapOf(
                        "title" to product.title.trim(),
                        "category" to product.category,
                        "providerName" to product.providerName.trim(),
                        "highlightText" to product.highlightText.trim(),
                        "description" to product.description.trim(),
                        "interestOrBenefit" to product.interestOrBenefit.trim(),
                        "active" to product.active,
                        "applyUrl" to product.applyUrl.trim(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "title" to product.title.trim(),
                        "category" to product.category,
                        "providerName" to product.providerName.trim(),
                        "highlightText" to product.highlightText.trim(),
                        "description" to product.description.trim(),
                        "interestOrBenefit" to product.interestOrBenefit.trim(),
                        "active" to product.active,
                        "applyUrl" to product.applyUrl.trim(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

    suspend fun deleteProduct(productId: String): Result<Unit> =
        runAdminWrite(OperationType.DELETE, "products/$productId") {
            db.collection("products").document(productId).delete().await()
        }

    suspend fun sendPasswordResetLink(reqId: String, note: String): Result<Unit> =
        runAdminWrite(OperationType.UPDATE, "password_reset_requests/$reqId") {
            db.collection("password_reset_requests").document(reqId).update(
                mapOf(
                    "status" to "LINK_SENT",
                    "adminNote" to note.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun sendAdminChatReply(
        chat: SupportChat,
        text: String
    ): Result<Unit> = runAdminWrite(OperationType.WRITE, "support_chats/${chat.userId}") {
        val uid = requireAdminUid()
        val cleanText = text.trim()
        require(cleanText.isNotEmpty()) { "Reply cannot be empty." }
        val chatRef = db.collection("support_chats").document(chat.userId)
        val msgRef = chatRef.collection("messages").document()
        val batch = db.batch()
        batch.update(
            chatRef,
            mapOf(
                "lastMessage" to cleanText.take(1000),
                "lastSenderRole" to "ADMIN",
                "unreadForAdmin" to 0L,
                "unreadForCustomer" to (chat.unreadForCustomer + 1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            msgRef,
            mapOf(
                "userId" to chat.userId,
                "senderUid" to uid,
                "senderName" to "IndiVault Support",
                "senderRole" to "ADMIN",
                "text" to cleanText,
                "topic" to chat.topic,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
    }

    suspend fun updateChatStatus(chatUserId: String, status: String): Result<Unit> =
        runAdminWrite(OperationType.UPDATE, "support_chats/$chatUserId") {
            db.collection("support_chats").document(chatUserId).update(
                mapOf(
                    "status" to status,
                    "unreadForAdmin" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    private suspend fun runAdminWrite(
        op: OperationType,
        path: String,
        block: suspend () -> Unit
    ): Result<Unit> = try {
        requireAdminUid()
        block()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }
}
