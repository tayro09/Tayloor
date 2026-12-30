package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TailorDao {
    // Clients
    @Query("SELECT * FROM clients ORDER BY createdAt DESC")
    fun observeClients(): Flow<List<ClientEntity>>

    @Query("SELECT * FROM clients")
    suspend fun getAllClientsOnce(): List<ClientEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClient(client: ClientEntity): Long

    @Update
    suspend fun updateClient(client: ClientEntity)

    @Delete
    suspend fun deleteClient(client: ClientEntity)

    @Query("DELETE FROM clients WHERE isSample = 1")
    suspend fun deleteSampleClients()

    // Measurements
    @Query("SELECT * FROM measurements ORDER BY recordedAt DESC")
    fun observeAllMeasurements(): Flow<List<MeasurementEntity>>

    @Query("SELECT * FROM measurements WHERE clientId = :clientId ORDER BY recordedAt DESC")
    fun observeMeasurementsForClient(clientId: Long): Flow<List<MeasurementEntity>>

    @Query("SELECT * FROM measurements")
    suspend fun getAllMeasurementsOnce(): List<MeasurementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeasurement(measurement: MeasurementEntity): Long

    @Update
    suspend fun updateMeasurement(measurement: MeasurementEntity)

    @Delete
    suspend fun deleteMeasurement(measurement: MeasurementEntity)

    // Designs
    @Query("SELECT * FROM designs ORDER BY createdAt DESC")
    fun observeAllDesigns(): Flow<List<DesignEntity>>

    @Query("SELECT * FROM designs WHERE clientId = :clientId ORDER BY createdAt DESC")
    fun observeDesignsForClient(clientId: Long): Flow<List<DesignEntity>>

    @Query("SELECT * FROM designs")
    suspend fun getAllDesignsOnce(): List<DesignEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDesign(design: DesignEntity): Long

    @Update
    suspend fun updateDesign(design: DesignEntity)

    @Delete
    suspend fun deleteDesign(design: DesignEntity)

    // Orders
    @Query("SELECT * FROM orders ORDER BY deliveryDate ASC")
    fun observeAllOrders(): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders")
    suspend fun getAllOrdersOnce(): List<OrderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: OrderEntity): Long

    @Update
    suspend fun updateOrder(order: OrderEntity)

    @Delete
    suspend fun deleteOrder(order: OrderEntity)

    // Payments
    @Query("SELECT * FROM payments ORDER BY paidAt DESC")
    fun observeAllPayments(): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments")
    suspend fun getAllPaymentsOnce(): List<PaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: PaymentEntity): Long

    @Delete
    suspend fun deletePayment(payment: PaymentEntity)

    // Wipe for full backup restore
    @Query("DELETE FROM payments")
    suspend fun clearPayments()

    @Query("DELETE FROM orders")
    suspend fun clearOrders()

    @Query("DELETE FROM designs")
    suspend fun clearDesigns()

    @Query("DELETE FROM measurements")
    suspend fun clearMeasurements()

    @Query("DELETE FROM clients")
    suspend fun clearClients()

    // Catalog Models
    @Query("SELECT * FROM catalog_models ORDER BY createdAt DESC")
    fun observeCatalogModels(): Flow<List<CatalogModelEntity>>

    @Query("SELECT * FROM catalog_models")
    suspend fun getAllCatalogModelsOnce(): List<CatalogModelEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCatalogModel(model: CatalogModelEntity): Long

    @Update
    suspend fun updateCatalogModel(model: CatalogModelEntity)

    @Delete
    suspend fun deleteCatalogModel(model: CatalogModelEntity)

    @Query("DELETE FROM catalog_models WHERE isSample = 1")
    suspend fun deleteSampleCatalogModels()

    @Query("DELETE FROM catalog_models")
    suspend fun clearCatalogModels()
}
