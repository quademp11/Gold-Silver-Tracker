package com.quademp11.goldsilvertracker.data.repository

import com.quademp11.goldsilvertracker.data.local.AlertHistoryDao
import com.quademp11.goldsilvertracker.data.local.AlertHistoryEntity
import com.quademp11.goldsilvertracker.data.local.AlertRuleDao
import com.quademp11.goldsilvertracker.data.local.AlertRuleEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface AlertRepository {
    fun observeRules(): Flow<List<AlertRuleEntity>>
    fun observeHistory(): Flow<List<AlertHistoryEntity>>
    suspend fun getEnabledRules(): List<AlertRuleEntity>
    suspend fun add(rule: AlertRuleEntity): Long
    suspend fun update(rule: AlertRuleEntity)
    suspend fun delete(id: Long)
    suspend fun recordHistory(entry: AlertHistoryEntity): Long
    suspend fun lastTriggeredAt(ruleId: Long): Long?
}

class RoomAlertRepository(
    private val ruleDao: AlertRuleDao,
    private val historyDao: AlertHistoryDao
) : AlertRepository {
    override fun observeRules(): Flow<List<AlertRuleEntity>> = ruleDao.observeAll()
    override fun observeHistory(): Flow<List<AlertHistoryEntity>> = historyDao.observeAll()
    override suspend fun getEnabledRules(): List<AlertRuleEntity> = ruleDao.getEnabled()
    override suspend fun add(rule: AlertRuleEntity): Long = ruleDao.insert(rule)
    override suspend fun update(rule: AlertRuleEntity) = ruleDao.update(rule)
    override suspend fun delete(id: Long) = ruleDao.deleteById(id)
    override suspend fun recordHistory(entry: AlertHistoryEntity): Long = historyDao.insert(entry)
    override suspend fun lastTriggeredAt(ruleId: Long): Long? = historyDao.lastTriggeredAt(ruleId)
}