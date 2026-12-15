package com.quademp11.goldsilvertracker.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SaleDao {

    @Query("SELECT * FROM sales ORDER BY saleDateEpochDay DESC, id DESC")
    fun observeAll(): Flow<List<SaleEntity>>

    @Query("SELECT * FROM sales WHERE id = :id")
    fun observeById(id: Long): Flow<SaleEntity?>

    @Query("SELECT * FROM sales WHERE id = :id")
    suspend fun getById(id: Long): SaleEntity?

    @Query("SELECT * FROM sales WHERE transactionId = :transactionId")
    suspend fun getByTransactionId(transactionId: String): SaleEntity?

    @Insert
    suspend fun insert(entity: SaleEntity): Long

    @Update
    suspend fun update(entity: SaleEntity)

    @Query("DELETE FROM sales WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM sales")
    suspend fun count(): Int
}
