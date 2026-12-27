package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.SavedQrEntity
import com.example.data.model.BrandProfile
import com.example.data.model.QrColorPresets
import com.example.data.model.QrDotStyle
import com.example.data.model.QrErrorLevel
import com.example.data.model.QrFormData
import com.example.data.model.QrPayloadBuilder
import com.example.data.model.QrType
import com.example.data.repository.QrRepository
import com.example.qr.QrCodeRenderer
import com.example.qr.QrExportHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppTab {
    CREATE,
    SAVED,
    IDENTITY,
}

data class GeneratorUiState(
    val editingId: Long? = null,
    val selectedType: QrType = QrType.WIFI,
    val form: QrFormData = QrFormData(),
    val foregroundHex: Long = 0xFF0F172A,
    val backgroundHex: Long = 0xFFFFFFFF,
    val dotStyle: QrDotStyle = QrDotStyle.ROUNDED,
    val errorLevel: QrErrorLevel = QrErrorLevel.M,
    val stampBrand: Boolean = true,
    val includeLogo: Boolean = true,
    val showRawPayload: Boolean = false,
    val isExporting: Boolean = false,
) {
    val payload: String get() = QrPayloadBuilder.buildPayload(selectedType, form)
    val effectiveTitle: String get() = QrPayloadBuilder.suggestedTitle(selectedType, form)
    val contrastRatio: Float
        get() = QrColorPresets.contrastRatio(foregroundHex.toInt(), backgroundHex.toInt())
    val hasLowContrast: Boolean get() = contrastRatio < 3.0f
}

data class FullScreenPreviewData(
    val title: String,
    val type: QrType,
    val payload: String,
    val foregroundHex: Long,
    val backgroundHex: Long,
    val dotStyle: QrDotStyle,
    val errorLevel: QrErrorLevel,
    val stampBrand: Boolean,
    val includeLogo: Boolean,
)

class QrViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = QrRepository(AppDatabase.getInstance(application).qrDao())

    val savedQrCodes: StateFlow<List<SavedQrEntity>> = repository.savedQrCodes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val brandProfile: StateFlow<BrandProfile> = repository.brandProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BrandProfile())

    private val _currentTab = MutableStateFlow(AppTab.CREATE)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _generatorState = MutableStateFlow(GeneratorUiState())
    val generatorState: StateFlow<GeneratorUiState> = _generatorState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _savedTypeFilter = MutableStateFlow<QrType?>(null)
    val savedTypeFilter: StateFlow<QrType?> = _savedTypeFilter.asStateFlow()

    private val _fullScreenPreview = MutableStateFlow<FullScreenPreviewData?>(null)
    val fullScreenPreview: StateFlow<FullScreenPreviewData?> = _fullScreenPreview.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>()
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private var appliedInitialDefaults = false

    init {
        viewModelScope.launch {
            repository.brandProfile.collect { profile ->
                if (!appliedInitialDefaults) {
                    appliedInitialDefaults = true
                    _generatorState.update { state ->
                        state.copy(
                            foregroundHex = profile.defaultForegroundHex,
                            backgroundHex = profile.defaultBackgroundHex,
                            dotStyle = profile.defaultDotStyle,
                            stampBrand = profile.defaultStampEnabled,
                        )
                    }
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _currentTab.value = tab
    }

    fun selectType(type: QrType) {
        _generatorState.update { it.copy(selectedType = type, editingId = null) }
    }

    fun updateForm(transform: (QrFormData) -> QrFormData) {
        _generatorState.update { it.copy(form = transform(it.form)) }
    }

    fun fillFromBrandCredentials() {
        val profile = brandProfile.value
        if (!profile.hasAnyCredential) {
            emitMessage("Add your credentials in the Identity tab first.")
            return
        }
        _generatorState.update { state ->
            val updatedForm = when (state.selectedType) {
                QrType.CONTACT -> state.form.copy(
                    contactName = profile.ownerName.ifBlank { state.form.contactName },
                    contactOrg = profile.organization.ifBlank { state.form.contactOrg },
                    contactRole = profile.tagline.ifBlank { state.form.contactRole },
                    contactPhone = profile.phone.ifBlank { state.form.contactPhone },
                    contactEmail = profile.email.ifBlank { state.form.contactEmail },
                    contactWebsite = profile.website.ifBlank { state.form.contactWebsite },
                    contactAddress = profile.address.ifBlank { state.form.contactAddress },
                )
                QrType.URL -> state.form.copy(url = profile.website.ifBlank { state.form.url })
                QrType.EMAIL -> state.form.copy(emailTo = profile.email.ifBlank { state.form.emailTo })
                QrType.PHONE -> state.form.copy(phoneNumber = profile.phone.ifBlank { state.form.phoneNumber })
                QrType.LOGIN -> state.form.copy(
                    loginService = profile.organization.ifBlank { state.form.loginService },
                    loginUsername = profile.email.ifBlank { state.form.loginUsername },
                    loginUrl = profile.website.ifBlank { state.form.loginUrl },
                )
                QrType.WIFI -> state.form.copy(
                    wifiSsid = if (profile.organization.isNotBlank()) "${profile.organization} Guest" else state.form.wifiSsid,
                )
                QrType.TEXT -> state.form.copy(
                    plainText = listOf(
                        profile.organization,
                        profile.ownerName,
                        profile.tagline,
                        profile.email,
                        profile.phone,
                        profile.website,
                        profile.address,
                    ).filter { it.isNotBlank() }.joinToString("\n"),
                )
            }
            state.copy(form = updatedForm)
        }
        emitMessage("Filled from your saved credentials")
    }

    fun selectColorPreset(fgHex: Long, bgHex: Long) {
        _generatorState.update { it.copy(foregroundHex = fgHex, backgroundHex = bgHex) }
    }

    fun selectDotStyle(style: QrDotStyle) {
        _generatorState.update { it.copy(dotStyle = style) }
    }

    fun selectErrorLevel(level: QrErrorLevel) {
        _generatorState.update { it.copy(errorLevel = level) }
    }

    fun toggleStampBrand(enabled: Boolean) {
        _generatorState.update { it.copy(stampBrand = enabled) }
    }

    fun toggleIncludeLogo(enabled: Boolean) {
        _generatorState.update { it.copy(includeLogo = enabled) }
    }

    fun toggleShowRawPayload() {
        _generatorState.update { it.copy(showRawPayload = !it.showRawPayload) }
    }

    fun clearCurrentForm() {
        _generatorState.update {
            it.copy(editingId = null, form = QrFormData())
        }
    }

    fun saveCurrentQr() {
        val state = _generatorState.value
        val payload = state.payload
        if (payload.isBlank()) {
            emitMessage("Enter details first to save your QR code.")
            return
        }
        val now = System.currentTimeMillis()
        val entity = SavedQrEntity(
            id = state.editingId ?: 0L,
            title = state.effectiveTitle,
            type = state.selectedType.name,
            payload = payload,
            subtitle = QrPayloadBuilder.summarySubtitle(state.selectedType, payload),
            foregroundHex = state.foregroundHex,
            backgroundHex = state.backgroundHex,
            dotStyle = state.dotStyle.name,
            errorLevel = state.errorLevel.name,
            stampBrand = state.stampBrand,
            includeLogo = state.includeLogo,
            createdAt = now,
            updatedAt = now,
        )
        viewModelScope.launch {
            val savedId = repository.saveQrCode(entity)
            _generatorState.update { it.copy(editingId = savedId) }
            emitMessage("Saved \"${entity.title}\" to your offline vault")
        }
    }

    fun loadSavedIntoEditor(item: SavedQrEntity) {
        val type = item.qrType
        val form = parsePayloadIntoForm(type, item.title, item.payload)
        _generatorState.update {
            it.copy(
                editingId = item.id,
                selectedType = type,
                form = form,
                foregroundHex = item.foregroundHex,
                backgroundHex = item.backgroundHex,
                dotStyle = item.resolvedDotStyle,
                errorLevel = item.resolvedErrorLevel,
                stampBrand = item.stampBrand,
                includeLogo = item.includeLogo,
            )
        }
        _currentTab.value = AppTab.CREATE
    }

    fun deleteSavedQr(item: SavedQrEntity) {
        viewModelScope.launch {
            repository.deleteQrCode(item.id)
            emitMessage("Deleted \"${item.title}\"")
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSavedTypeFilter(type: QrType?) {
        _savedTypeFilter.value = if (_savedTypeFilter.value == type) null else type
    }

    fun openFullScreenCurrent() {
        val state = _generatorState.value
        if (state.payload.isBlank()) {
            emitMessage("Enter details to preview your QR code.")
            return
        }
        _fullScreenPreview.value = FullScreenPreviewData(
            title = state.effectiveTitle,
            type = state.selectedType,
            payload = state.payload,
            foregroundHex = state.foregroundHex,
            backgroundHex = state.backgroundHex,
            dotStyle = state.dotStyle,
            errorLevel = state.errorLevel,
            stampBrand = state.stampBrand,
            includeLogo = state.includeLogo,
        )
    }

    fun openFullScreenSaved(item: SavedQrEntity) {
        _fullScreenPreview.value = FullScreenPreviewData(
            title = item.title,
            type = item.qrType,
            payload = item.payload,
            foregroundHex = item.foregroundHex,
            backgroundHex = item.backgroundHex,
            dotStyle = item.resolvedDotStyle,
            errorLevel = item.resolvedErrorLevel,
            stampBrand = item.stampBrand,
            includeLogo = item.includeLogo,
        )
    }

    fun closeFullScreen() {
        _fullScreenPreview.value = null
    }

    fun copyPayload(payload: String, label: String = "QR Payload") {
        if (payload.isBlank()) return
        QrExportHelper.copyToClipboard(getApplication(), label, payload)
        emitMessage("Copied payload to clipboard")
    }

    fun saveExportToGallery(preview: FullScreenPreviewData) {
        exportBitmap(preview) { bitmap ->
            val result = QrExportHelper.saveBitmapToGallery(
                getApplication(),
                bitmap,
                preview.title,
            )
            result.onSuccess {
                emitMessage("Saved high-res PNG to Pictures/QR Creds")
            }.onFailure { err ->
                emitMessage("Save failed: ${err.localizedMessage ?: "Try again"}")
            }
        }
    }

    fun shareExport(preview: FullScreenPreviewData) {
        exportBitmap(preview) { bitmap ->
            val result = QrExportHelper.shareBitmap(
                getApplication(),
                bitmap,
                preview.title,
            )
            result.onFailure { err ->
                emitMessage("Share failed: ${err.localizedMessage ?: "Try again"}")
            }
        }
    }

    fun saveCurrentToGallery() {
        val s = _generatorState.value
        if (s.payload.isBlank()) {
            emitMessage("Enter details first to download your QR code.")
            return
        }
        saveExportToGallery(
            FullScreenPreviewData(
                title = s.effectiveTitle,
                type = s.selectedType,
                payload = s.payload,
                foregroundHex = s.foregroundHex,
                backgroundHex = s.backgroundHex,
                dotStyle = s.dotStyle,
                errorLevel = s.errorLevel,
                stampBrand = s.stampBrand,
                includeLogo = s.includeLogo,
            ),
        )
    }

    fun shareCurrent() {
        val s = _generatorState.value
        if (s.payload.isBlank()) {
            emitMessage("Enter details first to share your QR code.")
            return
        }
        shareExport(
            FullScreenPreviewData(
                title = s.effectiveTitle,
                type = s.selectedType,
                payload = s.payload,
                foregroundHex = s.foregroundHex,
                backgroundHex = s.backgroundHex,
                dotStyle = s.dotStyle,
                errorLevel = s.errorLevel,
                stampBrand = s.stampBrand,
                includeLogo = s.includeLogo,
            ),
        )
    }

    fun saveBrandProfile(profile: BrandProfile) {
        viewModelScope.launch {
            repository.saveBrandProfile(profile)
            _generatorState.update { state ->
                state.copy(
                    stampBrand = profile.defaultStampEnabled,
                )
            }
            emitMessage("Your credentials profile has been saved")
        }
    }

    fun applyBrandStyleDefaults(profile: BrandProfile) {
        _generatorState.update {
            it.copy(
                foregroundHex = profile.defaultForegroundHex,
                backgroundHex = profile.defaultBackgroundHex,
                dotStyle = profile.defaultDotStyle,
                stampBrand = profile.defaultStampEnabled,
            )
        }
        viewModelScope.launch {
            repository.saveBrandProfile(profile)
            emitMessage("Default style updated")
        }
    }

    fun updateBrandLogo(uri: Uri) {
        viewModelScope.launch {
            val oldPath = brandProfile.value.logoPath
            val result = QrExportHelper.persistLogoFromUri(getApplication(), uri)
            result.onSuccess { newPath ->
                if (oldPath != newPath) QrExportHelper.deleteLogoFile(oldPath)
                repository.saveBrandProfile(brandProfile.value.copy(logoPath = newPath))
                emitMessage("Brand logo updated")
            }.onFailure {
                emitMessage("Could not load selected logo image")
            }
        }
    }

    fun removeBrandLogo() {
        viewModelScope.launch {
            QrExportHelper.deleteLogoFile(brandProfile.value.logoPath)
            repository.saveBrandProfile(brandProfile.value.copy(logoPath = null))
            emitMessage("Brand logo removed")
        }
    }

    private fun exportBitmap(preview: FullScreenPreviewData, onReady: suspend (android.graphics.Bitmap) -> Unit) {
        viewModelScope.launch {
            _generatorState.update { it.copy(isExporting = true) }
            try {
                val bitmap = withContext(Dispatchers.Default) {
                    QrCodeRenderer.generateExportCardBitmap(
                        content = preview.payload,
                        title = preview.title,
                        typeLabel = preview.type.shortLabel,
                        foregroundColor = preview.foregroundHex.toInt(),
                        backgroundColor = preview.backgroundHex.toInt(),
                        dotStyle = preview.dotStyle,
                        errorLevel = preview.errorLevel,
                        brandProfile = brandProfile.value,
                        stampBrand = preview.stampBrand,
                        includeLogo = preview.includeLogo,
                    )
                }
                if (bitmap != null) {
                    onReady(bitmap)
                    bitmap.recycle()
                } else {
                    emitMessage("Could not generate QR image")
                }
            } finally {
                _generatorState.update { it.copy(isExporting = false) }
            }
        }
    }

    private fun emitMessage(message: String) {
        viewModelScope.launch { _snackbarEvents.emit(message) }
    }

    private fun parsePayloadIntoForm(type: QrType, title: String, payload: String): QrFormData {
        return when (type) {
            QrType.WIFI -> {
                val ssid = Regex("S:((?:\\\\.|[^;])*)").find(payload)?.groupValues?.getOrNull(1).orEmpty()
                    .replace("\\;", ";").replace("\\:", ":").replace("\\,", ",").replace("\\\"", "\"").replace("\\\\", "\\")
                val pwd = Regex("P:((?:\\\\.|[^;])*)").find(payload)?.groupValues?.getOrNull(1).orEmpty()
                    .replace("\\;", ";").replace("\\:", ":").replace("\\,", ",").replace("\\\"", "\"").replace("\\\\", "\\")
                val secToken = Regex("T:([^;]*)").find(payload)?.groupValues?.getOrNull(1).orEmpty()
                val sec = com.example.data.model.WifiSecurity.entries
                    .firstOrNull { it.qrToken.equals(secToken, ignoreCase = true) }
                    ?: com.example.data.model.WifiSecurity.WPA
                val hidden = payload.contains("H:true", ignoreCase = true)
                QrFormData(title = title, wifiSsid = ssid, wifiPassword = pwd, wifiSecurity = sec, wifiHidden = hidden)
            }
            QrType.CONTACT -> {
                val lines = payload.lines()
                fun v(prefix: String) = lines.firstOrNull { it.startsWith(prefix) }?.removePrefix(prefix).orEmpty()
                QrFormData(
                    title = title,
                    contactName = v("FN:"),
                    contactOrg = v("ORG:"),
                    contactRole = v("TITLE:"),
                    contactPhone = v("TEL;TYPE=CELL:").ifEmpty { v("TEL:") },
                    contactEmail = v("EMAIL:"),
                    contactWebsite = v("URL:"),
                    contactAddress = v("ADR;TYPE=WORK:;;").removeSuffix(";;;;"),
                )
            }
            QrType.URL -> QrFormData(title = title, url = payload)
            QrType.EMAIL -> {
                val to = payload.removePrefix("mailto:").substringBefore("?")
                QrFormData(title = title, emailTo = to)
            }
            QrType.PHONE -> {
                if (payload.startsWith("smsto:")) {
                    val body = payload.removePrefix("smsto:")
                    val parts = body.split(":", limit = 2)
                    QrFormData(
                        title = title,
                        phoneMode = com.example.data.model.PhoneMode.SMS,
                        phoneNumber = parts.getOrNull(0).orEmpty(),
                        smsMessage = parts.getOrNull(1).orEmpty(),
                    )
                } else {
                    QrFormData(title = title, phoneNumber = payload.removePrefix("tel:"))
                }
            }
            QrType.LOGIN -> {
                val isJson = payload.trimStart().startsWith("{")
                if (isJson) {
                    fun j(key: String) = Regex("\"$key\"\\s*:\\s*\"([^\"]*)\"").find(payload)?.groupValues?.getOrNull(1).orEmpty()
                    QrFormData(
                        title = title,
                        loginService = j("service"),
                        loginUsername = j("username"),
                        loginPassword = j("password"),
                        loginUrl = j("url"),
                        loginNotes = j("notes"),
                        loginFormat = com.example.data.model.LoginFormat.JSON,
                    )
                } else {
                    val lines = payload.lines()
                    fun p(prefix: String) = lines.firstOrNull { it.startsWith(prefix) }?.removePrefix(prefix)?.trim().orEmpty()
                    QrFormData(
                        title = title,
                        loginService = p("Service:"),
                        loginUsername = p("Username:"),
                        loginPassword = p("Password:"),
                        loginUrl = p("URL:"),
                        loginNotes = p("Notes:"),
                    )
                }
            }
            QrType.TEXT -> QrFormData(title = title, plainText = payload)
        }
    }
}
