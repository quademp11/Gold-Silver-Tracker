package com.quademp11.goldsilvertracker.data.repository

import com.quademp11.goldsilvertracker.data.local.PurchaseDao
import com.quademp11.goldsilvertracker.data.local.toDomain
import com.quademp11.goldsilvertracker.data.local.toEntity
import com.quademp11.goldsilvertracker.data.model.Purchase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Read and write access to saved purchases. */
interface PurchaseRepository {
    fun observePurchases(): Flow<List<Purchase>>
    fun observePurchase(id: Long): Flow<Purchase?>
    suspend fun getPurchase(id: Long): Purchase?
    suspend fun add(purchase: Purchase): Long
    suspend fun update(purchase: Purchase)
    suspend fun delete(id: Long)
}

class RoomPurchaseRepository(
    private val dao: PurchaseDao
) : PurchaseRepository {

    override fun observePurchases(): Flow<List<Purchase>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun observePurchase(id: Long): Flow<Purchase?> =
        dao.observeById(id).map { it?.toDomain() }

    override suspend fun getPurchase(id: Long): Purchase? = dao.getById(id)?.toDomain()

    override suspend fun add(purchase: Purchase): Long = dao.insert(purchase.toEntity())

    override suspend fun update(purchase: Purchase) = dao.update(purchase.toEntity())

    override suspend fun delete(id: Long) = dao.deleteById(id)
}
