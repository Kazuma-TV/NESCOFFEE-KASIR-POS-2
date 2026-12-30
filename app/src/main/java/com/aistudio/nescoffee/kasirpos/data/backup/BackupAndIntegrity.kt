package com.aistudio.nescoffee.kasirpos.data.backup

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.room.withTransaction
import com.aistudio.nescoffee.kasirpos.BuildConfig
import com.aistudio.nescoffee.kasirpos.data.db.entity.CashLedgerEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.CashierSessionEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.CategoryEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.DailyCloseEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.DefaultRecipeItemEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.EmployeeEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.ExpenseEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.FundSource
import com.aistudio.nescoffee.kasirpos.data.db.entity.IngredientEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.MenuDefaultRecipeExclusionEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.MenuItemEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.MenuPromoGroupEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.MenuRecipeItemEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.OrderEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.OrderItemEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.PaymentMethod
import com.aistudio.nescoffee.kasirpos.data.db.entity.PayrollRecordEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.PayrollScheme
import com.aistudio.nescoffee.kasirpos.data.db.entity.PayrollStatus
import com.aistudio.nescoffee.kasirpos.data.db.entity.PromoEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.PromoGroupEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.RecipeOverrideMode
import com.aistudio.nescoffee.kasirpos.data.db.entity.StockMovementEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.VariantGroupEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.VariantOptionEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.VoiceClipEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.VoicePackEntity
import com.aistudio.nescoffee.kasirpos.data.repository.PosRepository
import com.aistudio.nescoffee.kasirpos.data.settings.AppSettings
import com.aistudio.nescoffee.kasirpos.data.settings.SettingsRepository
import com.aistudio.nescoffee.kasirpos.domain.QrisPayloadProcessor
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@JsonClass(generateAdapter = true)
data class BackupPayload(
    val schemaVersion: Int = 6,
    val appVersion: String = BuildConfig.VERSION_NAME,
    val exportedAt: Long = System.currentTimeMillis(),
    val storeName: String = "Nescaffee Kasir",
    val qrisStaticPayload: String = "",
    val qrisMerchantLabel: String = "",
    val customGradientTemplatesJson: String = "[]",
    val activeCustomGradientId: String = "",
    val qrisPhrasePresetsJson: String = "[]",
    val qrisActivePhrasePresetId: String = "",
    val qrisPhraseRandomEnabled: Boolean = false,
    val qrisCustomVoiceTokensJson: String = "[]",
    val qrisVoiceScriptMetaJson: String = "{}",
    val qrisVoiceSequenceJson: String = "[]",
    val cardGlassBlurIntensity: Float? = null,
    val sidebarCardBlurIntensity: Float? = null,
    val categories: List<CategoryBackup> = emptyList(),
    val menuItems: List<MenuItemBackup> = emptyList(),
    val variantGroups: List<VariantGroupBackup> = emptyList(),
    val variantOptions: List<VariantOptionBackup> = emptyList(),
    val ingredients: List<IngredientBackup> = emptyList(),
    val recipes: List<RecipeBackup> = emptyList(),
    val defaultRecipeItems: List<DefaultRecipeItemBackup> = emptyList(),
    val menuDefaultRecipeExclusions: List<MenuDefaultRecipeExclusionBackup> = emptyList(),
    val promoGroups: List<PromoGroupBackup> = emptyList(),
    val menuPromoGroups: List<MenuPromoGroupBackup> = emptyList(),
    val orders: List<OrderBackup> = emptyList(),
    val orderItems: List<OrderItemBackup> = emptyList(),
    val stockMovements: List<StockMoveBackup> = emptyList(),
    val cashLedger: List<CashBackup> = emptyList(),
    val cashierSessions: List<CashierSessionBackup> = emptyList(),
    val expenses: List<ExpenseBackup> = emptyList(),
    val dailyCloses: List<DailyCloseBackup> = emptyList(),
    val promos: List<PromoBackup> = emptyList(),
    val employees: List<EmployeeBackup> = emptyList(),
    val payrollRecords: List<PayrollBackup> = emptyList(),
    val voicePacks: List<VoicePackBackup> = emptyList(),
    val voiceClips: List<VoiceClipBackup> = emptyList()
)

