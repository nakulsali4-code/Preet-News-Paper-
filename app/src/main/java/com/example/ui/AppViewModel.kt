package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ApiResult
import com.example.data.AppConstants
import com.example.data.AppDatabase
import com.example.data.Building
import com.example.data.BusinessLogic
import com.example.data.CustomOrderStore
import com.example.data.Customer
import com.example.data.GeneratedLinePhoto
import com.example.data.LinePhotoGenerator
import com.example.data.LocalCache
import com.example.data.PaperEntry
import com.example.data.PaperRate
import com.example.data.PaymentAllocation
import com.example.data.PersonalPasswordStore
import com.example.data.CustomerPayment
import com.example.data.ReminderItem
import com.example.data.Society
import com.example.data.SyncApi
import com.example.data.UserAccount
import com.example.data.WhatsAppTargetConfig
import com.example.data.WhatsAppTargetStore
import com.example.data.WhatsAppTargetType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppTab(val label: String) {
    DASHBOARD("ડેશબોર્ડ"),
    ENTRY("એન્ટ્રી"),
    DIRECTORY("બિલ્ડિંગ"),
    BILLING("બિલ/લેજર"),
    RATES("દર"),
    REPORTS("રિપોર્ટ"),
    NOTES("નોંધ")
}

data class ToastEvent(val message: String, val isError: Boolean = false)

