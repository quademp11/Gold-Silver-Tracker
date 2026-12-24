package com.quademp11.goldsilvertracker.backup

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.quademp11.goldsilvertracker.AppContainer
import com.quademp11.goldsilvertracker.data.local.AlertRuleDao
import com.quademp11.goldsilvertracker.data.local.AlertRuleEntity
import com.quademp11.goldsilvertracker.data.model.Purchase
import com.quademp11.goldsilvertracker.data.model.Sale
import com.quademp11.goldsilvertracker.overlay.OverlayPrefs
import androidx.room.withTransaction
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

enum class RestoreMode { REPLACE, MERGE }

class BackupManager(private val container: AppContainer) {

    private val gson: Gson = GsonBuilder().setPrettyPrinting().create()

    fun createBackup(): BackupData {
        val purchases = runBlocking { container.purchaseRepository.observePurchases().first() }
        val sales = runBlocking { container.saleRepository.observeSales().first() }
        val alertRules = runBlocking { container.alertRepository.observeRules().first() }
        val ctx = container.applicationContext
        val overlay = OverlayBackup(
            enabled = OverlayPrefs.isEnabled(ctx),
            mode = OverlayPrefs.mode(ctx).name,
            x = OverlayPrefs.position(ctx).first,
            y = OverlayPrefs.position(ctx).second,
            alpha = OverlayPrefs.alpha(ctx),
            size = OverlayPrefs.size(ctx),
            showGold = OverlayPrefs.showGold(ctx),
            showSilver = OverlayPrefs.showSilver(ctx),
            showPortfolio = OverlayPrefs.showPortfolio(ctx),
            showPl = OverlayPrefs.showPl(ctx),
            defaultExpanded = OverlayPrefs.defaultExpanded(ctx),
            market = OverlayPrefs.market(ctx).name,
            displayCurrency = OverlayPrefs.displayCurrency(ctx).name
        )
        return BackupData(
            schemaVersion = 1,
            createdAtEpochMillis = System.currentTimeMillis(),
            purchases = purchases,
            sales = sales,
            alertRules = alertRules,
            overlay = overlay,
            purchaseCount = purchases.size,
            saleCount = sales.size,
            alertCount = alertRules.size
        )
    }

    fun toJson(data: BackupData): String = gson.toJson(data)

    fun fromJson(json: String): BackupData? {
        return try {
            gson.fromJson(json, BackupData::class.java)
        } catch (e: Exception) {
            null
        }
    }

    fun validate(data: BackupData?): List<String> {
        val errors = mutableListOf<String>()
        if (data == null) { errors.add("Backup is null"); return errors }
        if (data.schemaVersion <= 0) errors.add("Invalid schema version")
        if (data.schemaVersion > 1) errors.add("Unsupported schema version")
        // duplicate ids
        val pIds = data.purchases.map { it.id }.filter { it != 0L }
        if (pIds.size != pIds.distinct().size) errors.add("Duplicate purchase IDs")
        val sIds = data.sales.map { it.id }.filter { it != 0L }
        if (sIds.size != sIds.distinct().size) errors.add("Duplicate sale IDs")
        val aIds = data.alertRules.map { it.id }.filter { it != 0L }
        if (aIds.size != aIds.distinct().size) errors.add("Duplicate alert IDs")
        // required fields sanity
        data.purchases.forEach { p ->
            if (p.quantityGrams <= 0.0) errors.add("Invalid purchase quantity")
            if (p.totalCost < 0.0) errors.add("Invalid purchase cost")
        }
        data.sales.forEach { s ->
            if (s.quantityGrams <= 0.0) errors.add("Invalid sale quantity")
        }
        return errors
    }

    suspend fun restore(data: BackupData, mode: RestoreMode): Result<Unit> {
        val errors = validate(data)
        if (errors.isNotEmpty()) return Result.failure(IllegalArgumentException(errors.joinToString("; ")))
        return try {
            container.database.withTransaction {
                if (mode == RestoreMode.REPLACE) {
                    container.purchaseRepository.observePurchases().first().forEach { container.purchaseRepository.delete(it.id) }
                    container.saleRepository.observeSales().first().forEach { container.saleRepository.delete(it.id) }
                    container.alertRepository.observeRules().first().forEach { container.alertRepository.delete(it.id) }
                }
                val existingP = container.purchaseRepository.observePurchases().first().map { it.id }.toSet()
                val existingS = container.saleRepository.observeSales().first().map { it.id }.toSet()
                val existingA = container.alertRepository.observeRules().first().map { it.id }.toSet()
                data.purchases.forEach { p ->
                    if (mode == RestoreMode.MERGE && p.id in existingP) return@forEach
                    container.purchaseRepository.add(p)
                }
                data.sales.forEach { s ->
                    if (mode == RestoreMode.MERGE && s.id in existingS) return@forEach
                    container.saleRepository.add(s)
                }
                data.alertRules.forEach { a ->
                    if (mode == RestoreMode.MERGE && a.id in existingA) return@forEach
                    container.alertRepository.add(a)
                }
                // overlay prefs
                val ctx = container.applicationContext
                OverlayPrefs.setEnabled(ctx, data.overlay.enabled)
                val mode = try { com.quademp11.goldsilvertracker.overlay.OverlayMode.valueOf(data.overlay.mode) } catch (e: Exception) { com.quademp11.goldsilvertracker.overlay.OverlayMode.OFF }
                OverlayPrefs.setMode(ctx, mode)
                OverlayPrefs.setPosition(ctx, data.overlay.x, data.overlay.y)
                OverlayPrefs.setAlpha(ctx, data.overlay.alpha)
                OverlayPrefs.setSize(ctx, data.overlay.size)
                OverlayPrefs.setShowGold(ctx, data.overlay.showGold)
                OverlayPrefs.setShowSilver(ctx, data.overlay.showSilver)
                OverlayPrefs.setShowPortfolio(ctx, data.overlay.showPortfolio)
                OverlayPrefs.setShowPl(ctx, data.overlay.showPl)
                OverlayPrefs.setDefaultExpanded(ctx, data.overlay.defaultExpanded)
                runCatching {
                    com.quademp11.goldsilvertracker.data.model.Market.valueOf(data.overlay.market)
                }.getOrNull()?.let { OverlayPrefs.setMarket(ctx, it) }
                runCatching {
                    com.quademp11.goldsilvertracker.data.model.Currency.valueOf(data.overlay.displayCurrency)
                }.getOrNull()?.let { OverlayPrefs.setDisplayCurrency(ctx, it) }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}