@JsonClass(generateAdapter = true) data class CategoryBackup(val id: Long, val name: String, val sortOrder: Int, val isActive: Boolean)
@JsonClass(generateAdapter = true) data class MenuItemBackup(val id: Long, val categoryId: Long?, val name: String, val price: Long, val costEstimate: Long, val imagePath: String?, val description: String, val sortOrder: Int, val isActive: Boolean)
@JsonClass(generateAdapter = true) data class VariantGroupBackup(val id: Long, val menuItemId: Long, val name: String, val isRequired: Boolean = false, val maxSelect: Int = 1, val sortOrder: Int = 0)
@JsonClass(generateAdapter = true) data class VariantOptionBackup(val id: Long, val groupId: Long, val name: String, val priceDelta: Long = 0L, val costDelta: Long = 0L, val ingredientId: Long? = null, val ingredientQtyDelta: Double = 0.0, val isDefault: Boolean = false, val sortOrder: Int = 0)
@JsonClass(generateAdapter = true) data class IngredientBackup(val id: Long, val name: String, val unit: String, val currentStock: Double, val minStock: Double, val unitCost: Long, val avgCostPerUnit: Double, val lastPurchasePrice: Long, val isActive: Boolean)
@JsonClass(generateAdapter = true) data class RecipeBackup(val id: Long, val menuItemId: Long, val ingredientId: Long, val variantOptionId: Long? = null, val quantity: Double, val overrideMode: String = RecipeOverrideMode.OVERRIDE)
@JsonClass(generateAdapter = true) data class DefaultRecipeItemBackup(val id: Long, val ingredientId: Long, val quantity: Double, val isActive: Boolean = true, val sortOrder: Int = 0, val createdAt: Long = 0L)
@JsonClass(generateAdapter = true) data class MenuDefaultRecipeExclusionBackup(val menuItemId: Long, val defaultRecipeItemId: Long)
@JsonClass(generateAdapter = true) data class PromoGroupBackup(val id: Long, val name: String, val sortOrder: Int = 0, val createdAt: Long = 0L)
@JsonClass(generateAdapter = true) data class MenuPromoGroupBackup(val menuItemId: Long, val promoGroupId: Long)
@JsonClass(generateAdapter = true) data class OrderBackup(
    val id: Long, val queueNumber: Int, val dayKey: String, val status: String, val paymentMethod: String,
    val subtotal: Long, val discountAmount: Long, val promoId: Long?, val promoName: String?, val total: Long,
    val paidAmount: Long, val changeAmount: Long, val cashPaidAmount: Long = 0L, val qrisPaidAmount: Long = 0L,
    val hppTotal: Long, val cupCount: Int, val customerName: String, val note: String,
    val createdAt: Long, val updatedAt: Long, val completedAt: Long?
)
@JsonClass(generateAdapter = true) data class OrderItemBackup(
    val id: Long, val orderId: Long, val menuItemId: Long?, val itemName: String, val variantSummary: String,
    val unitPrice: Long, val unitHpp: Long, val quantity: Int, val lineTotal: Long, val lineHpp: Long,
    val note: String, val variantOptionIdsCsv: String, val isPromoFree: Boolean = false
)
@JsonClass(generateAdapter = true) data class StockMoveBackup(val id: Long, val ingredientId: Long, val ingredientName: String, val type: String, val deltaQty: Double, val stockAfter: Double, val purchaseTotal: Long, val unitCostAfter: Double, val relatedOrderId: Long?, val note: String, val createdAt: Long)
@JsonClass(generateAdapter = true) data class CashBackup(val id: Long, val dayKey: String, val type: String, val source: String, val amount: Long, val note: String, val relatedOrderId: Long?, val createdAt: Long, val relatedPayrollId: Long? = null)
@JsonClass(generateAdapter = true) data class CashierSessionBackup(val id: Long, val dayKey: String, val openingCash: Long, val openedAt: Long = 0L, val updatedAt: Long = 0L, val note: String = "")
@JsonClass(generateAdapter = true) data class ExpenseBackup(val id: Long, val dayKey: String, val category: String, val title: String, val source: String, val amount: Long, val note: String, val createdAt: Long)
@JsonClass(generateAdapter = true) data class DailyCloseBackup(
    val id: Long, val dayKey: String, val openedAt: Long, val closedAt: Long, val openingCash: Long,
    val cashRevenue: Long, val qrisRevenue: Long, val totalCups: Int, val totalExpenses: Long,
    val expectedCash: Long, val actualCash: Long, val cashDifference: Long, val totalHpp: Long,
    val estimatedNetProfit: Long, val note: String,
    val postedCashDelta: Long = 0L, val postedQrisDelta: Long = 0L, val orderCountAtClose: Int = 0
)
@JsonClass(generateAdapter = true) data class PromoBackup(
    val id: Long, val name: String, val type: String, val value: Long, val buyQty: Int, val freeQty: Int,
    val minSpend: Long, val maxDiscount: Long, val targetCategoryId: Long?, val targetMenuItemId: Long?,
    val buyPromoGroupId: Long? = null, val freePromoGroupId: Long? = null,
    val isActive: Boolean, val note: String, val createdAt: Long
)
@JsonClass(generateAdapter = true) data class EmployeeBackup(val id: Long, val name: String, val role: String, val phone: String, val scheme: String, val baseSalary: Long, val percentRate: Double, val bonusTargetRevenue: Long, val bonusAmount: Long, val isActive: Boolean, val note: String, val createdAt: Long, val startWorkDate: String? = null)
@JsonClass(generateAdapter = true) data class PayrollBackup(
    val id: Long, val employeeId: Long, val employeeName: String, val periodLabel: String, val startMillis: Long, val endMillis: Long,
    val revenueBase: Long, val profitBase: Long, val basePay: Long, val commissionPay: Long, val bonusPay: Long,
    val kasbonDeduction: Long, val totalPay: Long, val fundSource: String, val status: String, val note: String, val createdAt: Long,
    val checkedDayKeysCsv: String = "", val totalDaysInPeriod: Int = 0, val checkedDaysCount: Int = 0,
    val roundingMode: String = "TANPA", val roundingStep: Long = 0L, val roundingDelta: Long = 0L,
    val manualBonusAmount: Long = 0L, val bonusNote: String = "", val deductionNote: String = "",
    val paidAt: Long? = null, val updatedAt: Long = 0L
)
@JsonClass(generateAdapter = true) data class VoicePackBackup(
    val id: String, val name: String, val description: String = "", val chimeVariantId: String = "koin_masuk",
    val pitch: Float = 1.0f, val speed: Float = 1.0f, val tokenGapMs: Int = 60,
    val phrasePrefix: String = "pembuka", val phraseSuffix: String = "masuk",
    val isBuiltIn: Boolean = true, val isActive: Boolean = false, val updatedAt: Long = 0L
)
@JsonClass(generateAdapter = true) data class VoiceClipBackup(val id: Long, val packId: String, val tokenKey: String, val filePath: String, val durationMs: Long = 0L, val updatedAt: Long = 0L)

object BackupSerializer {
    private val moshi: Moshi = Moshi.Builder().build()
    private val adapter = moshi.adapter(BackupPayload::class.java)

    fun toJson(payload: BackupPayload): String = adapter.toJson(payload)

    fun fromJson(json: String): BackupPayload {
        val parsed = adapter.fromJson(json) ?: error("Format file backup tidak valid.")
        if (parsed.schemaVersion <= 0) error("Versi skema backup tidak dikenali.")
        return parsed
    }

