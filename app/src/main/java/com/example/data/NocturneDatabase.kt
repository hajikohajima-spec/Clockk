package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarms ORDER BY hour ASC, minute ASC, id ASC")
    fun observeAll(): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM alarms ORDER BY hour ASC, minute ASC, id ASC")
    suspend fun getAllOnce(): List<AlarmEntity>

    @Query("SELECT * FROM alarms WHERE id = :id LIMIT 1")
    suspend fun getById(id: Int): AlarmEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(alarm: AlarmEntity): Long

    @Update
    suspend fun update(alarm: AlarmEntity)

    @Delete
    suspend fun delete(alarm: AlarmEntity)

    @Query("DELETE FROM alarms WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("SELECT COUNT(*) FROM alarms")
    suspend fun count(): Int
}

@Dao
interface WorldCityDao {
    @Query("SELECT * FROM world_cities ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<WorldCityEntity>>

    @Query("SELECT * FROM world_cities ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllOnce(): List<WorldCityEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(city: WorldCityEntity): Long

    @Delete
    suspend fun delete(city: WorldCityEntity)

    @Query("DELETE FROM world_cities WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("SELECT COUNT(*) FROM world_cities")
    suspend fun count(): Int
}

@Database(
    entities = [AlarmEntity::class, WorldCityEntity::class],
    version = 1,
    exportSchema = false
)
abstract class NocturneDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao
    abstract fun worldCityDao(): WorldCityDao

    companion object {
        @Volatile
        private var INSTANCE: NocturneDatabase? = null

        fun getInstance(context: Context): NocturneDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NocturneDatabase::class.java,
                    "nocturne_clock.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