data class AppUiState(
    val isLoggedIn: Boolean = false,
    val currentUser: UserAccount? = null,
    val selectedOwnerLine: String? = null,
    val showLinePicker: Boolean = false,
    val pendingOwnerLine: String? = null, // awaits password re-verification for SILVER / SOCIETY
    val isVerifyingLinePassword: Boolean = false,
    val linePasswordError: String = "",
    val isLoggingIn: Boolean = false,
    val loginError: String = "",
    val isSyncing: Boolean = false,
    val isRefreshing: Boolean = false,
    val syncVersion: Int = 0,
    val currentTab: AppTab = AppTab.DASHBOARD,
    val db: AppDatabase = AppDatabase(),
    val generatedPhoto: Bitmap? = null,
    val generatedPhotoTitle: String = "",
    val generatedPhotos: List<GeneratedLinePhoto> = emptyList(),
    val editingEntry: PaperEntry? = null
) {
    fun allowedTabs(): List<AppTab> {
        val user = currentUser ?: return emptyList()
        if (user.isOwner) {
            return listOf(AppTab.DASHBOARD, AppTab.ENTRY, AppTab.DIRECTORY, AppTab.BILLING, AppTab.RATES, AppTab.REPORTS)
        }
        if (user.id == "STAFF03" && db.nakulFullAccess) {
            return listOf(AppTab.DASHBOARD, AppTab.ENTRY, AppTab.DIRECTORY, AppTab.BILLING, AppTab.RATES, AppTab.REPORTS)
        }
        return listOf(AppTab.DASHBOARD, AppTab.ENTRY)
    }

    fun canAccessBilling(): Boolean = AppTab.BILLING in allowedTabs()

    fun canSwitchLines(): Boolean = currentUser?.id == "STAFF03"

    fun activeLine(): String {
        val user = currentUser ?: return AppConstants.LINE_GOLDEN
        return if (canSwitchLines()) {
            selectedOwnerLine ?: AppConstants.LINE_SOCIETY
        } else {
            user.line ?: AppConstants.LINE_GOLDEN
        }
    }
}

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val syncApi = SyncApi()
    private val cache = LocalCache(application)

    private var authUser: String? = null
    private var authPassword: String? = null
    private var syncBusy = false
    private var pushAgain = false
    private var debouncedPushJob: Job? = null
    private var autoPollJob: Job? = null
    private var lastPullAt = 0L

    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private val _toasts = MutableSharedFlow<ToastEvent>(extraBufferCapacity = 8)
    val toasts: SharedFlow<ToastEvent> = _toasts.asSharedFlow()

    private val _whatsAppEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val whatsAppEvents: SharedFlow<String> = _whatsAppEvents.asSharedFlow()

    fun showToast(message: String, isError: Boolean = false) {
        _toasts.tryEmit(ToastEvent(message, isError))
    }

    private fun saveLoginMeta(userId: String, syncPassword: String) {
        val app = getApplication<Application>()
        PersonalPasswordStore.saveLastStaffId(app, userId)
        if (userId == "STAFF03") {
            PersonalPasswordStore.setNakulMultiAccountEnabled(app, true)
        }
        if (PersonalPasswordStore.isFingerprintEnabled(app, userId)) {
            PersonalPasswordStore.setFingerprintEnabled(app, userId, true, syncPassword)
        }
    }

    fun loginWithFingerprint(userId: String) {
        val app = getApplication<Application>()
        val syncPassword = PersonalPasswordStore.getBiometricSyncPassword(app, userId)
        if (syncPassword.isNullOrBlank()) {
            PersonalPasswordStore.setFingerprintEnabled(app, userId, false)
            _uiState.update { it.copy(loginError = "ફરી એકવાર પાસવર્ડથી લોગિન કરો") }
            return
        }
        loginWithResolvedPassword(userId, syncPassword)
    }

    fun login(userId: String, password: String) {
        val account = AppConstants.STAFF_ACCOUNTS.firstOrNull { it.id == userId } ?: return
        if (password.isBlank()) {
            _uiState.update { it.copy(loginError = "પાસવર્ડ લખો") }
            return
        }

        _uiState.update { it.copy(isLoggingIn = true, loginError = "") }
        viewModelScope.launch {
            val app = getApplication<Application>()
            val effectivePassword: String = if (PersonalPasswordStore.hasCustomPassword(app, userId)) {
                if (!PersonalPasswordStore.matchesCustomPassword(app, userId, password)) {
                    _uiState.update { it.copy(isLoggingIn = false, loginError = "પાસવર્ડ ખોટો છે") }
                    return@launch
                }
                val decrypted = PersonalPasswordStore.getDecryptedSyncPassword(app, userId)
                if (decrypted.isNullOrBlank()) {
                    // Keystore invalidated — clear custom lock and fall back to server verification
                    PersonalPasswordStore.clearCustomPassword(app, userId)
                    password
                } else {
                    decrypted
                }
            } else {
                password
            }
            loginWithResolvedPassword(userId, effectivePassword, account)
        }
    }

    private fun loginWithResolvedPassword(
        userId: String,
        effectivePassword: String,
        preAccount: UserAccount? = null
    ) {
        val account = preAccount ?: AppConstants.STAFF_ACCOUNTS.firstOrNull { it.id == userId } ?: return
        _uiState.update { it.copy(isLoggingIn = true, loginError = "") }
        viewModelScope.launch {
            val app = getApplication<Application>()
            val cached = withContext(Dispatchers.IO) { cache.load(userId) }
            val fastHashOk = cached != null && withContext(Dispatchers.IO) {
                cache.matchesVerifiedSessionHash(userId, effectivePassword)
            }

            if (cached != null && fastHashOk) {
                // Open instantly from cache, then verify & sync live with server in background
                authUser = userId
                authPassword = effectivePassword
                saveLoginMeta(userId, effectivePassword)
                val canSwitch = account.id == "STAFF03"
                val mergedDb = CustomOrderStore.mergeInto(app, cached.db)
                _uiState.update {
                    it.copy(
                        isLoggedIn = true,
                        isLoggingIn = false,
                        loginError = "",
                        currentUser = account,
                        syncVersion = cached.version,
                        db = mergedDb,
                        showLinePicker = canSwitch,
                        selectedOwnerLine = if (canSwitch) null else account.line,
                        currentTab = AppTab.DASHBOARD
                    )
                }
                startAutoPolling()
                launch {
                    when (val verRes = syncApi.checkVersion(userId, effectivePassword)) {
                        is ApiResult.Success -> {
                            if (verRes.value != cached.version) {
                                pullFromServer(force = true)
                            }
                        }
                        is ApiResult.Error -> {
                            val msg = verRes.message
                            if (msg.contains("પાસવર્ડ") || msg.contains("બ્લોક") || msg.contains("ખોટો")) {
                                withContext(Dispatchers.IO) {
                                    cache.clear(userId)
                                    PersonalPasswordStore.clearCustomPassword(app, userId)
                                    PersonalPasswordStore.setFingerprintEnabled(app, userId, false)
                                }
                                authUser = null
                                authPassword = null
                                autoPollJob?.cancel()
                                autoPollJob = null
                                _uiState.value = AppUiState(loginError = msg)
                            }
                        }
                    }
                }
                return@launch
            }

            if (cached != null) {
                when (val verRes = syncApi.checkVersion(userId, effectivePassword)) {
                    is ApiResult.Success -> {
                        withContext(Dispatchers.IO) { cache.saveVerifiedSessionHash(userId, effectivePassword) }
                        authUser = userId
                        authPassword = effectivePassword
                        saveLoginMeta(userId, effectivePassword)
                        val canSwitch = account.id == "STAFF03"
                        val mergedCachedDb = CustomOrderStore.mergeInto(app, cached.db)
                        _uiState.update {
                            it.copy(
                                isLoggedIn = true,
                                isLoggingIn = false,
                                loginError = "",
                                currentUser = account,
                                syncVersion = cached.version,
                                db = mergedCachedDb,
                                showLinePicker = canSwitch,
                                selectedOwnerLine = if (canSwitch) null else account.line,
                                currentTab = AppTab.DASHBOARD
                            )
                        }
                        startAutoPolling()
                        if (verRes.value != cached.version) {
                            pullFromServer(force = true)
                        }
                    }

                    is ApiResult.Error -> {
                        _uiState.update { it.copy(isLoggingIn = false, loginError = verRes.message) }
                    }
                }
            } else {
                when (val pullRes = syncApi.pull(userId, effectivePassword)) {
                    is ApiResult.Success -> {
                        val loadedDb = pullRes.value.data ?: AppDatabase()
                        val version = pullRes.value.version
                        withContext(Dispatchers.IO) {
                            cache.save(userId, version, loadedDb)
                            cache.saveVerifiedSessionHash(userId, effectivePassword)
                        }
                        authUser = userId
                        authPassword = effectivePassword
                        saveLoginMeta(userId, effectivePassword)
                        val canSwitch = account.id == "STAFF03"
                        val mergedLoadedDb = CustomOrderStore.mergeInto(app, loadedDb)
                        _uiState.update {
                            it.copy(
                                isLoggedIn = true,
                                isLoggingIn = false,
                                loginError = "",
                                currentUser = account,
                                syncVersion = version,
                                db = mergedLoadedDb,
                                showLinePicker = canSwitch,
                                selectedOwnerLine = if (canSwitch) null else account.line,
                                currentTab = AppTab.DASHBOARD
                            )
                        }
                        startAutoPolling()
                        if (pullRes.value.data == null && account.isOwner) {
                            schedulePush(immediate = true)
                        }
                    }

                    is ApiResult.Error -> {
                        _uiState.update { it.copy(isLoggingIn = false, loginError = pullRes.message) }
                    }
                }
            }
        }
    }

    fun selectOwnerLine(line: String) {
        if (!_uiState.value.canSwitchLines()) return
        _uiState.update {
            it.copy(
                selectedOwnerLine = line,
                showLinePicker = false,
                pendingOwnerLine = null,
                linePasswordError = ""
            )
        }
    }

    fun verifyPendingOwnerLine(password: String) {
        val user = authUser ?: return
        val activeSyncPw = authPassword ?: return
        val targetLine = _uiState.value.pendingOwnerLine ?: return
        if (password.isBlank()) {
            _uiState.update { it.copy(linePasswordError = "પાસવર્ડ લખો") }
            return
        }
        val app = getApplication<Application>()
        if (PersonalPasswordStore.hasCustomPassword(app, user)) {
            if (!PersonalPasswordStore.matchesCustomPassword(app, user, password)) {
                _uiState.update { it.copy(linePasswordError = "પાસવર્ડ ખોટો છે") }
                return
            }
            _uiState.update {
                it.copy(
                    isVerifyingLinePassword = false,
                    selectedOwnerLine = targetLine,
                    pendingOwnerLine = null,
                    showLinePicker = false,
                    linePasswordError = ""
                )
            }
            return
        }
        _uiState.update { it.copy(isVerifyingLinePassword = true, linePasswordError = "") }
        viewModelScope.launch {
            when (val res = syncApi.checkVersion(user, password.ifBlank { activeSyncPw })) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isVerifyingLinePassword = false,
                            selectedOwnerLine = targetLine,
                            pendingOwnerLine = null,
                            showLinePicker = false,
                            linePasswordError = ""
                        )
                    }
                }

                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isVerifyingLinePassword = false,
                            linePasswordError = res.message
                        )
                    }
                }
            }
        }
    }

    fun hasCustomPasswordForCurrentUser(): Boolean {
        val user = authUser ?: return false
        return PersonalPasswordStore.hasCustomPassword(getApplication(), user)
    }

    fun isFingerprintEnabledForCurrentUser(): Boolean {
        val user = authUser ?: return false
        return PersonalPasswordStore.isFingerprintEnabled(getApplication(), user)
    }

    fun setFingerprintEnabledForCurrentUser(enabled: Boolean): Boolean {
        val user = authUser ?: return false
        val syncPw = authPassword
        return PersonalPasswordStore.setFingerprintEnabled(getApplication(), user, enabled, syncPw)
    }

    fun changeOwnPassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String
    ): Pair<Boolean, String> {
        val user = authUser ?: return false to "પહેલા લોગિન કરો"
        val syncPw = authPassword ?: return false to "પહેલા લોગિન કરો"
        val app = getApplication<Application>()

        if (currentPassword.isBlank()) return false to "હાલનો પાસવર્ડ લખો"
        val currentMatches = if (PersonalPasswordStore.hasCustomPassword(app, user)) {
            PersonalPasswordStore.matchesCustomPassword(app, user, currentPassword)
        } else {
            currentPassword == syncPw
        }
        if (!currentMatches) return false to "હાલનો પાસવર્ડ ખોટો છે"

        if (newPassword.length < 4) return false to "નવો પાસવર્ડ ઓછામાં ઓછા 4 અંકનો રાખો"
        if (newPassword != confirmPassword) return false to "બંને નવા પાસવર્ડ સરખા નથી"

        val saved = PersonalPasswordStore.setCustomPassword(app, user, syncPw, newPassword)
        return if (saved) {
            true to "તમારો પાસવર્ડ બદલાઈ ગયો છે ✓"
        } else {
            false to "પાસવર્ડ સેવ થઈ શક્યો નથી"
        }
    }

    fun resetOwnPasswordToDefault(currentPassword: String): Pair<Boolean, String> {
        val user = authUser ?: return false to "પહેલા લોગિન કરો"
        val app = getApplication<Application>()
        if (!PersonalPasswordStore.hasCustomPassword(app, user)) {
            return true to "હાલ મૂળ પાસવર્ડ જ ચાલુ છે"
        }
        if (!PersonalPasswordStore.matchesCustomPassword(app, user, currentPassword)) {
            return false to "મૂળ પાસવર્ડ પર પાછા જવા હાલનો સાચો પાસવર્ડ લખો"
        }
        PersonalPasswordStore.clearCustomPassword(app, user)
        return true to "મૂળ પાસવર્ડ ફરી ચાલુ થઈ ગયો છે ✓"
    }

    fun cancelPendingOwnerLine() {
        _uiState.update { it.copy(pendingOwnerLine = null, linePasswordError = "") }
    }

    fun openLineSwitcher() {
        if (_uiState.value.canSwitchLines()) {
            _uiState.update { it.copy(showLinePicker = true, pendingOwnerLine = null, linePasswordError = "") }
        } else {
            showToast("બધી લાઇનમાં જવા સંદીપની પરવાનગી જરૂરી છે", isError = true)
        }
    }

    fun switchTab(tab: AppTab) {
        val state = _uiState.value
        val allowed = state.allowedTabs()
        if (tab == AppTab.NOTES && state.currentUser?.isOwner == true) {
            _uiState.update { it.copy(currentTab = AppTab.NOTES) }
            return
        }
        if (tab in allowed) {
            _uiState.update { it.copy(currentTab = tab) }
        } else {
            showToast("આ ભાગ ફક્ત સંદીપ માટે છે", isError = true)
        }
    }

    fun logout() {
        flushPendingPush()
        autoPollJob?.cancel()
        autoPollJob = null
        // Keep local cache & verified hash so the next login opens instantly
        authUser = null
        authPassword = null
        _uiState.value = AppUiState()
    }

    fun refreshNow() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            pullFromServer(force = true)
            _uiState.update { it.copy(isRefreshing = false) }
            showToast("તાજું થયું ✔")
        }
    }

    fun onAppResumed() {
        if (!_uiState.value.isLoggedIn) return
        startAutoPolling()
        if (!syncBusy && debouncedPushJob == null) {
            viewModelScope.launch { pullFromServer(force = false) }
        }
    }

    fun onAppPaused() {
        autoPollJob?.cancel()
        autoPollJob = null
        flushPendingPush()
    }

    private fun startAutoPolling() {
        autoPollJob?.cancel()
        autoPollJob = viewModelScope.launch {
            while (true) {
                delay(8_000L)
                val u = authUser ?: continue
                val p = authPassword ?: continue
                if (syncBusy || debouncedPushJob?.isActive == true) continue
                when (val verRes = syncApi.checkVersion(u, p)) {
                    is ApiResult.Success -> {
                        if (verRes.value != _uiState.value.syncVersion && !syncBusy && debouncedPushJob?.isActive != true) {
                            pullFromServer(force = true)
                        }
                    }
                    is ApiResult.Error -> Unit
                }
            }
        }
    }

    private suspend fun pullFromServer(force: Boolean) {
        val u = authUser ?: return
        val p = authPassword ?: return
        if (!force && System.currentTimeMillis() - lastPullAt < 20_000L) return
        lastPullAt = System.currentTimeMillis()
        when (val res = syncApi.pull(u, p)) {
            is ApiResult.Success -> {
                val pulled = res.value.data
                if (pulled != null) {
                    val prevState = _uiState.value
                    val isNakul = prevState.currentUser?.id == "STAFF03"
                    val wasAllowed = prevState.db.nakulFullAccess
                    val nowAllowed = pulled.nakulFullAccess
                    val mergedPulled = CustomOrderStore.mergeInto(getApplication(), pulled)
                    if (WhatsAppTargetStore.isValidGroupLink(mergedPulled.lockedWhatsAppGroupLink)) {
                        WhatsAppTargetStore.save(
                            getApplication(),
                            WhatsAppTargetConfig(
                                type = WhatsAppTargetType.GROUP,
                                groupLink = mergedPulled.lockedWhatsAppGroupLink.trim(),
                                label = mergedPulled.lockedWhatsAppGroupLabel.trim().ifBlank { "WhatsApp ગ્રુપ" }
                            )
                        )
                    }
                    cache.save(u, res.value.version, mergedPulled)
                    _uiState.update { current ->
                        val curIsNakul = current.currentUser?.id == "STAFF03"
                        val canNowSwitch = curIsNakul
                        val nextSelectedLine = current.selectedOwnerLine
                        val nextShowPicker = if (canNowSwitch) current.showLinePicker else false
                        val nextAllowedTabs = current.copy(db = pulled).allowedTabs()
                        val nextTab = if (
                            current.currentTab !in nextAllowedTabs &&
                            !(current.currentTab == AppTab.NOTES && current.currentUser?.isOwner == true)
                        ) {
                            AppTab.DASHBOARD
                        } else {
                            current.currentTab
                        }
                        current.copy(
                            db = mergedPulled,
                            syncVersion = res.value.version,
                            selectedOwnerLine = nextSelectedLine,
                            showLinePicker = nextShowPicker,
                            currentTab = nextTab
                        )
                    }
                    if (isNakul && wasAllowed != nowAllowed) {
                        if (nowAllowed) {
                            showToast("સંદીપે તમને વધારાના એડમિન વિભાગની પરવાનગી આપી છે ✓")
                        } else {
                            showToast("એડમિન વિભાગની પરવાનગી બંધ થઈ છે")
                        }
                    }
                }
            }
            is ApiResult.Error -> {
                if (res.code == "network") {
                    showToast("ઇન્ટરનેટ નથી", isError = true)
                }
            }
        }
    }

    @Volatile
    var isLockedForUpdateOrBuild: Boolean = false

    @Volatile
    private var isCreatorDevice: Boolean = false

    fun setCreatorDevice(isCreator: Boolean) {
        isCreatorDevice = isCreator
    }

    fun canManageWhatsAppGroup(): Boolean {
        return isCreatorDevice || _uiState.value.currentUser?.id == "STAFF03"
    }

    private fun mutateDb(immediate: Boolean = false, transform: (AppDatabase) -> AppDatabase) {
        if (isLockedForUpdateOrBuild) {
            showToast("એપ અપડેટ / બિલ્ડ ચાલુ છે — હાલ કોઈ ફેરફાર કે એન્ટ્રી નહીં થાય", isError = true)
            return
        }
        val updated = transform(_uiState.value.db)
        _uiState.update { it.copy(db = updated) }
        authUser?.let { u -> cache.save(u, _uiState.value.syncVersion, updated) }
        schedulePush(immediate)
    }

    private fun schedulePush(immediate: Boolean = false) {
        if (immediate) {
            debouncedPushJob?.cancel()
            debouncedPushJob = null
            viewModelScope.launch { performPush() }
            return
        }
        debouncedPushJob?.cancel()
        debouncedPushJob = viewModelScope.launch {
            delay(1_200L)
            debouncedPushJob = null
            performPush()
        }
    }

    private fun flushPendingPush() {
        if (debouncedPushJob?.isActive == true) {
            debouncedPushJob?.cancel()
            debouncedPushJob = null
            viewModelScope.launch { performPush() }
        }
    }

    private suspend fun performPush() {
        val u = authUser ?: return
        val p = authPassword ?: return
        if (syncBusy) {
            pushAgain = true
            return
        }
        syncBusy = true
        _uiState.update { it.copy(isSyncing = true) }
        try {
            val snapshot = _uiState.value.db
            val baseV = _uiState.value.syncVersion
            when (val res = syncApi.push(u, p, baseV, snapshot)) {
                is ApiResult.Success -> {
                    if (res.value.conflict) {
                        showToast("બીજા કોઈએ ફેરફાર કર્યો છે, નવો ડેટા લીધો.", isError = true)
                        syncBusy = false
                        pullFromServer(force = true)
                    } else {
                        _uiState.update { it.copy(syncVersion = res.value.version) }
                        cache.save(u, res.value.version, snapshot)
                    }
                }
                is ApiResult.Error -> {
                    showToast("સેવ ન થયું: ${res.message}", isError = true)
                }
            }
        } finally {
            syncBusy = false
            _uiState.update { it.copy(isSyncing = false) }
            if (pushAgain) {
                pushAgain = false
                performPush()
            }
        }
    }

    // ==================== OWNER PERMISSIONS ====================
    fun toggleNakulFullAccess() {
        if (_uiState.value.currentUser?.isOwner != true) return
        mutateDb(immediate = true) { it.copy(nakulFullAccess = !it.nakulFullAccess) }
        val enabled = _uiState.value.db.nakulFullAccess
        showToast(
            if (enabled) "નકુલને બધી લાઇનની પરવાનગી: ચાલુ ✓"
            else "નકુલને બધી લાઇનની પરવાનગી: બંધ (ફક્ત સોસાયટી લાઇન)"
        )
    }

    fun saveLockedWhatsAppGroup(groupLink: String, groupLabel: String) {
        if (!canManageWhatsAppGroup()) {
            showToast("ફક્ત નકુલ જ WhatsApp ગ્રુપ સિલેક્ટ કે બદલી શકે છે", isError = true)
            return
        }
        val cleanLink = groupLink.trim()
        val cleanLabel = groupLabel.trim()
        if (cleanLabel.isEmpty() || !WhatsAppTargetStore.isValidGroupLink(cleanLink)) return
        WhatsAppTargetStore.save(
            getApplication(),
            WhatsAppTargetConfig(
                type = WhatsAppTargetType.GROUP,
                groupLink = cleanLink,
                label = cleanLabel
            )
        )
        mutateDb(immediate = true) {
            it.copy(
                lockedWhatsAppGroupLink = cleanLink,
                lockedWhatsAppGroupLabel = cleanLabel
            )
        }
    }

    // ==================== SOCIETIES, BUILDINGS & WINGS ====================
    fun addSociety(name: String, lineName: String, galisRaw: String = ""): Building? {
        val clean = name.trim()
        if (clean.isEmpty()) {
            showToast("સોસાયટીનું નામ લખો", isError = true)
            return null
        }
        val galis = BusinessLogic.parseGroupList(galisRaw, isSociety = true)
        val db = _uiState.value.db
        val newKey = BusinessLogic.normalizePlaceKey(lineName, "society", clean)
        val existingPlace = db.buildings.firstOrNull {
            BusinessLogic.normalizePlaceKey(it.lineName, it.type, it.buildingName) == newKey
        }
        if (existingPlace != null) {
            showToast("આ સોસાયટી પહેલેથી છે", isError = true)
            return existingPlace
        }
        val newPlace = Building(
            buildingId = AppConstants.generateId(),
            societyName = "",
            buildingName = clean,
            lineName = lineName,
            type = "society",
            totalFloors = 1,
            wings = galis
        )
        val socExists = db.societies.any {
            it.societyName.equals(clean, ignoreCase = true) && (it.lineName.isBlank() || it.lineName == lineName)
        }
        mutateDb {
            it.copy(
                societies = if (socExists) it.societies else it.societies + Society(
                    societyId = AppConstants.generateId(),
                    societyName = clean,
                    area = "",
                    totalBuildings = 0,
                    lineName = lineName,
                    wings = galis
                ),
                buildings = it.buildings + newPlace
            )
        }
        val galiSuffix = if (galis.isNotEmpty()) {
            " (${galis.joinToString(", ") { BusinessLogic.formatGroupLabel(it, isSociety = true) }})"
        } else ""
        showToast("સોસાયટી ઉમેરાઈ: $clean$galiSuffix")
        return newPlace
    }

    fun addBuildingOrShop(
        name: String,
        lineName: String,
        type: String,
        wingsRaw: String,
        floors: Int
    ): Building? {
        val clean = name.trim()
        if (clean.isEmpty()) {
            showToast("નામ લખો", isError = true)
            return null
        }
        val newKey = BusinessLogic.normalizePlaceKey(lineName, type, clean)
        val exists = _uiState.value.db.buildings.any {
            BusinessLogic.normalizePlaceKey(it.lineName, it.type, it.buildingName) == newKey
        }
        if (exists) {
            showToast("આ પહેલેથી છે", isError = true)
            return null
        }
        val wings = if (type == "shop") {
            emptyList()
        } else {
            BusinessLogic.parseGroupList(wingsRaw, isSociety = type == "society")
        }
        val b = Building(
            buildingId = AppConstants.generateId(),
            buildingName = clean,
            lineName = lineName,
            type = type,
            totalFloors = floors.coerceAtLeast(1),
            wings = wings
        )
        mutateDb { it.copy(buildings = it.buildings + b) }
        val groupLabel = if (type == "society") "ગલી" else "વિંગ"
        val displayGroups = wings.joinToString(", ") { BusinessLogic.formatGroupEditableValue(it, type == "society") }
        showToast("ઉમેરાયું: $clean${if (wings.isNotEmpty()) " ($groupLabel $displayGroups)" else ""}")
        return b
    }

    fun addWingsToBuilding(buildingId: String, wingsRaw: String) {
        val target = _uiState.value.db.buildings.firstOrNull { it.buildingId == buildingId }
        val isSociety = target?.type == "society"
        val newWings = BusinessLogic.parseGroupList(wingsRaw, isSociety = isSociety)
        if (newWings.isEmpty()) {
            showToast(if (isSociety) "ગલી નંબર લખો" else "વિંગનું નામ લખો", isError = true)
            return
        }
        mutateDb { db ->
            db.copy(
                buildings = db.buildings.map { b ->
                    if (b.buildingId == buildingId) {
                        b.copy(wings = (b.wings + newWings).distinct().sortedWith(BusinessLogic::compareGroupCodes))
                    } else b
                }
            )
        }
        val display = newWings.joinToString(", ") { BusinessLogic.formatGroupEditableValue(it, isSociety) }
        showToast(if (isSociety) "ગલી નંબર ઉમેરાઈ: $display" else "વિંગ ઉમેરાઈ: $display")
    }

    fun saveWingsForBuilding(buildingId: String, wingsRaw: String) {
        val target = _uiState.value.db.buildings.firstOrNull { it.buildingId == buildingId }
        val isSociety = target?.type == "society"
        val newWings = BusinessLogic.parseGroupList(wingsRaw, isSociety = isSociety)
            .sortedWith(BusinessLogic::compareGroupCodes)
        mutateDb { db ->
            db.copy(
                buildings = db.buildings.map { b ->
                    if (b.buildingId == buildingId) b.copy(wings = newWings) else b
                }
            )
        }
        val display = newWings.joinToString(", ") { BusinessLogic.formatGroupEditableValue(it, isSociety) }
            .ifEmpty { "કોઈ નહીં" }
        showToast(if (isSociety) "ગલી નંબર સેવ થઈ: $display" else "વિંગ સેવ થઈ: $display")
    }

    fun deleteBuilding(buildingId: String) {
        if (buildingId == "88d53f44") return
        mutateDb { it.copy(buildings = it.buildings.filterNot { b -> b.buildingId == buildingId }) }
        showToast("બિલ્ડિંગ કાઢી નાખ્યું")
    }

    fun deleteSociety(societyId: String) {
        mutateDb { it.copy(societies = it.societies.filterNot { s -> s.societyId == societyId }) }
        showToast("સોસાયટી કાઢી નાખી")
    }

    // ==================== PAPER ENTRIES ====================
    fun startEditingEntry(entry: PaperEntry) {
        _uiState.update { it.copy(editingEntry = entry, currentTab = AppTab.ENTRY) }
    }

    fun clearEditingEntry() {
        _uiState.update { it.copy(editingEntry = null) }
    }

    fun savePaperEntries(
        editId: String?,
        entryDate: String,
        lineName: String,
        buildingId: String,
        wing: String,
        rawHouseInput: String,
        selectedPapers: List<String>,
        isStop: Boolean,
        resumeDate: String?,
        custName: String,
        custMobile: String
    ): Boolean {
        if (isLockedForUpdateOrBuild) {
            showToast("એપ અપડેટ / બિલ્ડ ચાલુ છે — હાલ કોઈ એન્ટ્રી નહીં થાય", isError = true)
            return false
        }
        val db = _uiState.value.db
        val building = db.buildings.firstOrNull { it.buildingId == buildingId }
        if (building == null) {
            showToast("પહેલા બિલ્ડિંગ / સોસાયટી પસંદ કરો", isError = true)
            return false
        }
        val rawItems = rawHouseInput.uppercase()
            .split(Regex("[,;\\n]+"))
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val isSociety = building.type == "society"
        val isShop = building.type == "shop"
        val isBuilding = building.type == "building"
        val selectedWingNorm = if (isShop) "" else BusinessLogic.normalizeGroupCode(wing, isSociety = isSociety)
        val cleanHouses = mutableListOf<String>()
        if (isShop) {
            // For shops, use the shop name itself when no separate house/branch is provided
            val shopEntryNames = if (rawItems.isNotEmpty()) rawItems else listOf(building.buildingName.trim())
            cleanHouses.addAll(shopEntryNames.filter { it.isNotBlank() })
        } else {
            for (item in rawItems) {
                val typedWing = BusinessLogic.wingOfHouse(item)
                if (selectedWingNorm.isNotBlank()) {
                    if (typedWing.isNotBlank() && typedWing != selectedWingNorm) {
                        val selLabel = BusinessLogic.formatGroupLabel(selectedWingNorm, isSociety)
                        val kindLabel = if (isSociety) "ગલી" else "વિંગ"
                        showToast("તમે $selLabel પસંદ કરી છે! '$item' બીજી ${kindLabel}નું છે.", isError = true)
                        return false
                    }
                    val digits = BusinessLogic.stripGroupPrefix(item, selectedWingNorm)
                    if (digits.isBlank()) {
                        showToast("સાચો મકાન નંબર લખો", isError = true)
                        return false
                    }
                    cleanHouses.add("$selectedWingNorm-$digits")
                } else {
                    cleanHouses.add(item)
                }
            }
        }
        // Only buildings sort houses descending; society and shop preserve exact entered order
        if (isBuilding) {
            cleanHouses.sortWith(BusinessLogic::compareHouseNumbers)
        }

        if (cleanHouses.isEmpty()) {
            showToast(if (isShop) "દુકાનનું નામ લખો" else "મકાન નંબર લખો", isError = true)
            return false
        }
        val orderedPapers = AppConstants.PAPER_CATEGORIES.filter { it in selectedPapers }
        if (orderedPapers.isEmpty()) {
            showToast("ઓછામાં ઓછું 1 પેપર પસંદ કરો!", isError = true)
            return false
        }
        if (isStop && entryDate.isBlank() && resumeDate.isNullOrBlank()) {
            showToast("બંધ અથવા ફરી ચાલુ કરવાની ઓછામાં ઓછી એક તારીખ પસંદ કરો", isError = true)
            return false
        }
        if (!isStop && entryDate.isBlank()) {
            showToast("શરૂ કરવાની તારીખ પસંદ કરો", isError = true)
            return false
        }
        if (isStop && entryDate.isNotBlank() && !resumeDate.isNullOrBlank() && resumeDate <= entryDate) {
            showToast("ફરી ચાલુ તારીખ બંધ તારીખ પછીની રાખો", isError = true)
            return false
        }

        val currentUser = _uiState.value.currentUser ?: return false
        val staffId = currentUser.id
        val workerName = AppConstants.STAFF_NAMES_GU[currentUser.id] ?: currentUser.name
        val today = BusinessLogic.todayIso()
        val onlyResume = isStop && entryDate.isBlank() && !resumeDate.isNullOrBlank()
        val statusText = if (isStop && !onlyResume) "બંધ" else "ચાલુ"
        val zeroCounts = AppConstants.PAPER_CATEGORIES.associateWith { 0 }
        val activeCounts = AppConstants.PAPER_CATEGORIES.associateWith { if (it in orderedPapers) 1 else 0 }

        val newRecords = mutableListOf<PaperEntry>()
        cleanHouses.forEachIndexed { i, h ->
            val recId = if (editId != null && i == 0) editId else AppConstants.generateId()
            if (onlyResume) {
                newRecords.add(
                    PaperEntry(
                        entryId = recId,
                        entryDate = resumeDate!!,
                        staffId = staffId,
                        workerName = workerName,
                        lineName = lineName,
                        buildingId = buildingId,
                        buildingName = building.buildingName,
                        houseNumber = h,
                        counts = activeCounts,
                        totalPapers = orderedPapers.size,
                        status = "ચાલુ",
                        stopPapers = emptyList(),
                        papersList = orderedPapers,
                        custName = custName.trim(),
                        custMobile = custMobile.trim(),
                        remark = "TOGGLE",
                        createdAt = today
                    )
                )
            } else {
                val entry = PaperEntry(
                    entryId = recId,
                    entryDate = entryDate,
                    staffId = staffId,
                    workerName = workerName,
                    lineName = lineName,
                    buildingId = buildingId,
                    buildingName = building.buildingName,
                    houseNumber = h,
                    counts = if (isStop) zeroCounts else activeCounts,
                    totalPapers = if (isStop) 0 else orderedPapers.size,
                    status = statusText,
                    stopPapers = if (isStop) orderedPapers else emptyList(),
                    papersList = orderedPapers,
                    custName = custName.trim(),
                    custMobile = custMobile.trim(),
                    remark = if (isStop) "TOGGLE" else "",
                    createdAt = today
                )
                newRecords.add(entry)
                if (isStop && !resumeDate.isNullOrBlank()) {
                    newRecords.add(
                        entry.copy(
                            entryId = AppConstants.generateId(),
                            entryDate = resumeDate,
                            counts = activeCounts,
                            totalPapers = orderedPapers.size,
                            status = "ચાલુ",
                            stopPapers = emptyList(),
                            papersList = orderedPapers,
                            remark = "TOGGLE",
                            createdAt = today
                        )
                    )
                }
            }
        }

        mutateDb { currentDb ->
            val updatedCustomers = currentDb.customers.toMutableList()
            val finalizedRecords = newRecords.map { r ->
                val idx = updatedCustomers.indexOfFirst { it.buildingId == r.buildingId && it.houseNumber == r.houseNumber }
                if (idx == -1 && !r.isStopped) {
                    val created = Customer(
                        customerId = AppConstants.generateId(),
                        buildingId = r.buildingId,
                        buildingName = r.buildingName,
                        houseNumber = r.houseNumber,
                        name = if (cleanHouses.size == 1) custName.trim() else "",
                        mobile = if (cleanHouses.size == 1) custMobile.trim() else "",
                        startDate = r.entryDate,
                        status = "Active"
                    )
                    updatedCustomers.add(created)
                    r.copy(custName = created.name, custMobile = created.mobile)
                } else if (idx != -1) {
                    var c = updatedCustomers[idx]
                    if (cleanHouses.size == 1) {
                        if (custName.isNotBlank()) c = c.copy(name = custName.trim())
                        if (custMobile.isNotBlank()) c = c.copy(mobile = custMobile.trim())
                        updatedCustomers[idx] = c
                    }
                    r.copy(custName = c.name, custMobile = c.mobile)
                } else r
            }

            val updatedEntries = if (editId != null) {
                val list = currentDb.paperEntries.toMutableList()
                val firstIdx = list.indexOfFirst { it.entryId == editId }
                if (firstIdx != -1) {
                    list[firstIdx] = finalizedRecords.first()
                } else {
                    list.add(0, finalizedRecords.first())
                }
                if (finalizedRecords.size > 1) {
                    list.addAll(0, finalizedRecords.drop(1))
                }
                list
            } else {
                // Reverse non-building batches on prepend so replay (index DESC) preserves exact typed order
                val toPrepend = if (!isBuilding) finalizedRecords.asReversed() else finalizedRecords
                toPrepend + currentDb.paperEntries
            }

            val updatedPlaceOrder = if (currentDb.customPlaceOrder.isNotEmpty() && buildingId !in currentDb.customPlaceOrder) {
                (currentDb.customPlaceOrder + buildingId).distinct().also {
                    CustomOrderStore.savePlaceOrder(getApplication(), it)
                }
            } else {
                currentDb.customPlaceOrder
            }

            currentDb.copy(
                paperEntries = updatedEntries,
                customers = updatedCustomers,
                customPlaceOrder = updatedPlaceOrder
            )
        }

        _uiState.update { it.copy(editingEntry = null) }
        val toastMsg = if (isStop && !resumeDate.isNullOrBlank()) {
            "બંધ નોંધાયું, $resumeDate થી ફરી ચાલુ (રિમાઇન્ડર આવશે)"
        } else {
            "${cleanHouses.size} એન્ટ્રી સેવ થઈ ($statusText)"
        }
        showToast(toastMsg)
        val waText = BusinessLogic.formatBatchWhatsAppText(
            buildingName = building.buildingName,
            buildingType = building.type,
            houses = cleanHouses,
            papers = orderedPapers,
            isStop = isStop,
            entryDate = entryDate,
            resumeDate = if (isStop && !resumeDate.isNullOrBlank()) resumeDate else null
        )
        _whatsAppEvents.tryEmit(waText)
        return true
    }

    fun deleteEntry(entryId: String) {
        mutateDb { it.copy(paperEntries = it.paperEntries.filterNot { e -> e.entryId == entryId }) }
        showToast("એન્ટ્રી કાઢી નાખી")
    }

    fun deleteHouse(buildingId: String, houseNumber: String) {
        mutateDb { db ->
            db.copy(
                paperEntries = db.paperEntries.filterNot { it.buildingId == buildingId && it.houseNumber == houseNumber },
                customers = db.customers.filterNot { it.buildingId == buildingId && it.houseNumber == houseNumber }
            )
        }
        showToast("મકાન $houseNumber ની એન્ટ્રી કાઢી નાખી")
    }

    // ==================== REMINDERS & SEEN FEED ====================
    fun markEntryReminderDone(entryId: String) {
        val by = _uiState.value.currentUser?.name.orEmpty()
        mutateDb { db ->
            db.copy(
                paperEntries = db.paperEntries.map {
                    if (it.entryId == entryId) it.copy(remDone = true, remBy = by) else it
                }
            )
        }
        showToast("✔ થઈ ગયું નોંધાયું")
    }

    fun snoozeEntryReminder(entryId: String) {
        val today = BusinessLogic.todayIso()
        mutateDb { db ->
            db.copy(
                paperEntries = db.paperEntries.map {
                    if (it.entryId == entryId) it.copy(remSnooze = today) else it
                }
            )
        }
        showToast("ઠીક છે, આવતીકાલે ફરી યાદ અપાવીશ")
    }

    fun markEntrySeen(entryId: String) {
        mutateDb { db ->
            db.copy(
                paperEntries = db.paperEntries.map {
                    if (it.entryId == entryId) it.copy(seen = true) else it
                }
            )
        }
    }

    fun markAllFeedSeen(ids: Set<String>) {
        mutateDb { db ->
            db.copy(
                paperEntries = db.paperEntries.map {
                    if (it.entryId in ids) it.copy(seen = true) else it
                }
            )
        }
        showToast("બધી એન્ટ્રી જોઈ લીધી ✔")
    }

    fun addReminder(date: String, time: String, text: String, forStaff: String) {
        val clean = text.trim()
        if (date.isBlank() || clean.isEmpty()) {
            showToast("તારીખ અને લખાણ બંને લખો", isError = true)
            return
        }
        val item = ReminderItem(
            id = AppConstants.generateId(),
            date = date,
            time = time.ifBlank { "09:00" },
            text = clean,
            forStaff = forStaff
        )
        mutateDb { it.copy(reminders = it.reminders + item) }
        showToast("રિમાઇન્ડર ઉમેરાયું (${AppConstants.STAFF_NAMES_GU[forStaff] ?: ""})")
    }

    fun deleteReminder(id: String) {
        mutateDb { it.copy(reminders = it.reminders.filterNot { r -> r.id == id }) }
    }

    fun markReminderDone(id: String) {
        val me = authUser ?: return
        mutateDb { db ->
            db.copy(
                reminders = db.reminders.map { r ->
                    if (r.id == id) r.copy(doneMap = r.doneMap + (me to true)) else r
                }
            )
        }
    }

    fun snoozeReminder(id: String) {
        val me = authUser ?: return
        val today = BusinessLogic.todayIso()
        mutateDb { db ->
            db.copy(
                reminders = db.reminders.map { r ->
                    if (r.id == id) r.copy(snoozeMap = r.snoozeMap + (me to today)) else r
                }
            )
        }
    }

    fun saveOwnerNotes(notes: String) {
        mutateDb { it.copy(ownerNotes = notes) }
        showToast("નોંધ સેવ થઈ")
    }

    // ==================== RATES, BILLING & PAYMENTS ====================
    fun saveRates(rates: List<PaperRate>) {
        val computed = rates.map { r ->
            r.copy(serviceCharge = BusinessLogic.computeAutoServiceCharge(r))
        }
        mutateDb { it.copy(paperRates = computed) }
        showToast("પેપરના દર અને Service Charge સેવ થઈ ગયા!")
    }

    fun generateMonthlyBills(monthIso: String) {
        if (monthIso.isBlank()) {
            showToast("મહિનો પસંદ કરો!", isError = true)
            return
        }
        val (bills, count) = BusinessLogic.generateMonthlyBillsForMonth(_uiState.value.db, monthIso)
        if (count == 0) {
            showToast("$monthIso સુધીની કોઈ એન્ટ્રી નથી.", isError = true)
            return
        }
        mutateDb { it.copy(monthlyBills = bills) }
        showToast("$count ગ્રાહકના બિલ બન્યા (કુલ બિલ - બંધ દિવસ)")
    }

    fun savePaymentsBatch(
        buildingId: String,
        date: String,
        amountsByHouse: Map<String, Double>
    ) {
        val db = _uiState.value.db
        val building = db.buildings.firstOrNull { it.buildingId == buildingId }
        if (building == null) {
            showToast("બિલ્ડિંગ પસંદ કરો", isError = true)
            return
        }
        val rows = BusinessLogic.computePaymentRows(db, buildingId, "")
        val time = BusinessLogic.currentTimeHm()
        val receiver = _uiState.value.currentUser?.name.orEmpty()
        val newPayments = mutableListOf<CustomerPayment>()
        val newAllocations = mutableListOf<PaymentAllocation>()
        var count = 0
        var totalSum = 0.0

        for ((house, amt) in amountsByHouse) {
            if (amt <= 0.0) continue
            val pid = AppConstants.generateId()
            newPayments.add(
                CustomerPayment(
                    paymentId = pid,
                    paymentDate = date.ifBlank { BusinessLogic.todayIso() },
                    paymentTime = time,
                    buildingId = buildingId,
                    buildingName = building.buildingName,
                    houseNumber = house,
                    lineName = building.lineName,
                    totalAmount = amt,
                    paymentMode = "રોકડા",
                    receivedBy = receiver
                )
            )
            var left = amt
            val row = rows.firstOrNull { it.houseNumber == house }
            row?.monthPending?.forEach { (m, pendingAmt) ->
                val use = minOf(left, pendingAmt)
                if (use > 0.0) {
                    left -= use
                    newAllocations.add(
                        PaymentAllocation(
                            allocationId = AppConstants.generateId(),
                            paymentId = pid,
                            billingMonth = m,
                            amount = use
                        )
                    )
                }
            }
            if (left > 0.0) {
                newAllocations.add(
                    PaymentAllocation(
                        allocationId = AppConstants.generateId(),
                        paymentId = pid,
                        billingMonth = BusinessLogic.currentMonthIso(),
                        amount = left
                    )
                )
            }
            count++
            totalSum += amt
        }

        if (count == 0) {
            showToast("ઓછામાં ઓછા એક મકાનમાં રકમ લખો", isError = true)
            return
        }

        mutateDb {
            it.copy(
                customerPayments = newPayments + it.customerPayments,
                paymentAllocations = newAllocations + it.paymentAllocations
            )
        }
        showToast("$count મકાનના ${BusinessLogic.formatRupees(totalSum)} જમા થયા")
    }

    // ==================== CUSTOM DRAG-AND-DROP ORDER ====================
    fun saveCustomPlaceOrder(lineName: String, orderedIdsOnLine: List<String>) {
        if (orderedIdsOnLine.isEmpty()) return
        val app = getApplication<Application>()
        var savedOrder: List<String> = emptyList()
        mutateDb(immediate = true) { db ->
            val otherIds = db.customPlaceOrder.filter { it !in orderedIdsOnLine }
            val merged = (orderedIdsOnLine + otherIds).distinct()
            savedOrder = merged
            CustomOrderStore.savePlaceOrder(app, merged)
            db.copy(customPlaceOrder = merged)
        }
        // Immediately reorder currently displayed Line Photos to match the new place order
        val indexMap = savedOrder.withIndex().associate { it.value to it.index }
        _uiState.update { st ->
            if (st.generatedPhotos.size <= 1) st
            else {
                val reordered = st.generatedPhotos.sortedBy { indexMap[it.id] ?: Int.MAX_VALUE }
                st.copy(generatedPhotos = reordered, generatedPhoto = reordered.firstOrNull()?.bitmap)
            }
        }
        showToast("ક્રમ સેવ થઈ ગયો ✓ (લાઇન ફોટોમાં પણ બદલાઈ ગયું)")
    }

    fun saveCustomHouseOrder(buildingId: String, orderedHouses: List<String>) {
        if (buildingId.isBlank() || orderedHouses.isEmpty()) return
        val app = getApplication<Application>()
        mutateDb(immediate = true) { db ->
            val existing = db.customHouseOrder[buildingId].orEmpty()
            val remaining = existing.filter { it !in orderedHouses }
            val updatedList = (orderedHouses + remaining).distinct()
            val updatedMap = db.customHouseOrder + (buildingId to updatedList)
            CustomOrderStore.saveHouseOrder(app, updatedMap)
            db.copy(customHouseOrder = updatedMap)
        }
        // Automatically regenerate the building's displayed Line Photo so house order matches instantly
        val currentPhotos = _uiState.value.generatedPhotos
        if (currentPhotos.any { it.id == buildingId }) {
            val snapshotDb = _uiState.value.db
            val bLine = snapshotDb.buildings.firstOrNull { it.buildingId == buildingId }?.lineName
                ?: _uiState.value.activeLine()
            viewModelScope.launch {
                val freshPhoto = withContext(Dispatchers.Default) {
                    LinePhotoGenerator.generatePhotos(app, snapshotDb, bLine, buildingId).firstOrNull()
                } ?: return@launch
                _uiState.update { st ->
                    val updatedList = st.generatedPhotos.map { p -> if (p.id == buildingId) freshPhoto else p }
                    st.copy(
                        generatedPhotos = updatedList,
                        generatedPhoto = if (updatedList.firstOrNull()?.id == buildingId) freshPhoto.bitmap else st.generatedPhoto
                    )
                }
            }
        }
        showToast("મકાનનો ક્રમ સેવ થઈ ગયો ✓ (લાઇન ફોટોમાં પણ બદલાઈ ગયું)")
    }

    // ==================== PHOTO GENERATOR ====================
    fun generateLinePhoto(lineName: String, targetBuildingId: String?) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val photos = withContext(Dispatchers.Default) {
                LinePhotoGenerator.generatePhotos(context, _uiState.value.db, lineName, targetBuildingId)
            }
            val first = photos.firstOrNull()
            val label = if (targetBuildingId == null) lineName else {
                _uiState.value.db.buildings.firstOrNull { it.buildingId == targetBuildingId }?.buildingName ?: lineName
            }
            _uiState.update {
                it.copy(
                    generatedPhoto = first?.bitmap,
                    generatedPhotoTitle = label,
                    generatedPhotos = photos
                )
            }
            if (targetBuildingId == null && photos.size > 1) {
                showToast("${photos.size} અલગ-અલગ ફોટા તૈયાર થયા ✓")
            }
        }
    }

    fun clearGeneratedPhoto() {
        _uiState.update { it.copy(generatedPhoto = null, generatedPhotoTitle = "", generatedPhotos = emptyList()) }
    }

    override fun onCleared() {
        super.onCleared()
        autoPollJob?.cancel()
        debouncedPushJob?.cancel()
    }
}