    fun toZipBytes(payload: BackupPayload): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("nescoffee_backup.json"))
            zos.write(toJson(payload).toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }
        return baos.toByteArray()
    }

    fun fromZipOrJsonBytes(bytes: ByteArray): BackupPayload {
        val isZip = bytes.size >= 2 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()
        val json = if (isZip) {
            ZipInputStream(bytes.inputStream()).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (entry.name.endsWith(".json", ignoreCase = true)) {
                        return@use zis.readBytes().toString(Charsets.UTF_8)
                    }
                    entry = zis.nextEntry
                }
                error("Arsip ZIP tidak berisi file JSON backup.")
            }
        } else {
            bytes.toString(Charsets.UTF_8)
        }
        return fromJson(json)
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }
}

@Immutable
data class SnapshotInfo(val name: String, val path: String, val sizeBytes: Long, val modifiedAt: Long)

object LocalBackupManager {
    private const val MAX_SNAPSHOTS = 3

    private fun snapshotDir(context: Context): File = File(context.filesDir, "snapshots").apply { mkdirs() }

    suspend fun buildPayload(repository: PosRepository, settings: AppSettings): BackupPayload = withContext(Dispatchers.IO) {
        val db = repository.database()
        BackupPayload(
            schemaVersion = 6,
            appVersion = BuildConfig.VERSION_NAME,
            exportedAt = System.currentTimeMillis(),
            storeName = settings.storeName,
            qrisStaticPayload = settings.qrisStaticPayload,
            qrisMerchantLabel = settings.qrisMerchantLabel,
            customGradientTemplatesJson = settings.customGradientTemplatesJson,
            activeCustomGradientId = settings.activeCustomGradientId,
            qrisPhrasePresetsJson = settings.qrisPhrasePresetsJson,
            qrisActivePhrasePresetId = settings.qrisActivePhrasePresetId,
            qrisPhraseRandomEnabled = settings.qrisPhraseRandomEnabled,
            qrisCustomVoiceTokensJson = settings.qrisCustomVoiceTokensJson,
            qrisVoiceScriptMetaJson = settings.qrisVoiceScriptMetaJson,
            qrisVoiceSequenceJson = settings.qrisVoiceSequenceJson,
            cardGlassBlurIntensity = settings.cardGlassBlurIntensity.coerceIn(0f, 1f),
            sidebarCardBlurIntensity = settings.sidebarCardBlurIntensity.coerceIn(0f, 1f),
            categories = db.catalogDao().getAllCategories().map { CategoryBackup(it.id, it.name, it.sortOrder, it.isActive) },
            menuItems = db.catalogDao().getAllMenuItems().map { MenuItemBackup(it.id, it.categoryId, it.name, it.price, it.costEstimate, it.imagePath, it.description, it.sortOrder, it.isActive) },
            variantGroups = db.catalogDao().getAllVariantGroups().map { VariantGroupBackup(it.id, it.menuItemId, it.name, it.isRequired, it.maxSelect, it.sortOrder) },
            variantOptions = db.catalogDao().getAllVariantOptions().map { VariantOptionBackup(it.id, it.groupId, it.name, it.priceDelta, it.costDelta, it.ingredientId, it.ingredientQtyDelta, it.isDefault, it.sortOrder) },
            ingredients = db.catalogDao().getAllIngredients().map { IngredientBackup(it.id, it.name, it.unit, it.currentStock, it.minStock, it.unitCost, it.avgCostPerUnit, it.lastPurchasePrice, it.isActive) },
            recipes = db.catalogDao().getAllRecipeItems().map { RecipeBackup(it.id, it.menuItemId, it.ingredientId, it.variantOptionId, it.quantity, RecipeOverrideMode.normalize(it.overrideMode)) },
            defaultRecipeItems = db.catalogDao().getAllDefaultRecipeItems().map { DefaultRecipeItemBackup(it.id, it.ingredientId, it.quantity, it.isActive, it.sortOrder, it.createdAt) },
            menuDefaultRecipeExclusions = db.catalogDao().getAllMenuDefaultRecipeExclusions().map { MenuDefaultRecipeExclusionBackup(it.menuItemId, it.defaultRecipeItemId) },
            promoGroups = db.catalogDao().getAllPromoGroups().map { PromoGroupBackup(it.id, it.name, it.sortOrder, it.createdAt) },
            menuPromoGroups = db.catalogDao().getAllMenuPromoGroups().map { MenuPromoGroupBackup(it.menuItemId, it.promoGroupId) },
            orders = db.salesDao().getAllOrders().map { OrderBackup(it.id, it.queueNumber, it.dayKey, it.status, it.paymentMethod, it.subtotal, it.discountAmount, it.promoId, it.promoName, it.total, it.paidAmount, it.changeAmount, it.cashPaidAmount, it.qrisPaidAmount, it.hppTotal, it.cupCount, it.customerName, it.note, it.createdAt, it.updatedAt, it.completedAt) },
            orderItems = db.salesDao().getAllOrderItems().map { OrderItemBackup(it.id, it.orderId, it.menuItemId, it.itemName, it.variantSummary, it.unitPrice, it.unitHpp, it.quantity, it.lineTotal, it.lineHpp, it.note, it.variantOptionIdsCsv, it.isPromoFree) },
            stockMovements = db.salesDao().getAllStockMovements().map { StockMoveBackup(it.id, it.ingredientId, it.ingredientName, it.type, it.deltaQty, it.stockAfter, it.purchaseTotal, it.unitCostAfter, it.relatedOrderId, it.note, it.createdAt) },
            cashLedger = db.operationsDao().getAllCashLedger().map { CashBackup(it.id, it.dayKey, it.type, it.source, it.amount, it.note, it.relatedOrderId, it.createdAt, it.relatedPayrollId) },
            cashierSessions = db.operationsDao().getAllCashierSessions().map { CashierSessionBackup(it.id, it.dayKey, it.openingCash, it.openedAt, it.updatedAt, it.note) },
            expenses = db.operationsDao().getAllExpenses().map { ExpenseBackup(it.id, it.dayKey, it.category, it.title, it.source, it.amount, it.note, it.createdAt) },
            dailyCloses = db.operationsDao().getAllDailyCloses().map { DailyCloseBackup(it.id, it.dayKey, it.openedAt, it.closedAt, it.openingCash, it.cashRevenue, it.qrisRevenue, it.totalCups, it.totalExpenses, it.expectedCash, it.actualCash, it.cashDifference, it.totalHpp, it.estimatedNetProfit, it.note, it.postedCashDelta, it.postedQrisDelta, it.orderCountAtClose) },
            promos = db.operationsDao().getAllPromos().map { PromoBackup(it.id, it.name, it.type, it.value, it.buyQty, it.freeQty, it.minSpend, it.maxDiscount, it.targetCategoryId, it.targetMenuItemId, it.buyPromoGroupId, it.freePromoGroupId, it.isActive, it.note, it.createdAt) },
            employees = db.payrollDao().getAllEmployees().map { EmployeeBackup(it.id, it.name, it.role, it.phone, it.scheme, it.baseSalary, it.percentRate, it.bonusTargetRevenue, it.bonusAmount, it.isActive, it.note, it.createdAt, it.startWorkDate) },
            payrollRecords = db.payrollDao().getAllPayrollRecords().map { PayrollBackup(it.id, it.employeeId, it.employeeName, it.periodLabel, it.startMillis, it.endMillis, it.revenueBase, it.profitBase, it.basePay, it.commissionPay, it.bonusPay, it.kasbonDeduction, it.totalPay, it.fundSource, it.status, it.note, it.createdAt, it.checkedDayKeysCsv, it.totalDaysInPeriod, it.checkedDaysCount, it.roundingMode, it.roundingStep, it.roundingDelta, it.manualBonusAmount, it.bonusNote, it.deductionNote, it.paidAt, it.updatedAt) },
            voicePacks = db.voicePackDao().getAllVoicePacks().map { VoicePackBackup(it.id, it.name, it.description, it.chimeVariantId, it.pitch, it.speed, it.tokenGapMs, it.phrasePrefix, it.phraseSuffix, it.isBuiltIn, it.isActive, it.updatedAt) },
            voiceClips = db.voicePackDao().getAllClips().map { VoiceClipBackup(it.id, it.packId, it.tokenKey, it.filePath, it.durationMs, it.updatedAt) }
        )
    }

