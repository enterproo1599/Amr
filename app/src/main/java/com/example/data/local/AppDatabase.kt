package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    @Query("SELECT * FROM local_wirs ORDER BY updatedAtMillis DESC")
    fun observeWirs(): Flow<List<LocalWirEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWir(entity: LocalWirEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWirs(entities: List<LocalWirEntity>)

    @Query("SELECT * FROM local_soil_tests ORDER BY createdAtMillis DESC")
    fun observeSoilTests(): Flow<List<LocalSoilTestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSoilTest(entity: LocalSoilTestEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSoilTests(entities: List<LocalSoilTestEntity>)

    @Query("SELECT * FROM local_lab_tests ORDER BY createdAtMillis DESC")
    fun observeLabTests(): Flow<List<LocalLabTestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLabTest(entity: LocalLabTestEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLabTests(entities: List<LocalLabTestEntity>)

    @Query("SELECT * FROM local_delivery_sections ORDER BY date DESC")
    fun observeDeliverySections(): Flow<List<LocalDeliverySectionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDeliverySections(entities: List<LocalDeliverySectionEntity>)

    @Query("SELECT * FROM local_station_sheet ORDER BY roadCode, stationM ASC")
    fun observeStationSheetRows(): Flow<List<LocalStationSheetRowEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStationSheetRows(entities: List<LocalStationSheetRowEntity>)

    @Query("SELECT * FROM local_calibrations")
    fun observeCalibrations(): Flow<List<CalibrationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCalibration(entity: CalibrationEntity)

    @Query("SELECT * FROM sync_outbox ORDER BY createdAtMillis DESC")
    fun observeOutbox(): Flow<List<SyncOutboxEntity>>

    @Query("SELECT * FROM sync_outbox WHERE status = 'PENDING' ORDER BY createdAtMillis ASC")
    suspend fun getPendingOutbox(): List<SyncOutboxEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOutbox(item: SyncOutboxEntity)

    @Query("DELETE FROM sync_outbox WHERE idempotencyKey = :key")
    suspend fun deleteOutbox(key: String)

    @Query("SELECT * FROM local_audit_logs ORDER BY createdAtMillis DESC LIMIT 200")
    fun observeAuditLogs(): Flow<List<LocalAuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: LocalAuditLogEntity)

    @Query("SELECT * FROM local_proposals ORDER BY createdAtMillis DESC")
    fun observeProposals(): Flow<List<LocalProposalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProposal(proposal: LocalProposalEntity)

    @Query("SELECT * FROM local_team_messages ORDER BY createdAtMillis DESC LIMIT 200")
    fun observeTeamMessages(): Flow<List<LocalTeamMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTeamMessage(msg: LocalTeamMessageEntity)

    @Query("SELECT * FROM local_custom_roads ORDER BY code ASC")
    fun observeCustomRoads(): Flow<List<LocalCustomRoadEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomRoad(road: LocalCustomRoadEntity)

    @Query("DELETE FROM local_custom_roads WHERE code = :code")
    suspend fun deleteCustomRoad(code: String)
}

@Database(
    entities = [
        LocalWirEntity::class,
        LocalSoilTestEntity::class,
        LocalLabTestEntity::class,
        LocalDeliverySectionEntity::class,
        LocalStationSheetRowEntity::class,
        CalibrationEntity::class,
        SyncOutboxEntity::class,
        LocalAuditLogEntity::class,
        LocalProposalEntity::class,
        LocalTeamMessageEntity::class,
        LocalCustomRoadEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `local_proposals` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `userId` TEXT NOT NULL,
                        `authorName` TEXT NOT NULL,
                        `companyId` TEXT NOT NULL,
                        `rawTranscript` TEXT NOT NULL,
                        `structuredSummary` TEXT NOT NULL,
                        `targetRoadCode` TEXT NOT NULL,
                        `layerCode` TEXT NOT NULL,
                        `fromM` REAL NOT NULL,
                        `toM` REAL NOT NULL,
                        `status` TEXT NOT NULL,
                        `requiresCoreApproval` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `local_wirs` ADD COLUMN `photoUrisCsv` TEXT NOT NULL DEFAULT ''",
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `local_team_messages` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `userId` TEXT NOT NULL,
                        `senderName` TEXT NOT NULL,
                        `senderRole` TEXT NOT NULL,
                        `body` TEXT NOT NULL,
                        `roadCode` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `local_custom_roads` (
                        `code` TEXT NOT NULL PRIMARY KEY,
                        `primaryCompany` TEXT NOT NULL,
                        `lengthM` REAL NOT NULL,
                        `startM` REAL NOT NULL,
                        `endM` REAL NOT NULL,
                        `partsJson` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "al_rif_al_masry_qc.db",
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build().also { INSTANCE = it }
            }
        }
    }
}
