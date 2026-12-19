package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val ADMIN_EMAIL = "radhajio369@gmail.com"
const val REFERRAL_BONUS_RATE = 0.003 // 0.3%

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val mobile: String = "",
    val email: String = "",
    val onboardingStatus: String = "PENDING", // PENDING, APPROVED, REJECTED
    val accountStatus: String = "ACTIVE", // ACTIVE, SUSPENDED
    val referralCode: String = "",
    val referredByUid: String = "",
    val referredByCode: String = "",
    val inrBalance: Double = 0.0,
    val usdtBalance: Double = 0.0,
    val bankAccountNumber: String = "",
    val bankIfsc: String = "",
    val bankAccountName: String = "",
    val bankName: String = "",
    val upiId: String = "",
    val kycStatus: String = "NOT_SUBMITTED", // NOT_SUBMITTED, PENDING, MODIFY_REQUIRED, VERIFIED, REJECTED
    val kycRemark: String = "",
    val aadhaarNumber: String = "",
    val panNumber: String = "",
    val aadhaarFrontB64: String = "",
    val aadhaarBackB64: String = "",
    val panCardB64: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BankChangeRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val newAccountNumber: String = "",
    val newIfsc: String = "",
    val newAccountName: String = "",
    val newBankName: String = "",
    val newUpiId: String = "",
    val reason: String = "",
    val status: String = "PENDING", // PENDING, APPROVED, REJECTED
    val adminRemark: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LedgerTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val type: String = "BUY_USDT", // BUY_USDT, SELL_USDT, WITHDRAWAL, REFERRAL_BONUS
    val mode: String = "UPI", // UPI, BANK, USDT, SYSTEM
    val inrAmount: Double = 0.0,
    val usdtAmount: Double = 0.0,
    val exchangeRate: Double = 0.0,
    val status: String = "PENDING", // PENDING, APPROVED, REJECTED
    val referenceNo: String = "",
    val txHash: String = "",
    val receiptB64: String = "",
    val payoutUtr: String = "",
    val payoutTimestampText: String = "",
    val adminRemark: String = "",
    val statementVerified: Boolean = false,
    val referredFromUid: String = "",
    val dateKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReferralRecord(
    @DocumentId val id: String = "",
    val referrerUid: String = "",
    val referrerCode: String = "",
    val referredUid: String = "",
    val referredName: String = "",
    val sourceTxId: String = "",
    val depositInrAmount: Double = 0.0,
    val bonusInrAmount: Double = 0.0,
    val dateKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformPaymentConfig(
    @DocumentId val id: String = "",
    val companyBankName: String = "IndiVault Settlement Bank",
    val companyAccountName: String = "IndiVault Fintech Pvt Ltd",
    val companyAccountNumber: String = "000000000000",
    val companyIfsc: String = "HDFC0000001",
    val companyUpiId: String = "indivault@upi",
    val usdtAddress: String = "Not configured by Admin yet",
    val usdtNetwork: String = "TRC20",
    val usdtQrB64: String = "",
    val usdtBuyRate: Double = 91.50,
    val usdtSellRate: Double = 89.20,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FinancialProduct(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = "SAVINGS_ACCOUNT", // SAVINGS_ACCOUNT, PERSONAL_LOAN, HEALTH_INSURANCE, CREDIT_CARD
    val providerName: String = "",
    val highlightText: String = "",
    val description: String = "",
    val interestOrBenefit: String = "",
    val active: Boolean = true,
    val applyUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProductApplication(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userMobile: String = "",
    val productId: String = "",
    val productTitle: String = "",
    val category: String = "SAVINGS_ACCOUNT",
    val status: String = "SUBMITTED", // SUBMITTED, CONTACTED, CLOSED
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PasswordResetRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val email: String = "",
    val status: String = "REQUESTED", // REQUESTED, LINK_SENT, COMPLETED
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportChat(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val topic: String = "GENERAL", // KYC, DEPOSIT, WITHDRAWAL, GENERAL
    val status: String = "OPEN", // OPEN, RESOLVED
    val lastMessage: String = "",
    val lastSenderRole: String = "CUSTOMER", // CUSTOMER, ADMIN
    val unreadForAdmin: Long = 0L,
    val unreadForCustomer: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderRole: String = "CUSTOMER", // CUSTOMER, ADMIN
    val text: String = "",
    val topic: String = "GENERAL",
    @ServerTimestamp val createdAt: Timestamp? = null
)

val PRODUCT_CATEGORIES = listOf(
    "SAVINGS_ACCOUNT" to "Savings Account",
    "PERSONAL_LOAN" to "Personal Loan",
    "HEALTH_INSURANCE" to "Health Insurance",
    "CREDIT_CARD" to "Credit Card"
)

val SUPPORT_TOPICS = listOf("KYC", "DEPOSIT", "WITHDRAWAL", "GENERAL")

fun productCategoryLabel(code: String): String =
    PRODUCT_CATEGORIES.firstOrNull { it.first == code }?.second ?: code