    suspend fun createSnapshot(context: Context, repository: PosRepository, settingsRepo: SettingsRepository): Result<SnapshotInfo> =
        withContext(Dispatchers.IO) {
            runCatching {
                val settings = settingsRepo.getCurrent()
                val payload = buildPayload(repository, settings)
                val bytes = BackupSerializer.toZipBytes(payload)
                val dir = snapshotDir(context)
                val file = File(dir, "snapshot_${System.currentTimeMillis()}.zip")
                FileOutputStream(file).use { it.write(bytes) }
                dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(MAX_SNAPSHOTS)?.forEach { it.delete() }
                settingsRepo.update { it.copy(lastBackupAt = System.currentTimeMillis()) }
                SnapshotInfo(file.name, file.absolutePath, file.length(), file.lastModified())
            }
        }

    fun listSnapshots(context: Context): List<SnapshotInfo> =
        snapshotDir(context).listFiles()
            ?.filter { it.isFile && it.name.endsWith(".zip") }
            ?.sortedByDescending { it.lastModified() }
            ?.map { SnapshotInfo(it.name, it.absolutePath, it.length(), it.lastModified()) }
            .orEmpty()

    suspend fun exportToUri(context: Context, uri: Uri, repository: PosRepository, settingsRepo: SettingsRepository): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val settings = settingsRepo.getCurrent()
                val bytes = BackupSerializer.toZipBytes(buildPayload(repository, settings))
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                    ?: error("Tidak dapat menulis ke lokasi yang dipilih.")
                settingsRepo.update { it.copy(lastBackupAt = System.currentTimeMillis()) }
            }
        }

    suspend fun restoreFromUri(context: Context, uri: Uri, repository: PosRepository, settingsRepo: SettingsRepository): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("Tidak dapat membaca file backup.")
                restoreFromBytes(bytes, repository, settingsRepo)
            }
        }

    suspend fun restoreFromFile(file: File, repository: PosRepository, settingsRepo: SettingsRepository): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching { restoreFromBytes(file.readBytes(), repository, settingsRepo) }
        }

    suspend fun restoreFromBytes(bytes: ByteArray, repository: PosRepository, settingsRepo: SettingsRepository): Int {
        val payload = BackupSerializer.fromZipOrJsonBytes(bytes)
        val db = repository.database()
        db.withTransaction {
            repository.resetAllData()
            payload.categories.forEach { db.catalogDao().upsertCategory(CategoryEntity(it.id, it.name, it.sortOrder, it.isActive)) }
            payload.menuItems.forEach { db.catalogDao().upsertMenuItem(MenuItemEntity(it.id, it.categoryId, it.name, it.price, it.costEstimate, it.imagePath, it.description, it.sortOrder, it.isActive)) }
            payload.variantGroups.forEach { db.catalogDao().upsertVariantGroup(VariantGroupEntity(it.id, it.menuItemId, it.name, it.isRequired, it.maxSelect, it.sortOrder)) }
            payload.variantOptions.forEach { db.catalogDao().upsertVariantOption(VariantOptionEntity(it.id, it.groupId, it.name, it.priceDelta, it.costDelta, it.ingredientId, it.ingredientQtyDelta, it.isDefault, it.sortOrder)) }
            payload.ingredients.forEach { db.catalogDao().upsertIngredient(IngredientEntity(it.id, it.name, it.unit, it.currentStock, it.minStock, it.unitCost, it.avgCostPerUnit, it.lastPurchasePrice, it.isActive)) }
            payload.recipes.forEach { db.catalogDao().upsertRecipeItem(MenuRecipeItemEntity(it.id, it.menuItemId, it.ingredientId, it.variantOptionId, it.quantity, RecipeOverrideMode.normalize(it.overrideMode))) }
            payload.defaultRecipeItems.forEach { db.catalogDao().upsertDefaultRecipeItem(DefaultRecipeItemEntity(it.id, it.ingredientId, it.quantity, it.isActive, it.sortOrder, if (it.createdAt > 0L) it.createdAt else System.currentTimeMillis())) }
            payload.menuDefaultRecipeExclusions.forEach { db.catalogDao().insertMenuDefaultRecipeExclusion(MenuDefaultRecipeExclusionEntity(it.menuItemId, it.defaultRecipeItemId)) }
            payload.promoGroups.forEach { db.catalogDao().upsertPromoGroup(PromoGroupEntity(it.id, it.name, it.sortOrder, if (it.createdAt > 0L) it.createdAt else System.currentTimeMillis())) }
            payload.menuPromoGroups.forEach { db.catalogDao().insertMenuPromoGroup(MenuPromoGroupEntity(it.menuItemId, it.promoGroupId)) }
            payload.orders.forEach {
                val cashPart = if (it.cashPaidAmount == 0L && it.qrisPaidAmount == 0L && it.paymentMethod == PaymentMethod.TUNAI) it.total else it.cashPaidAmount
                val qrisPart = if (it.cashPaidAmount == 0L && it.qrisPaidAmount == 0L && it.paymentMethod == PaymentMethod.QRIS) it.total else it.qrisPaidAmount
                db.salesDao().insertOrder(OrderEntity(it.id, it.queueNumber, it.dayKey, it.status, it.paymentMethod, it.subtotal, it.discountAmount, it.promoId, it.promoName, it.total, it.paidAmount, it.changeAmount, cashPart, qrisPart, it.hppTotal, it.cupCount, it.customerName, it.note, it.createdAt, it.updatedAt, it.completedAt))
            }
            db.salesDao().insertOrderItems(payload.orderItems.map { OrderItemEntity(it.id, it.orderId, it.menuItemId, it.itemName, it.variantSummary, it.unitPrice, it.unitHpp, it.quantity, it.lineTotal, it.lineHpp, it.note, it.variantOptionIdsCsv, it.isPromoFree) })
            payload.stockMovements.forEach { db.salesDao().insertStockMovement(StockMovementEntity(it.id, it.ingredientId, it.ingredientName, it.type, it.deltaQty, it.stockAfter, it.purchaseTotal, it.unitCostAfter, it.relatedOrderId, it.note, it.createdAt)) }
            payload.cashLedger.forEach { db.operationsDao().upsertCashLedger(CashLedgerEntity(it.id, it.dayKey, it.type, FundSource.normalize(it.source), it.amount, it.note, it.relatedOrderId, it.createdAt, it.relatedPayrollId)) }
            payload.cashierSessions.forEach { db.operationsDao().upsertCashierSession(CashierSessionEntity(it.id, it.dayKey, it.openingCash, if (it.openedAt > 0L) it.openedAt else System.currentTimeMillis(), if (it.updatedAt > 0L) it.updatedAt else System.currentTimeMillis(), it.note)) }
            payload.expenses.forEach { db.operationsDao().upsertExpense(ExpenseEntity(it.id, it.dayKey, it.category, it.title, FundSource.normalize(it.source), it.amount, it.note, it.createdAt)) }
            payload.dailyCloses.forEach { db.operationsDao().upsertDailyClose(DailyCloseEntity(it.id, it.dayKey, it.openedAt, it.closedAt, it.openingCash, it.cashRevenue, it.qrisRevenue, it.totalCups, it.totalExpenses, it.expectedCash, it.actualCash, it.cashDifference, it.totalHpp, it.estimatedNetProfit, it.note, it.postedCashDelta, it.postedQrisDelta, it.orderCountAtClose)) }
            payload.promos.forEach { db.operationsDao().upsertPromo(PromoEntity(it.id, it.name, it.type, it.value, it.buyQty, it.freeQty, it.minSpend, it.maxDiscount, it.targetCategoryId, it.targetMenuItemId, it.buyPromoGroupId, it.freePromoGroupId, it.isActive, it.note, it.createdAt)) }
            payload.employees.forEach { db.payrollDao().upsertEmployee(EmployeeEntity(it.id, it.name, it.role, it.phone, PayrollScheme.normalize(it.scheme), it.baseSalary, it.percentRate, it.bonusTargetRevenue, it.bonusAmount, it.isActive, it.note, it.createdAt, it.startWorkDate)) }
            payload.payrollRecords.forEach {
                val normStatus = PayrollStatus.normalize(it.status)
                val paidTimestamp = if (PayrollStatus.isPaid(normStatus)) (it.paidAt ?: it.createdAt) else null
                db.payrollDao().upsertPayrollRecord(
                    PayrollRecordEntity(
                        id = it.id, employeeId = it.employeeId, employeeName = it.employeeName,
                        periodLabel = it.periodLabel, startMillis = it.startMillis, endMillis = it.endMillis,
                        revenueBase = it.revenueBase, profitBase = it.profitBase, basePay = it.basePay,
                        commissionPay = it.commissionPay, bonusPay = it.bonusPay, kasbonDeduction = it.kasbonDeduction,
                        totalPay = it.totalPay, fundSource = FundSource.normalize(it.fundSource), status = normStatus,
                        note = it.note, createdAt = it.createdAt, checkedDayKeysCsv = it.checkedDayKeysCsv,
                        totalDaysInPeriod = it.totalDaysInPeriod, checkedDaysCount = it.checkedDaysCount,
                        roundingMode = it.roundingMode.ifBlank { "TANPA" }, roundingStep = it.roundingStep,
                        roundingDelta = it.roundingDelta, manualBonusAmount = it.manualBonusAmount,
                        bonusNote = it.bonusNote, deductionNote = it.deductionNote,
                        paidAt = paidTimestamp, updatedAt = if (it.updatedAt > 0L) it.updatedAt else it.createdAt
                    )
                )
            }
            payload.voicePacks.forEach { db.voicePackDao().upsertVoicePack(VoicePackEntity(it.id, it.name, it.description, it.chimeVariantId, it.pitch, it.speed, it.tokenGapMs, it.phrasePrefix, it.phraseSuffix, it.isBuiltIn, it.isActive, it.updatedAt)) }
            payload.voiceClips.forEach { db.voicePackDao().upsertClip(VoiceClipEntity(it.id, it.packId, it.tokenKey, it.filePath, it.durationMs, it.updatedAt)) }
        }
        settingsRepo.update {
            it.copy(
                storeName = payload.storeName.ifBlank { it.storeName },
                qrisStaticPayload = payload.qrisStaticPayload.ifBlank { it.qrisStaticPayload },
                qrisMerchantLabel = payload.qrisMerchantLabel.ifBlank { it.qrisMerchantLabel },
                customGradientTemplatesJson = if (payload.schemaVersion >= 5) payload.customGradientTemplatesJson.ifBlank { "[]" } else it.customGradientTemplatesJson,
                activeCustomGradientId = if (payload.schemaVersion >= 5) payload.activeCustomGradientId else it.activeCustomGradientId,
                qrisPhrasePresetsJson = if (payload.schemaVersion >= 5) payload.qrisPhrasePresetsJson.ifBlank { "[]" } else it.qrisPhrasePresetsJson,
                qrisActivePhrasePresetId = if (payload.schemaVersion >= 5) payload.qrisActivePhrasePresetId else it.qrisActivePhrasePresetId,
                qrisPhraseRandomEnabled = if (payload.schemaVersion >= 5) payload.qrisPhraseRandomEnabled else it.qrisPhraseRandomEnabled,
                qrisCustomVoiceTokensJson = if (payload.schemaVersion >= 5) payload.qrisCustomVoiceTokensJson.ifBlank { "[]" } else it.qrisCustomVoiceTokensJson,
                qrisVoiceScriptMetaJson = if (payload.schemaVersion >= 5) payload.qrisVoiceScriptMetaJson.ifBlank { "{}" } else it.qrisVoiceScriptMetaJson,
                qrisVoiceSequenceJson = if (payload.schemaVersion >= 5) payload.qrisVoiceSequenceJson.ifBlank { "[]" } else it.qrisVoiceSequenceJson,
                cardGlassBlurIntensity = payload.cardGlassBlurIntensity?.coerceIn(0f, 1f) ?: it.glassBlurIntensity,
                sidebarCardBlurIntensity = payload.sidebarCardBlurIntensity?.coerceIn(0f, 1f) ?: it.sidebarGlassBlurIntensity
            )
        }
        return payload.orders.size + payload.menuItems.size + payload.ingredients.size + payload.promoGroups.size + payload.cashierSessions.size
    }
}

