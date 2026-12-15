package com.quademp11.goldsilvertracker.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AlertRuleDao {
    @Query("SELECT * FROM alert_rules ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<AlertRuleEntity>>

    @Query("SELECT * FROM alert_rules WHERE enabled = 1")
    suspend fun getEnabled(): List<AlertRuleEntity>

    @Query("SELECT * FROM alert_rules WHERE id = :id")
    suspend fun getById(id: Long): AlertRuleEntity?

    @Insert
    suspend fun insert(entity: AlertRuleEntity): Long

    @Update
    suspend fun update(entity: AlertRuleEntity)

    @Delete
    suspend fun delete(entity: AlertRuleEntity)

    @Query("DELETE FROM alert_rules WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface AlertHistoryDao {
    @Query("SELECT * FROM alert_history ORDER BY triggeredAt DESC")
    fun observeAll(): Flow<List<AlertHistoryEntity>>

    @Insert
    suspend fun insert(entity: AlertHistoryEntity): Long

    @Query("DELETE FROM alert_history")
    suspend fun clear()

    @Query("SELECT MAX(triggeredAt) FROM alert_history WHERE ruleId = :ruleId")
    suspend fun lastTriggeredAt(ruleId: Long): Long?
}