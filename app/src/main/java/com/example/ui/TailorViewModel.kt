package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupManager
import com.example.data.backup.PdfExportManager
import com.example.data.local.CatalogModelEntity
import com.example.data.local.ClientEntity
import com.example.data.local.DesignEntity
import com.example.data.local.MeasurementEntity
import com.example.data.local.OrderEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.SampleDataSeeder
import com.example.data.local.TailorDatabase
import com.example.data.local.TailorRepository
import com.example.data.prefs.AtelierSettings
import com.example.data.prefs.SettingsRepository
import com.example.data.prefs.ThemeMode
import com.example.domain.ClientBalanceSummary
import com.example.domain.DashboardMetrics
import com.example.domain.TailorCalculations
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TailorViewModel(application: Application) : AndroidViewModel(application) {
    private val db = TailorDatabase.getInstance(application)
    private val repository = TailorRepository(db.tailorDao())
    private val settingsRepo = SettingsRepository(application)
    private val backupManager = BackupManager(application, repository)

    val settings: StateFlow<AtelierSettings> = settingsRepo.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AtelierSettings()
    )

    val clients: StateFlow<List<ClientEntity>> = repository.clients.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val measurements: StateFlow<List<MeasurementEntity>> = repository.measurements.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val designs: StateFlow<List<DesignEntity>> = repository.designs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val orders: StateFlow<List<OrderEntity>> = repository.orders.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val payments: StateFlow<List<PaymentEntity>> = repository.payments.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val catalogModels: StateFlow<List<CatalogModelEntity>> = repository.catalogModels.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val clientBalances: StateFlow<List<ClientBalanceSummary>> = combine(
        clients, orders, payments
    ) { c, o, p ->
        TailorCalculations.computeClientBalances(c, o, p)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        clients, orders, payments
    ) { c, o, p ->
        TailorCalculations.computeDashboardMetrics(c, o, p)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardMetrics(
            totalMarketDebt = 0.0,
            todayIncome = 0.0,
            monthIncome = 0.0,
            overdueOrders = emptyList(),
            upcomingOrders = emptyList(),
            topClients = emptyList(),
            monthlyRevenue = emptyList()
        )
    )

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _activeClientId = MutableStateFlow<Long?>(null)
    val activeClientId: StateFlow<Long?> = _activeClientId.asStateFlow()

    private val _pendingDesignIdForTryOn = MutableStateFlow<Long?>(null)
    val pendingDesignIdForTryOn: StateFlow<Long?> = _pendingDesignIdForTryOn.asStateFlow()

    private val _events = MutableSharedFlow<String>()
    val events = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            val currentSettings = settingsRepo.settings.first()
            if (!currentSettings.pinEnabled) {
                _isUnlocked.value = true
            }
            if (!currentSettings.sampleSeeded) {
                val existing = repository.clients.first()
                if (existing.isEmpty()) {
                    SampleDataSeeder.seedIfNeeded(repository)
                }
                settingsRepo.markSampleSeeded()
            }
        }
    }

    fun selectActiveClient(clientId: Long?) {
        _activeClientId.value = clientId
    }

    fun setPendingDesignForTryOn(designId: Long?) {
        _pendingDesignIdForTryOn.value = designId
    }

    fun verifyPin(pin: String): Boolean {
        val current = settings.value
        val valid = !current.pinEnabled || SettingsRepository.hashPin(pin) == current.pinHash
        if (valid) _isUnlocked.value = true
        return valid
    }

    fun saveClient(client: ClientEntity, onDone: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.saveClient(client)
            _activeClientId.value = id
            onDone(id)
        }
    }

    fun deleteClient(client: ClientEntity) {
        viewModelScope.launch {
            repository.deleteClient(client)
            if (_activeClientId.value == client.id) {
                _activeClientId.value = null
            }
        }
    }

    fun saveMeasurement(measurement: MeasurementEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveMeasurement(measurement)
            onDone()
        }
    }

    fun deleteMeasurement(measurement: MeasurementEntity) {
        viewModelScope.launch { repository.deleteMeasurement(measurement) }
    }

    fun saveDesign(
        design: DesignEntity,
        previewBitmap: Bitmap? = null,
        onDone: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            val previewPath = previewBitmap?.let {
                PdfExportManager.saveBitmapToInternalMedia(getApplication(), it, "design")
            } ?: design.previewImagePath
            val id = repository.saveDesign(design.copy(previewImagePath = previewPath))
            onDone(id)
        }
    }

    fun attachTryOnPhotoToDesign(design: DesignEntity, bitmap: Bitmap, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val path = PdfExportManager.saveBitmapToInternalMedia(getApplication(), bitmap, "tryon")
            repository.saveDesign(design.copy(tryOnPhotoPath = path))
            onDone()
        }
    }

    fun deleteDesign(design: DesignEntity) {
        viewModelScope.launch { repository.deleteDesign(design) }
    }

    fun saveCatalogModel(model: CatalogModelEntity, pickedUri: Uri? = null, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val savedPath = pickedUri?.let {
                PdfExportManager.copyUriToInternalMedia(getApplication(), it, "model")
            } ?: model.imagePath
            repository.saveCatalogModel(model.copy(imagePath = savedPath))
            onDone()
        }
    }

    fun publishDesignToModels(design: DesignEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val mappedCat = when (design.garmentCut) {
                "CAFTAN" -> "CAFTAN"
                "DRESS" -> "DRESS"
                "JELLABA" -> "JELLABA"
                "SUIT" -> "SUIT"
                "ABAYA" -> "ABAYA"
                else -> "STUDIO_PRODUCT"
            }
            repository.saveCatalogModel(
                CatalogModelEntity(
                    title = design.title,
                    category = mappedCat,
                    imagePath = design.previewImagePath,
                    designId = design.id,
                    description = "${design.garmentCut} • ${design.fabricPattern} • ${design.embroideryStyle}",
                    featuredOnHome = true
                )
            )
            onDone()
        }
    }

    fun deleteCatalogModel(model: CatalogModelEntity) {
        viewModelScope.launch { repository.deleteCatalogModel(model) }
    }

    fun saveOrder(
        order: OrderEntity,
        initialDeposit: Double = 0.0,
        depositNote: String = "",
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val isNew = order.id == 0L
            val orderId = repository.saveOrder(order)
            if (isNew && initialDeposit > 0.0) {
                repository.addPayment(
                    PaymentEntity(
                        clientId = order.clientId,
                        orderId = orderId,
                        amount = initialDeposit,
                        method = "CASH",
                        isDeposit = true,
                        note = depositNote
                    )
                )
            }
            onDone()
        }
    }

    fun updateOrderStatus(order: OrderEntity, newStatus: String) {
        viewModelScope.launch {
            repository.saveOrder(order.copy(status = newStatus))
        }
    }

    fun deleteOrder(order: OrderEntity) {
        viewModelScope.launch { repository.deleteOrder(order) }
    }

    fun addPayment(payment: PaymentEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.addPayment(payment)
            onDone()
        }
    }

    fun deletePayment(payment: PaymentEntity) {
        viewModelScope.launch { repository.deletePayment(payment) }
    }

    fun updateShopName(name: String) {
        viewModelScope.launch { settingsRepo.updateShopName(name) }
    }

    fun updateShopLogoUri(uri: String?) {
        viewModelScope.launch { settingsRepo.updateShopLogoUri(uri) }
    }

    fun updateCurrency(currency: String) {
        viewModelScope.launch { settingsRepo.updateCurrency(currency) }
    }

    fun updateLanguage(languageCode: String) {
        viewModelScope.launch { settingsRepo.updateLanguage(languageCode) }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepo.updateThemeMode(mode) }
    }

    fun updatePin(enabled: Boolean, pin: String) {
        viewModelScope.launch {
            settingsRepo.updatePin(enabled, pin)
            if (!enabled) _isUnlocked.value = true
        }
    }

    fun clearSampleData(successMsg: String) {
        viewModelScope.launch {
            repository.deleteSampleData()
            _events.emit(successMsg)
        }
    }

    fun exportBackup(uri: Uri, successMsg: String, errorPrefix: String) {
        viewModelScope.launch {
            val res = backupManager.exportToUri(uri)
            _events.emit(if (res.isSuccess) successMsg else "$errorPrefix: ${res.exceptionOrNull()?.message}")
        }
    }

    fun importBackup(uri: Uri, successMsg: String, errorPrefix: String) {
        viewModelScope.launch {
            val res = backupManager.importFromUri(uri)
            _events.emit(if (res.isSuccess) successMsg else "$errorPrefix: ${res.exceptionOrNull()?.message}")
        }
    }
}