@Immutable
data class IntegrityIssue(val title: String, val detail: String, val severity: String)

object DataIntegrityChecker {
    fun evaluate(
        ingredients: List<IngredientEntity>,
        menus: List<MenuItemEntity>,
        recipes: List<MenuRecipeItemEntity>,
        qrisPayload: String,
        payrollRecords: List<PayrollRecordEntity> = emptyList(),
        cashLedger: List<CashLedgerEntity> = emptyList()
    ): List<IntegrityIssue> {
        val issues = mutableListOf<IntegrityIssue>()
        val negativeStock = ingredients.filter { it.currentStock < 0.0 }
        if (negativeStock.isNotEmpty()) {
            issues.add(
                IntegrityIssue(
                    title = "${negativeStock.size} bahan memiliki stok minus",
                    detail = negativeStock.joinToString(", ") { it.name },
                    severity = "PERINGATAN"
                )
            )
        }
        val menuIds = menus.map { it.id }.toSet()
        val ingIds = ingredients.map { it.id }.toSet()
        val orphanRecipes = recipes.filter { it.menuItemId !in menuIds || it.ingredientId !in ingIds }
        if (orphanRecipes.isNotEmpty()) {
            issues.add(
                IntegrityIssue(
                    title = "${orphanRecipes.size} resep tidak memiliki referensi valid",
                    detail = "Periksa kembali resep menu terkait.",
                    severity = "INFO"
                )
            )
        }
        if (qrisPayload.isNotBlank() && !QrisPayloadProcessor.isValidQris(qrisPayload)) {
            issues.add(
                IntegrityIssue(
                    title = "Payload QRIS statis tidak valid (CRC16)",
                    detail = "Silakan tempel ulang atau pindai ulang gambar QRIS di Pengaturan > Pembayaran QRIS.",
                    severity = "PERINGATAN"
                )
            )
        }
        val linkedPayrollIds = cashLedger.mapNotNull { it.relatedPayrollId }.toSet()
        val unlinkedPaidCount = payrollRecords.count {
            PayrollStatus.isPaid(it.status) && it.totalPay > 0L && it.id !in linkedPayrollIds
        }
        if (unlinkedPaidCount > 0) {
            issues.add(
                IntegrityIssue(
                    title = "$unlinkedPaidCount riwayat gaji lama belum tertaut kas",
                    detail = "Data gaji sebelum v2.0.5 tidak diubah otomatis agar saldo kas tetap akurat.",
                    severity = "INFO"
                )
            )
        }
        return issues
    }

