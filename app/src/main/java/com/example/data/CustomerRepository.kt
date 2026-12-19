package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class CustomerRepository(private val db: FirebaseFirestore) {
    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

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

    fun observeProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .guardErrors(OperationType.GET, path, uid)
        )
    }

    fun observePaymentConfig(): Flow<PlatformPaymentConfig> = flow {
        val uid = requireUserId()
        val path = "platform_config/payment"
        emitAll(
            db.collection("platform_config").document("payment")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(PlatformPaymentConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: PlatformPaymentConfig()
                    } else PlatformPaymentConfig()
                }
                .guardErrors(OperationType.GET, path, uid)
        )
    }

    fun observeMyTransactions(): Flow<List<LedgerTransaction>> = flow {
        val uid = requireUserId()
        val path = "transactions"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LedgerTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .guardErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeMyBankRequests(): Flow<List<BankChangeRequest>> = flow {
        val uid = requireUserId()
        val path = "bank_change_requests"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(BankChangeRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .guardErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeMyReferrals(): Flow<List<ReferralRecord>> = flow {
        val uid = requireUserId()
        val path = "referrals"
        emitAll(
            db.collection(path)
                .whereEqualTo("referrerUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .guardErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeProducts(): Flow<List<FinancialProduct>> = flow {
        val uid = requireUserId()
        val path = "products"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FinancialProduct::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.active }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .guardErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeMyProductApplications(): Flow<List<ProductApplication>> = flow {
        val uid = requireUserId()
        val path = "product_applications"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ProductApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .guardErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeMyPasswordResets(): Flow<List<PasswordResetRequest>> = flow {
        val uid = requireUserId()
        val path = "password_reset_requests"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PasswordResetRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .guardErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeMySupportChat(): Flow<SupportChat?> = flow {
        val uid = requireUserId()
        val path = "support_chats/$uid"
        emitAll(
            db.collection("support_chats").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(SupportChat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .guardErrors(OperationType.GET, path, uid)
        )
    }

    fun observeChatMessages(chatUserId: String): Flow<List<SupportMessage>> = flow {
        val uid = requireUserId()
        val path = "support_chats/$chatUserId/messages"
        emitAll(
            db.collection("support_chats").document(chatUserId).collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SupportMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .guardErrors(OperationType.LIST, path, uid)
        )
    }

    suspend fun createCustomerProfile(
        name: String,
        mobile: String,
        email: String,
        referredByCodeInput: String
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            val cleanMobile = mobile.trim()
            val cleanEmail = email.trim()
            require(cleanName.length in 2..100) { "Enter your full name (2–100 characters)." }
            require(cleanMobile.length in 6..20) { "Enter a valid mobile number." }
            require(cleanEmail.contains("@") && cleanEmail.length in 5..120) { "Enter a valid email address." }

            var resolvedReferrerUid = ""
            val cleanRefCode = referredByCodeInput.trim().uppercase(Locale.US)
            if (cleanRefCode.isNotEmpty()) {
                val refSnap = db.collection("referral_codes").document(cleanRefCode).get().await()
                if (refSnap.exists()) {
                    val ownerUid = refSnap.getString("ownerUid") ?: ""
                    if (ownerUid != uid) resolvedReferrerUid = ownerUid
                }
            }

            val myCode = generateReferralCode(cleanName, uid)
            path = "users/$uid"
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "mobile" to cleanMobile,
                "email" to cleanEmail,
                "onboardingStatus" to "PENDING",
                "accountStatus" to "ACTIVE",
                "referralCode" to myCode,
                "referredByUid" to resolvedReferrerUid,
                "referredByCode" to if (resolvedReferrerUid.isNotEmpty()) cleanRefCode else "",
                "inrBalance" to 0.0,
                "usdtBalance" to 0.0,
                "bankAccountNumber" to "",
                "bankIfsc" to "",
                "bankAccountName" to "",
                "bankName" to "",
                "upiId" to "",
                "kycStatus" to "NOT_SUBMITTED",
                "kycRemark" to "",
                "aadhaarNumber" to "",
                "panNumber" to "",
                "aadhaarFrontB64" to "",
                "aadhaarBackB64" to "",
                "panCardB64" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).set(payload).await()

            // Register zero-PII referral code lookup
            try {
                db.collection("referral_codes").document(myCode).set(
                    mapOf(
                        "ownerUid" to uid,
                        "ownerName" to cleanName,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (_: Exception) {
                // Non-fatal if code already exists
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(name: String, mobile: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "name" to name.trim(),
                    "mobile" to mobile.trim(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitKyc(
        aadhaarNumber: String,
        panNumber: String,
        frontB64: String,
        backB64: String,
        panB64: String
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            require(aadhaarNumber.trim().length in 10..20) { "Enter a valid 12-digit Aadhaar number." }
            require(panNumber.trim().length in 8..15) { "Enter a valid 10-character PAN number." }
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "kycStatus" to "PENDING",
                    "aadhaarNumber" to aadhaarNumber.trim(),
                    "panNumber" to panNumber.trim().uppercase(Locale.US),
                    "aadhaarFrontB64" to frontB64,
                    "aadhaarBackB64" to backB64,
                    "panCardB64" to panB64,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveBankDetails(
        accountNumber: String,
        ifsc: String,
        accountName: String,
        bankName: String,
        upiId: String
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "bankAccountNumber" to accountNumber.trim(),
                    "bankIfsc" to ifsc.trim().uppercase(Locale.US),
                    "bankAccountName" to accountName.trim(),
                    "bankName" to bankName.trim(),
                    "upiId" to upiId.trim(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun requestBankChange(
        userName: String,
        newAccountNumber: String,
        newIfsc: String,
        newAccountName: String,
        newBankName: String,
        newUpiId: String,
        reason: String
    ): Result<Unit> {
        val path = "bank_change_requests"
        return try {
            val uid = requireUserId()
            require(reason.trim().isNotEmpty()) { "Please enter a reason for the change request." }
            db.collection(path).document().set(
                mapOf(
                    "userId" to uid,
                    "userName" to userName.ifBlank { "Customer" },
                    "newAccountNumber" to newAccountNumber.trim(),
                    "newIfsc" to newIfsc.trim().uppercase(Locale.US),
                    "newAccountName" to newAccountName.trim(),
                    "newBankName" to newBankName.trim(),
                    "newUpiId" to newUpiId.trim(),
                    "reason" to reason.trim().take(500),
                    "status" to "PENDING",
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitTransaction(
        profile: UserProfile,
        type: String,
        mode: String,
        inrAmount: Double,
        usdtAmount: Double,
        exchangeRate: Double,
        referenceNo: String,
        txHash: String,
        receiptB64: String
    ): Result<Unit> {
        val path = "transactions"
        return try {
            val uid = requireUserId()
            require(inrAmount >= 0 && usdtAmount >= 0) { "Amount must be positive." }
            val payload = mapOf(
                "userId" to uid,
                "userName" to profile.name.ifBlank { "Customer" },
                "userEmail" to profile.email,
                "type" to type,
                "mode" to mode,
                "inrAmount" to inrAmount,
                "usdtAmount" to usdtAmount,
                "exchangeRate" to exchangeRate,
                "status" to "PENDING",
                "referenceNo" to referenceNo.trim(),
                "txHash" to txHash.trim(),
                "receiptB64" to receiptB64,
                "payoutUtr" to "",
                "payoutTimestampText" to "",
                "adminRemark" to "",
                "statementVerified" to false,
                "referredFromUid" to profile.referredByUid,
                "dateKey" to todayDateKey(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(path).document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun applyForProduct(profile: UserProfile, product: FinancialProduct): Result<Unit> {
        val path = "product_applications"
        return try {
            val uid = requireUserId()
            db.collection(path).document().set(
                mapOf(
                    "userId" to uid,
                    "userName" to profile.name.ifBlank { "Customer" },
                    "userMobile" to profile.mobile.ifBlank { "0000000000" },
                    "productId" to product.id,
                    "productTitle" to product.title,
                    "category" to product.category,
                    "status" to "SUBMITTED",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun requestPasswordReset(profile: UserProfile, emailOverride: String): Result<Unit> {
        val path = "password_reset_requests"
        return try {
            val uid = requireUserId()
            val email = emailOverride.trim().ifBlank { profile.email }
            require(email.contains("@")) { "Enter a valid email address." }
            db.collection(path).document().set(
                mapOf(
                    "userId" to uid,
                    "userName" to profile.name.ifBlank { "Customer" },
                    "email" to email,
                    "status" to "REQUESTED",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendCustomerChatMessage(
        profile: UserProfile,
        topic: String,
        text: String,
        existingChat: SupportChat?
    ): Result<Unit> {
        var path = "support_chats"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim()
            require(cleanText.isNotEmpty() && cleanText.length <= 1500) { "Message cannot be empty." }
            val safeTopic = if (topic in SUPPORT_TOPICS) topic else "GENERAL"
            val chatRef = db.collection("support_chats").document(uid)
            val msgRef = chatRef.collection("messages").document()
            path = chatRef.path

            val batch = db.batch()
            if (existingChat == null) {
                batch.set(
                    chatRef,
                    mapOf(
                        "userId" to uid,
                        "userName" to profile.name.ifBlank { "Customer" },
                        "userEmail" to profile.email,
                        "topic" to safeTopic,
                        "status" to "OPEN",
                        "lastMessage" to cleanText.take(1000),
                        "lastSenderRole" to "CUSTOMER",
                        "unreadForAdmin" to 1L,
                        "unreadForCustomer" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    chatRef,
                    mapOf(
                        "topic" to safeTopic,
                        "status" to "OPEN",
                        "lastMessage" to cleanText.take(1000),
                        "lastSenderRole" to "CUSTOMER",
                        "unreadForAdmin" to (existingChat.unreadForAdmin + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(
                msgRef,
                mapOf(
                    "userId" to uid,
                    "senderUid" to uid,
                    "senderName" to profile.name.ifBlank { "Customer" },
                    "senderRole" to "CUSTOMER",
                    "text" to cleanText,
                    "topic" to safeTopic,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun markCustomerChatRead(): Result<Unit> {
        var path = "support_chats"
        return try {
            val uid = requireUserId()
            path = "support_chats/$uid"
            db.collection("support_chats").document(uid).update(
                mapOf(
                    "unreadForCustomer" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(Unit)
        }
    }
}
