package com.example.data.local

import kotlinx.coroutines.flow.Flow

class TailorRepository(private val dao: TailorDao) {
    val clients: Flow<List<ClientEntity>> = dao.observeClients()
    val measurements: Flow<List<MeasurementEntity>> = dao.observeAllMeasurements()
    val designs: Flow<List<DesignEntity>> = dao.observeAllDesigns()
    val orders: Flow<List<OrderEntity>> = dao.observeAllOrders()
    val payments: Flow<List<PaymentEntity>> = dao.observeAllPayments()
    val catalogModels: Flow<List<CatalogModelEntity>> = dao.observeCatalogModels()

    suspend fun saveClient(client: ClientEntity): Long =
        if (client.id == 0L) dao.insertClient(client)
        else {
            dao.updateClient(client)
            client.id
        }

    suspend fun deleteClient(client: ClientEntity) = dao.deleteClient(client)

    suspend fun saveMeasurement(measurement: MeasurementEntity): Long =
        if (measurement.id == 0L) dao.insertMeasurement(measurement)
        else {
            dao.updateMeasurement(measurement)
            measurement.id
        }

    suspend fun deleteMeasurement(measurement: MeasurementEntity) = dao.deleteMeasurement(measurement)

    suspend fun saveDesign(design: DesignEntity): Long =
        if (design.id == 0L) dao.insertDesign(design)
        else {
            dao.updateDesign(design)
            design.id
        }

    suspend fun deleteDesign(design: DesignEntity) = dao.deleteDesign(design)

    suspend fun saveOrder(order: OrderEntity): Long =
        if (order.id == 0L) dao.insertOrder(order)
        else {
            dao.updateOrder(order)
            order.id
        }

    suspend fun deleteOrder(order: OrderEntity) = dao.deleteOrder(order)

    suspend fun addPayment(payment: PaymentEntity): Long = dao.insertPayment(payment)

    suspend fun deletePayment(payment: PaymentEntity) = dao.deletePayment(payment)

    suspend fun saveCatalogModel(model: CatalogModelEntity): Long =
        if (model.id == 0L) dao.insertCatalogModel(model)
        else {
            dao.updateCatalogModel(model)
            model.id
        }

    suspend fun deleteCatalogModel(model: CatalogModelEntity) = dao.deleteCatalogModel(model)

    suspend fun deleteSampleData() {
        dao.deleteSampleClients()
        dao.deleteSampleCatalogModels()
    }

    suspend fun exportSnapshot(): AtelierBackupSnapshot = AtelierBackupSnapshot(
        clients = dao.getAllClientsOnce(),
        measurements = dao.getAllMeasurementsOnce(),
        designs = dao.getAllDesignsOnce(),
        orders = dao.getAllOrdersOnce(),
        payments = dao.getAllPaymentsOnce(),
        catalogModels = dao.getAllCatalogModelsOnce()
    )

    suspend fun restoreSnapshot(snapshot: AtelierBackupSnapshot) {
        dao.clearPayments()
        dao.clearOrders()
        dao.clearDesigns()
        dao.clearMeasurements()
        dao.clearClients()
        dao.clearCatalogModels()
        snapshot.clients.forEach { dao.insertClient(it) }
        snapshot.measurements.forEach { dao.insertMeasurement(it) }
        snapshot.designs.forEach { dao.insertDesign(it) }
        snapshot.orders.forEach { dao.insertOrder(it) }
        snapshot.payments.forEach { dao.insertPayment(it) }
        snapshot.catalogModels.forEach { dao.insertCatalogModel(it) }
    }
}

@com.squareup.moshi.JsonClass(generateAdapter = true)
data class AtelierBackupSnapshot(
    val version: Int = 2,
    val exportedAt: Long = System.currentTimeMillis(),
    val clients: List<ClientEntity>,
    val measurements: List<MeasurementEntity>,
    val designs: List<DesignEntity>,
    val orders: List<OrderEntity>,
    val payments: List<PaymentEntity>,
    val catalogModels: List<CatalogModelEntity> = emptyList()
)
