package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class PortalViewModel(
    val currentUserId: String,
    val authEmail: String,
    val authDisplayName: String,
    val isAdminUser: Boolean,
    private val customerRepo: CustomerRepository,
    private val adminRepo: AdminRepository
) : ViewModel() {

    private fun <T> Flow<T>.toUiStateFlow(initial: UiState<T> = UiState.Loading): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = unwrapFirestoreError(error)
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                emit(UiState.Error(root.message ?: "Unable to sync data"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), initial)

    // Customer streams
    val profileState: StateFlow<UiState<UserProfile?>> = customerRepo.observeProfile().toUiStateFlow()
    val paymentConfigState: StateFlow<UiState<PlatformPaymentConfig>> =
        customerRepo.observePaymentConfig().toUiStateFlow(UiState.Success(PlatformPaymentConfig()))
    val myTransactionsState: StateFlow<UiState<List<LedgerTransaction>>> =
        customerRepo.observeMyTransactions().toUiStateFlow(UiState.Success(emptyList()))
    val myBankRequestsState: StateFlow<UiState<List<BankChangeRequest>>> =
        customerRepo.observeMyBankRequests().toUiStateFlow(UiState.Success(emptyList()))
    val myReferralsState: StateFlow<UiState<List<ReferralRecord>>> =
        customerRepo.observeMyReferrals().toUiStateFlow(UiState.Success(emptyList()))
    val productsState: StateFlow<UiState<List<FinancialProduct>>> =
        customerRepo.observeProducts().toUiStateFlow(UiState.Success(emptyList()))
    val myProductAppsState: StateFlow<UiState<List<ProductApplication>>> =
        customerRepo.observeMyProductApplications().toUiStateFlow(UiState.Success(emptyList()))
    val myPasswordResetsState: StateFlow<UiState<List<PasswordResetRequest>>> =
        customerRepo.observeMyPasswordResets().toUiStateFlow(UiState.Success(emptyList()))
    val mySupportChatState: StateFlow<UiState<SupportChat?>> =
        customerRepo.observeMySupportChat().toUiStateFlow(UiState.Success(null))
    val myChatMessagesState: StateFlow<UiState<List<SupportMessage>>> =
        customerRepo.observeChatMessages(currentUserId).toUiStateFlow(UiState.Success(emptyList()))

    // Admin streams (active only for verified admin)
    val allUsersState: StateFlow<UiState<List<UserProfile>>> =
        if (isAdminUser) adminRepo.observeAllUsers().toUiStateFlow(UiState.Success(emptyList()))
        else MutableStateFlow(UiState.Success(emptyList()))

    val allTransactionsState: StateFlow<UiState<List<LedgerTransaction>>> =
        if (isAdminUser) adminRepo.observeAllTransactions().toUiStateFlow(UiState.Success(emptyList()))
        else MutableStateFlow(UiState.Success(emptyList()))

    val allBankRequestsState: StateFlow<UiState<List<BankChangeRequest>>> =
        if (isAdminUser) adminRepo.observeAllBankRequests().toUiStateFlow(UiState.Success(emptyList()))
        else MutableStateFlow(UiState.Success(emptyList()))

    val allReferralsState: StateFlow<UiState<List<ReferralRecord>>> =
        if (isAdminUser) adminRepo.observeAllReferrals().toUiStateFlow(UiState.Success(emptyList()))
        else MutableStateFlow(UiState.Success(emptyList()))

    val allProductsState: StateFlow<UiState<List<FinancialProduct>>> =
        if (isAdminUser) adminRepo.observeAllProducts().toUiStateFlow(UiState.Success(emptyList()))
        else MutableStateFlow(UiState.Success(emptyList()))

    val allPasswordResetsState: StateFlow<UiState<List<PasswordResetRequest>>> =
        if (isAdminUser) adminRepo.observeAllPasswordResets().toUiStateFlow(UiState.Success(emptyList()))
        else MutableStateFlow(UiState.Success(emptyList()))

    val allSupportChatsState: StateFlow<UiState<List<SupportChat>>> =
        if (isAdminUser) adminRepo.observeAllSupportChats().toUiStateFlow(UiState.Success(emptyList()))
        else MutableStateFlow(UiState.Success(emptyList()))

    private val _activeAdminChatUserId = MutableStateFlow<String?>(null)
    val activeAdminChatUserId: StateFlow<String?> = _activeAdminChatUserId.asStateFlow()

    val adminChatMessagesState: StateFlow<UiState<List<SupportMessage>>> =
        _activeAdminChatUserId
            .flatMapLatest { chatUid ->
                if (!isAdminUser || chatUid.isNullOrBlank()) flowOf(emptyList())
                else customerRepo.observeChatMessages(chatUid)
            }
            .toUiStateFlow(UiState.Success(emptyList()))

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    fun consumeToast() { _toastMessage.value = null }
    fun selectAdminChat(chatUserId: String?) { _activeAdminChatUserId.value = chatUserId }

    private fun runAction(successMsg: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _busy.value = true
            val result = block()
            _busy.value = false
            result.onSuccess { _toastMessage.value = successMsg }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Operation failed" }
        }
    }

    // Customer actions
    fun submitOnboarding(name: String, mobile: String, email: String, referralCode: String) =
        runAction("Account created! Waiting for admin approval.") {
            customerRepo.createCustomerProfile(name, mobile, email, referralCode)
        }

    fun updateProfile(name: String, mobile: String) =
        runAction("Profile updated.") { customerRepo.updateProfile(name, mobile) }

    fun submitKyc(aadhaar: String, pan: String, frontB64: String, backB64: String, panB64: String) =
        runAction("KYC submitted for verification.") {
            customerRepo.submitKyc(aadhaar, pan, frontB64, backB64, panB64)
        }

    fun saveBankDetails(accNo: String, ifsc: String, accName: String, bankName: String, upiId: String) =
        runAction("Bank & UPI details saved.") {
            customerRepo.saveBankDetails(accNo, ifsc, accName, bankName, upiId)
        }

    fun requestBankChange(
        userName: String,
        newAccNo: String,
        newIfsc: String,
        newAccName: String,
        newBankName: String,
        newUpiId: String,
        reason: String
    ) = runAction("Change request sent to Admin.") {
        customerRepo.requestBankChange(userName, newAccNo, newIfsc, newAccName, newBankName, newUpiId, reason)
    }

    fun submitTransaction(
        profile: UserProfile,
        type: String,
        mode: String,
        inrAmount: Double,
        usdtAmount: Double,
        rate: Double,
        referenceNo: String,
        txHash: String,
        receiptB64: String
    ) = runAction(
        when (type) {
            "BUY_USDT" -> "USDT Buy deposit submitted for approval."
            "SELL_USDT" -> "USDT Sell deposit submitted for verification."
            else -> "Withdrawal request submitted."
        }
    ) {
        customerRepo.submitTransaction(profile, type, mode, inrAmount, usdtAmount, rate, referenceNo, txHash, receiptB64)
    }

    fun applyForProduct(profile: UserProfile, product: FinancialProduct) =
        runAction("Application submitted for ${product.title}.") {
            customerRepo.applyForProduct(profile, product)
        }

    fun requestPasswordReset(profile: UserProfile, email: String) =
        runAction("Password reset request submitted. Check your email once admin sends link.") {
            customerRepo.requestPasswordReset(profile, email)
        }

    fun sendCustomerMessage(profile: UserProfile, topic: String, text: String, existing: SupportChat?) {
        viewModelScope.launch {
            val res = customerRepo.sendCustomerChatMessage(profile, topic, text, existing)
            res.onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to send message" }
        }
    }

    fun markCustomerChatRead() {
        viewModelScope.launch { customerRepo.markCustomerChatRead() }
    }

    // Admin actions
    fun adminUpdateOnboarding(userId: String, status: String) =
        runAction("Customer $status.") { adminRepo.updateOnboardingStatus(userId, status) }

    fun adminUpdateKyc(userId: String, status: String, remark: String) =
        runAction("KYC marked $status.") { adminRepo.updateKycStatus(userId, status, remark) }

    fun adminResolveBankChange(req: BankChangeRequest, approve: Boolean, remark: String) =
        runAction(if (approve) "Bank change approved & updated." else "Bank change rejected.") {
            adminRepo.resolveBankChangeRequest(req, approve, remark)
        }

    fun adminReviewDeposit(tx: LedgerTransaction, approve: Boolean, remark: String) =
        runAction(
            if (approve) "Deposit approved & balance credited (+0.3% referral if linked)."
            else "Deposit rejected."
        ) {
            adminRepo.reviewDepositTransaction(tx, approve, remark)
        }

    fun adminReviewWithdrawal(tx: LedgerTransaction, approve: Boolean, utr: String, dtText: String, remark: String) =
        runAction(if (approve) "Withdrawal approved with UTR recorded." else "Withdrawal rejected.") {
            adminRepo.reviewWithdrawal(tx, approve, utr, dtText, remark)
        }

    fun adminToggleStatementVerified(txId: String, verified: Boolean) =
        runAction(if (verified) "Statement verified." else "Verification removed.") {
            adminRepo.toggleStatementVerified(txId, verified)
        }

    fun adminSaveConfig(config: PlatformPaymentConfig) =
        runAction("Company payment details & rates updated.") { adminRepo.savePlatformConfig(config) }

    fun adminSaveProduct(product: FinancialProduct) =
        runAction("Product saved.") { adminRepo.saveProduct(product) }

    fun adminDeleteProduct(productId: String) =
        runAction("Product deleted.") { adminRepo.deleteProduct(productId) }

    fun adminSendResetLink(reqId: String, note: String) =
        runAction("Password reset link marked as sent.") { adminRepo.sendPasswordResetLink(reqId, note) }

    fun adminReplyChat(chat: SupportChat, text: String) {
        viewModelScope.launch {
            val res = adminRepo.sendAdminChatReply(chat, text)
            res.onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to send reply" }
        }
    }

    fun adminSetChatStatus(chatUserId: String, status: String) =
        runAction("Ticket marked $status.") { adminRepo.updateChatStatus(chatUserId, status) }
}
