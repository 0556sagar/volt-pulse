package io.github.voltpulse.battery

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.migration.Migration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

@Database(entities = [ChargingSession::class], version = 5, exportSchema = false)
abstract class BatteryDatabase : RoomDatabase() {
    abstract fun chargingSessionDao(): ChargingSessionDao

    companion object {
        @Volatile
        private var INSTANCE: BatteryDatabase? = null

        fun getDatabase(context: Context): BatteryDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    BatteryDatabase::class.java,
                    "voltpulse_db"
                ).addMigration(Migration(1, 2) { from, to ->
                    // Migration 1->2: add peak_temperature and peak_wattage
                }).addMigration(Migration(2, 3) { from, to ->
                    // Migration 2->3: add estimated_health
                }).addMigration(Migration(3, 4) { from, to ->
                    // Migration 3->4: add software_cycle_count
                }).addMigration(Migration(4, 5) { from, to ->
                    // Migration 4->5: add column structure
                }).build()
                INSTANCE = instance
            }
        }
    }
}