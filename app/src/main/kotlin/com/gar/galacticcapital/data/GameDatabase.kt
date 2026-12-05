package com.gar.galacticcapital.data

import android.content.Context
import android.util.AtomicFile
import java.io.File
import kotlinx.serialization.json.*
import androidx.room.*
import com.gar.galacticcapital.sim.engine.SimulationEngine
import com.gar.galacticcapital.sim.model.SimulationState
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "save_slots")
data class SaveSlotEntity(
    @PrimaryKey val slotId: String,
    val slotName: String,
    val galacticDateLabel: String,
    val garMarketCap: Double,
    val personalNetWorth: Double,
    val activeShipsCount: Int,
    val gameModeName: String,
    val updatedAtEpochMs: Long,
    val stateJson: String
)

@Dao
interface SaveSlotDao {
    @Query("SELECT * FROM save_slots ORDER BY updatedAtEpochMs DESC")
    fun observeAllSlots(): Flow<List<SaveSlotEntity>>

    @Query("SELECT * FROM save_slots ORDER BY updatedAtEpochMs DESC")
    suspend fun getAllSlotsOnce(): List<SaveSlotEntity>

    @Query("SELECT * FROM save_slots WHERE slotId = :slotId LIMIT 1")
    suspend fun getSlot(slotId: String): SaveSlotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(slot: SaveSlotEntity)

    @Query("DELETE FROM save_slots WHERE slotId = :slotId")
    suspend fun deleteSlot(slotId: String)
}

@Database(
    entities = [SaveSlotEntity::class],
    version = 1,
    exportSchema = false
)
abstract class GameDatabase : RoomDatabase() {
    abstract fun saveSlotDao(): SaveSlotDao

    companion object {
        @Volatile
        private var INSTANCE: GameDatabase? = null

        fun getInstance(context: Context): GameDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GameDatabase::class.java,
                    "gar_galactic_capital_empire.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

class GameRepository(private val dao: SaveSlotDao, private val context: Context) {
    private fun backupBeforeUpgrade(slot: SaveSlotEntity) {
        val original = SimulationEngine.json.parseToJsonElement(slot.stateJson).jsonObject
        val version = original["schemaVersion"]?.jsonPrimitive?.intOrNull ?: 1
        if (version >= 3) return
        val originalLlm = original["llmConfig"] as? JsonObject
        val redacted = if (originalLlm == null) original else JsonObject(
            original + ("llmConfig" to JsonObject(originalLlm - "apiKey" + ("enabled" to JsonPrimitive(false))))
        )
        val target = File(context.noBackupFilesDir, "save-upgrades/${slot.slotId.filter { it.isLetterOrDigit() || it == '_' }}-v$version.json")
        if (target.isFile) return
        val backup = AtomicFile(target)
        val output = backup.startWrite()
        try {
            output.write(redacted.toString().toByteArray(Charsets.UTF_8))
            backup.finishWrite(output)
        } catch (failure: Exception) {
            backup.failWrite(output)
            throw failure
        }
    }


    fun observeSaveSlots(): Flow<List<SaveSlotEntity>> = dao.observeAllSlots()

    suspend fun getAllSlots(): List<SaveSlotEntity> = dao.getAllSlotsOnce()

    suspend fun saveState(slotId: String, state: SimulationState) {
        val now = System.currentTimeMillis()
        val stamped = state.copy(lastSavedEpochMs = now)
        val json = SimulationEngine.exportToJson(stamped)
        val entity = SaveSlotEntity(
            slotId = slotId,
            slotName = stamped.saveSlotName,
            galacticDateLabel = stamped.date.formatGerman(),
            garMarketCap = stamped.garMarketCap(),
            personalNetWorth = stamped.personalTotalNetWorth(),
            activeShipsCount = stamped.ships.values.count { it.isPlayerControlled && it.status == com.gar.galacticcapital.sim.model.ShipStatus.ACTIVE },
            gameModeName = stamped.gameMode.labelDe,
            updatedAtEpochMs = now,
            stateJson = json
        )
        dao.upsert(entity)
    }

    suspend fun loadState(slotId: String): SimulationState? {
        val entity = dao.getSlot(slotId) ?: return null
        return runCatching {
            val state = SimulationEngine.importFromJson(entity.stateJson)
            backupBeforeUpgrade(entity)
            state
        }.getOrNull()
    }

    suspend fun deleteSlot(slotId: String) {
        dao.deleteSlot(slotId)
    }
}