    suspend fun runAndPersistOnceIfNeeded(
        repository: PosRepository,
        settingsRepo: SettingsRepository,
        force: Boolean = false
    ): List<IntegrityIssue> = withContext(Dispatchers.Default) {
        val settings = settingsRepo.getCurrent()
        if (!force && settings.lastIntegrityVersionCode == BuildConfig.VERSION_CODE) {
            return@withContext emptyList()
        }
        val issues = evaluate(
            ingredients = repository.ingredients.first(),
            menus = repository.allMenuItems.first(),
            recipes = repository.allRecipeItems.first(),
            qrisPayload = settings.qrisStaticPayload,
            payrollRecords = repository.allPayrollRecords.first(),
            cashLedger = repository.cashLedger.first()
        )
        settingsRepo.update {
            it.copy(
                lastIntegrityVersionCode = BuildConfig.VERSION_CODE,
                lastIntegrityIssueCount = issues.size,
                lastIntegrityCheckedAt = System.currentTimeMillis()
            )
        }
        issues
    }
}

/**
 * Wrapper kompatibilitas menuju FirebaseCloudBackupManager.
 */
object CloudBackupRepository {
    fun isConfigured(context: Context): Boolean = FirebaseCloudBackupManager.isConfigured(context)
    fun statusMessage(context: Context): String = FirebaseCloudBackupManager.statusMessage(context)
}

