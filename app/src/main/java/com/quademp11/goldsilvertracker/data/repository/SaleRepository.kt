package com.quademp11.goldsilvertracker.data.repository

import com.quademp11.goldsilvertracker.data.local.SaleDao
import com.quademp11.goldsilvertracker.data.local.toDomain
import com.quademp11.goldsilvertracker.data.local.toEntity
import com.quademp11.goldsilvertracker.data.model.Sale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Read and write access to saved sales. Purchases stay in their own table. */
interface SaleRepository {
    fun observeSales(): Flow<List<Sale>>
    fun observeSale(id: Long): Flow<Sale?>
    suspend fun getSale(id: Long): Sale?
    suspend fun add(sale: Sale): Long
    suspend fun update(sale: Sale)
    suspend fun delete(id: Long)
}

class RoomSaleRepository(
    private val dao: SaleDao
) : SaleRepository {

    override fun observeSales(): Flow<List<Sale>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun observeSale(id: Long): Flow<Sale?> =
        dao.observeById(id).map { it?.toDomain() }

    override suspend fun getSale(id: Long): Sale? = dao.getById(id)?.toDomain()

    override suspend fun add(sale: Sale): Long = dao.insert(sale.toEntity())

    override suspend fun update(sale: Sale) = dao.update(sale.toEntity())

    override suspend fun delete(id: Long) = dao.deleteById(id)
}
