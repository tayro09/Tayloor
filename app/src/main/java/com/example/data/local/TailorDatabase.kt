package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ClientEntity::class,
        MeasurementEntity::class,
        DesignEntity::class,
        OrderEntity::class,
        PaymentEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class TailorDatabase : RoomDatabase() {
    abstract fun tailorDao(): TailorDao

    companion object {
        @Volatile
        private var INSTANCE: TailorDatabase? = null

        fun getInstance(context: Context): TailorDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    TailorDatabase::class.java,
                    "tailor_pro_db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