@Immutable
data class ChangelogEntry(val versionName: String, val versionCode: Int, val dateLabel: String, val notes: List<String>)

object AppChangelog {
    val ENTRIES: List<ChangelogEntry> = listOf(
        ChangelogEntry(
            versionName = "2.0.8",
            versionCode = 9,
            dateLabel = "Hotfix Login Google di APK Release R8",
            notes = listOf(
                "Perbaikan akar masalah hilangnya tombol Masuk dengan Google di APK Release R8 (-Pr8FastMode=true): default_web_client_id sebelumnya dihapus shrinkResources karena dipanggil lewat getIdentifier(...).",
                "Menambahkan res/raw/keep.xml untuk melindungi seluruh string resource Firebase & Google Sign-In dari resource shrinking.",
                "Mengganti lookup dinamis getIdentifier(...) di FirebaseCloudBackupManager ke referensi statis R.string.* dan FirebaseOptions.fromResource(...).",
                "Melengkapi keep rules R8 untuk androidx.credentials, googleid, firebase auth/firestore, dan GMS auth di proguard-rules.pro.",
                "Layar Pengaturan → Backup kini tidak lagi menyembunyikan tombol Masuk dengan Google secara diam-diam dan menampilkan diagnostik tepat (field yang hilang, versi aplikasi, dan status Google Play Services)."
            )
        ),
        ChangelogEntry(
            versionName = "2.0.7",
            versionCode = 8,
            dateLabel = "4 Slider Blur Independen, Blur Sidebar Realtime & Transisi Oklab",
            notes = listOf(
                "4 slider blur independen (68 key DataStore): Blur Pill, Blur Kartu Utama, Blur Backdrop Sidebar, dan Blur Kartu Sidebar — dengan migrasi aman dari pengaturan lama.",
                "Blur backdrop sidebar kini mengikuti gestur geser (drawerProgress 0%–100%) secara realtime tiap frame tanpa loncat, kuantisasi halus 0.5 px, serta bebas beban GPU saat sidebar tertutup.",
                "Transisi warna gradasi Oklab (~600 ms) yang kalem dan mulus pada 1 kanvas persisten (tetap berjalan halus di mode Hemat, instan 0 ms di mode Mati atau saat drag slider).",
                "Perbaikan total bug Blur Foto Latar (0%–4% mati, 5%–100% sama rata di Android 13) melalui 1 composable CustomBackgroundLayer berbasis GPU RenderEffect langsung pada custom_bg.jpg (0.5 dp–36.0 dp) tanpa dead-zone, plus pratinjau live & diagnostik 1 baris.",
                "Pembaruan skema backup ke v6 (kompatibel mundur restore v1–v5, API key & audio biner tetap lokal)."
            )
        ),
        ChangelogEntry(
            versionName = "2.0.6",
            versionCode = 7,
            dateLabel = "Blur Latar Realtime, Gradasi Kustom, Suara QRIS & Cloud Backup",
            notes = listOf(
                "Perbaikan slider Blur Foto Latar: GPU RenderEffect realtime di Android 12+ (0% tajam → 28 dp tanpa dead-zone) serta cache blur ber-revisi otomatis di Android 7–11.",
                "Tombol Tukar Warna, CRUD Template Gradasi Kustom (1 & 2 warna), serta transisi warna gradasi halus di layar latar.",
                "Kalimat Pengumuman QRIS kustom dengan preset ({nominal}, {aplikasi}, {toko}) dan pool putar acak anti-pengulangan.",
                "Token ke-23 (penutup), token suara custom bebas, dan Editor Puzzle Urutan Slot dengan drag-and-drop, tombol ↑/↓, serta Tes Susunan.",
                "Generator Naskah Suara AI (ElevenLabs / Gemini): Mode Offline 5 gaya, Gemini REST dengan API key pribadi terenkripsi Android Keystore, dan mode Salin Prompt/Tempel JSON (21 token angka inti terkunci).",
                "Impor Massal Auto-Match audio dengan validasi durasi/ukuran, deteksi konflik, dan pembuatan token custom otomatis.",
                "Integrasi Firebase Cloud Backup aktif (google-services.json terhubung ke com.aistudio.nescoffee.kasirpos) dan skema backup v5."
            )
        ),
        ChangelogEntry(
            versionName = "2.0.5",
            versionCode = 6,
            dateLabel = "Kelola Grup Promo, Payroll Lengkap & Slip Gaji",
            notes = listOf(
                "Kelola Grup Promo lengkap (ubah nama unik & hapus aman dengan daftar promo Beli X Gratis Y yang otomatis dinonaktifkan) di layar Promo & pintasan di form Menu.",
                "Payroll lengkap dengan tanggal mulai kerja, checklist hari masuk kerja prorata, bonus/potongan manual, pembulatan gaji tersimpan, status Dibayar/Ditahan/Dibatalkan, dan sinkronisasi saldo kas anti-refund fiktif.",
                "Ekspor & bagikan Slip Gaji langsung ke WhatsApp (teks), gambar PNG (1080px), dan dokumen PDF A4.",
                "Efek kaca buram (RenderEffect) nyata di belakang sidebar saat terbuka sementara teks & ikon tetap 100% tajam.",
                "Perbaikan pembacaan foto galeri (QRIS & Foto Latar) dengan single-stream software ARGB_8888, quiet-zone padding, multi-scale decode, dan opsi Pilih lewat File (Alternatif).",
                "Slider Opasitas Foto Latar (0%–100%) di Pengaturan > Tampilan & Kaca untuk memadukan foto kustom dengan gradasi latar."
            )
        ),
        ChangelogEntry(
            versionName = "2.0.4",
            versionCode = 5,
            dateLabel = "Hotfix HPP Kombinasi Varian",
            notes = listOf(
                "Perbaikan Est. HPP / cup di pemilihan varian Kasir agar langsung berubah secara reaktif sesuai kombinasi seluruh opsi varian lintas grup.",
                "Langganan aktif ke data bahan, resep menu, Default Cup, dan eksklusi di layar Kasir sehingga tidak lagi terjebak di nilai estimasi statis.",
                "Sinkronisasi satu sumber rumus HPP (EffectiveRecipeCalculator) untuk VariantSheet, keranjang, checkout, Edit Pesanan, dan costEstimate default di database.",
                "Simulasi Kombinasi Varian interaktif pada form Tambah/Edit Menu untuk pratinjau live Harga Jual, Est. HPP / cup, dan Margin Rp / %.",
                "Pembulatan HPP presisi (Double → roundToLong), dukungan konsisten fallback legacy varian tanpa double-count, dan penguncian HPP Rp 0 pada item promo gratis sambil tetap memotong stok penuh."
            )
        ),
        ChangelogEntry(
            versionName = "2.0.3",
            versionCode = 4,
            dateLabel = "Resep Default Cup, Edit Pesanan, Koreksi Saldo & Grafik Detail",
            notes = listOf(
                "Resep Default Cup global: atur cup, tutup, sedotan, atau es batu 1× untuk semua menu (bisa dikecualikan per menu).",
                "Override resep varian (mode Timpa/Tambah + takaran 0 untuk No Sugar/Tanpa Es) dengan perhitungan HPP & stok akurat tanpa double-count.",
                "Edit pesanan langsung di Kasir, batalkan dengan alasan, dan hapus permanen dengan pemulihan stok bersih otomatis.",
                "Koreksi Saldo Uang Kas & Uang QRIS dengan entri otomatis KOREKSI_SALDO, plus edit/hapus mutasi manual.",
                "Grafik Laporan detail dengan filter metrik (Omzet, Laba Kotor, Cup), per jam/hari, tooltip interaktif, garis rata-rata, dan perbandingan periode sebelumnya."
            )
        ),
        ChangelogEntry(
            versionName = "2.0.2",
            versionCode = 3,
            dateLabel = "Chime Kustom, Motion Halus & Refresh Rate",
            notes = listOf(
                "Chime QRIS kustom: rekam suara sendiri (maks 15 detik + pratinjau) atau impor file audio lewat SAF, lengkap dengan validasi & auto-fallback aman ke Koin Masuk.",
                "5 Container Transform terhubung lintas layar (SharedTransitionLayout): Kartu Menu → Varian, CartDock → Keranjang → Pembayaran, tombol Bayar → Progress → Centang Path, Kartu Karyawan ↔ Hitung Gaji, dan Kartu Kelola / FAB + → Halaman Tujuan.",
                "Kontrol otomatis Display.Mode / refresh rate layar (90/120/144 Hz di mode Penuh, 60 Hz hemat daya di Hemat/Mati, otomatis di Ikuti Sistem) tanpa menurunkan resolusi fisik.",
                "Info status refresh rate aktual layar langsung di Pengaturan → Tampilan & Kaca."
            )
        ),
        ChangelogEntry(
            versionName = "2.0.1",
            versionCode = 2,
            dateLabel = "Pembaruan Besar POS & Tampilan",
            notes = listOf(
                "Teks & ikon di tab bawah, sidebar, dan pratinjau kaca kini 100% tajam (blur dipisah ke lapisan latar).",
                "12 template gradasi latar atas, mode gradasi 2 warna kustom + blending, dan slider blur sidebar terpisah.",
                "Pindai QRIS langsung dari gambar galeri (3-pass ZXing) + isi nama merchant otomatis.",
                "TTS Lokal HP opsional dengan 5 karakter suara Indonesia (Sound Pack lokal tetap tersedia penuh).",
                "Bayar SPLIT (Tunai + QRIS), Buka Kasir harian, Tutup Kasir idempoten tanpa duplikasi saldo.",
                "Promo Grup A→B (item gratis HPP Rp 0), kalkulator mini kasir & harga satuan bahan, serta form Menu lengkap 4 bagian.",
                "Skema gaji % Laba Kotor (Omzet − HPP) & persiapan Cloud Backup Firebase (20 tabel Room v2)."
            )
        ),
        ChangelogEntry(
            versionName = "2.0.0",
            versionCode = 1,
            dateLabel = "Rilis Bersih Perdana",
            notes = listOf(
                "Desain Liquid Glass Doff dengan 6 gradasi latar & foto galeri RGB_565.",
                "Navigasi hibrida 4 tab + sidebar kiri dengan gestur Predictive Back.",
                "QRIS dinamis CRC16 hitam-putih solid + 8 chime & sound pack lokal offline.",
                "Database Room v1 kosong bersih tanpa data dummy, backup ZIP & cek integritas.",
                "Laporan omzet odometer, ekspor PDF bulanan, rekap Tutup Kasir WA & hitung gaji."
            )
        )
    )
}
