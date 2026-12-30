package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
@Entity(tableName = "clients")
data class ClientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String,
    val address: String = "",
    val notes: String = "",
    val photoUri: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val isSample: Boolean = false
)

@JsonClass(generateAdapter = true)
@Entity(
    tableName = "measurements",
    foreignKeys = [
        ForeignKey(
            entity = ClientEntity::class,
            parentColumns = ["id"],
            childColumns = ["clientId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("clientId")]
)
data class MeasurementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val clientId: Long,
    val category: String = "MEN",
    val garmentTemplate: String = "SUIT",
    val recordedAt: Long = System.currentTimeMillis(),
    val source: String = "MANUAL",
    val totalLength: Double = 0.0,
    val shoulder: Double = 0.0,
    val chest: Double = 0.0,
    val waist: Double = 0.0,
    val hip: Double = 0.0,
    val sleeveLength: Double = 0.0,
    val armCircumference: Double = 0.0,
    val wrist: Double = 0.0,
    val neck: Double = 0.0,
    val backLength: Double = 0.0,
    val trouserLength: Double = 0.0,
    val thigh: Double = 0.0,
    val knee: Double = 0.0,
    val ankleHem: Double = 0.0,
    val crotchRise: Double = 0.0,
    val notes: String = "",
    val isSample: Boolean = false
)

@JsonClass(generateAdapter = true)
@Entity(
    tableName = "designs",
    foreignKeys = [
        ForeignKey(
            entity = ClientEntity::class,
            parentColumns = ["id"],
            childColumns = ["clientId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("clientId")]
)
data class DesignEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val clientId: Long,
    val title: String,
    val bodyType: String = "FEMALE",
    val garmentCut: String = "CAFTAN",
    val collarStyle: String = "MANDARIN",
    val sleeveStyle: String = "LONG",
    val buttonStyle: String = "GOLD_SFIFA",
    val pocketStyle: String = "HIDDEN",
    val lengthStyle: String = "FLOOR",
    val embroideryStyle: String = "ZOUAK_GOLD",
    val fabricColorHex: String = "#1B2A41",
    val fabricPattern: String = "SOLID",
    val fabricImageUri: String? = null,
    val strokesJson: String = "[]",
    val previewImagePath: String? = null,
    val tryOnPhotoPath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val isSample: Boolean = false
)

@JsonClass(generateAdapter = true)
@Entity(
    tableName = "orders",
    foreignKeys = [
        ForeignKey(
            entity = ClientEntity::class,
            parentColumns = ["id"],
            childColumns = ["clientId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("clientId")]
)
data class OrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val clientId: Long,
    val measurementId: Long? = null,
    val designId: Long? = null,
    val garmentType: String,
    val status: String = "IN_TAILORING",
    val fittingDate: Long? = null,
    val deliveryDate: Long,
    val fabricCost: Double = 0.0,
    val liningCost: Double = 0.0,
    val buttonsCost: Double = 0.0,
    val zippersCost: Double = 0.0,
    val threadCost: Double = 0.0,
    val embroideryCost: Double = 0.0,
    val laborCost: Double = 0.0,
    val sellingPrice: Double = 0.0,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val isSample: Boolean = false
) {
    val totalCost: Double
        get() = fabricCost + liningCost + buttonsCost + zippersCost + threadCost + embroideryCost + laborCost

    val profit: Double
        get() = sellingPrice - totalCost
}

@JsonClass(generateAdapter = true)
@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = ClientEntity::class,
            parentColumns = ["id"],
            childColumns = ["clientId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("clientId")]
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val clientId: Long,
    val orderId: Long? = null,
    val amount: Double,
    val paidAt: Long = System.currentTimeMillis(),
    val method: String = "CASH",
    val isDeposit: Boolean = false,
    val note: String = "",
    val isSample: Boolean = false
)

@JsonClass(generateAdapter = true)
@Entity(tableName = "catalog_models")
data class CatalogModelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String = "DRESS",
    val imagePath: String? = null,
    val designId: Long? = null,
    val description: String = "",
    val featuredOnHome: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val isSample: Boolean = false
)
