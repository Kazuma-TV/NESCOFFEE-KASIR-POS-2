package com.aistudio.nescoffee.kasirpos.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.aistudio.nescoffee.kasirpos.data.db.dao.CatalogDao
import com.aistudio.nescoffee.kasirpos.data.db.dao.OperationsDao
import com.aistudio.nescoffee.kasirpos.data.db.dao.PayrollDao
import com.aistudio.nescoffee.kasirpos.data.db.dao.SalesDao
import com.aistudio.nescoffee.kasirpos.data.db.dao.VoicePackDao
import com.aistudio.nescoffee.kasirpos.data.db.entity.CashLedgerEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.CashierSessionEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.CategoryEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.DailyCloseEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.DefaultRecipeItemEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.EmployeeEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.ExpenseEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.IngredientEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.MenuDefaultRecipeExclusionEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.MenuItemEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.MenuPromoGroupEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.MenuRecipeItemEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.OrderEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.OrderItemEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.PayrollRecordEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.PromoEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.PromoGroupEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.StockMovementEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.VariantGroupEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.VariantOptionEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.VoiceClipEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.VoicePackEntity

@Database(
    entities = [
        CategoryEntity::class,
        MenuItemEntity::class,
        VariantGroupEntity::class,
        VariantOptionEntity::class,
        IngredientEntity::class,
        MenuRecipeItemEntity::class,
        DefaultRecipeItemEntity::class,
        MenuDefaultRecipeExclusionEntity::class,
        PromoGroupEntity::class,
        MenuPromoGroupEntity::class,
        CashierSessionEntity::class,
        OrderEntity::class,
        OrderItemEntity::class,
        StockMovementEntity::class,
        CashLedgerEntity::class,
        ExpenseEntity::class,
        DailyCloseEntity::class,
        PromoEntity::class,
        EmployeeEntity::class,
        PayrollRecordEntity::class,
        VoicePackEntity::class,
        VoiceClipEntity::class
    ],
    version = 4,
    exportSchema = true
)
abstract class NescaffeeDatabase : RoomDatabase() {
    abstract fun catalogDao(): CatalogDao
    abstract fun salesDao(): SalesDao
    abstract fun operationsDao(): OperationsDao
    abstract fun payrollDao(): PayrollDao
    abstract fun voicePackDao(): VoicePackDao

    companion object {
        const val DB_NAME = "nescoffee_pos.db"

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `promo_groups` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_promo_groups_name` ON `promo_groups` (`name`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `menu_promo_groups` (
                        `menuItemId` INTEGER NOT NULL,
                        `promoGroupId` INTEGER NOT NULL,
                        PRIMARY KEY(`menuItemId`, `promoGroupId`),
                        FOREIGN KEY(`menuItemId`) REFERENCES `menu_items`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`promoGroupId`) REFERENCES `promo_groups`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_menu_promo_groups_promoGroupId` ON `menu_promo_groups` (`promoGroupId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cashier_sessions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dayKey` TEXT NOT NULL,
                        `openingCash` INTEGER NOT NULL,
                        `openedAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `note` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_cashier_sessions_dayKey` ON `cashier_sessions` (`dayKey`)")

                db.execSQL("ALTER TABLE `promos` ADD COLUMN `buyPromoGroupId` INTEGER")
                db.execSQL("ALTER TABLE `promos` ADD COLUMN `freePromoGroupId` INTEGER")

                db.execSQL("ALTER TABLE `orders` ADD COLUMN `cashPaidAmount` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `qrisPaidAmount` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE `orders` SET `cashPaidAmount` = `total` WHERE `paymentMethod` = 'TUNAI'")
                db.execSQL("UPDATE `orders` SET `qrisPaidAmount` = `total` WHERE `paymentMethod` = 'QRIS'")

                db.execSQL("ALTER TABLE `order_items` ADD COLUMN `isPromoFree` INTEGER NOT NULL DEFAULT 0")

                db.execSQL("ALTER TABLE `daily_closes` ADD COLUMN `postedCashDelta` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `daily_closes` ADD COLUMN `postedQrisDelta` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `daily_closes` ADD COLUMN `orderCountAtClose` INTEGER NOT NULL DEFAULT 0")

                db.execSQL("UPDATE `cash_ledger` SET `source` = 'QRIS' WHERE `source` IN ('REKENING_QRIS', 'QRIS')")
                db.execSQL("UPDATE `cash_ledger` SET `source` = 'KAS' WHERE `source` != 'QRIS'")
                db.execSQL("UPDATE `expenses` SET `source` = 'QRIS' WHERE `source` IN ('REKENING_QRIS', 'QRIS')")
                db.execSQL("UPDATE `expenses` SET `source` = 'KAS' WHERE `source` != 'QRIS'")
                db.execSQL("UPDATE `payroll_records` SET `fundSource` = 'QRIS' WHERE `fundSource` IN ('REKENING_QRIS', 'QRIS')")
                db.execSQL("UPDATE `payroll_records` SET `fundSource` = 'KAS' WHERE `fundSource` != 'QRIS'")

                db.execSQL("UPDATE `employees` SET `scheme` = 'PERSEN_LABA' WHERE `scheme` = 'PERSEN_OMZET'")
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `menu_recipe_items` ADD COLUMN `overrideMode` TEXT NOT NULL DEFAULT 'OVERRIDE'"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `default_recipe_items` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `ingredientId` INTEGER NOT NULL,
                        `quantity` REAL NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`ingredientId`) REFERENCES `ingredients`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_default_recipe_items_ingredientId` ON `default_recipe_items` (`ingredientId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_default_recipe_items_isActive_sortOrder` ON `default_recipe_items` (`isActive`, `sortOrder`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `menu_default_recipe_exclusions` (
                        `menuItemId` INTEGER NOT NULL,
                        `defaultRecipeItemId` INTEGER NOT NULL,
                        PRIMARY KEY(`menuItemId`, `defaultRecipeItemId`),
                        FOREIGN KEY(`menuItemId`) REFERENCES `menu_items`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`defaultRecipeItemId`) REFERENCES `default_recipe_items`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_menu_default_recipe_exclusions_defaultRecipeItemId` ON `menu_default_recipe_exclusions` (`defaultRecipeItemId`)"
                )
            }
        }

        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `employees` ADD COLUMN `startWorkDate` TEXT")

                db.execSQL("ALTER TABLE `payroll_records` ADD COLUMN `checkedDayKeysCsv` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `payroll_records` ADD COLUMN `totalDaysInPeriod` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `payroll_records` ADD COLUMN `checkedDaysCount` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `payroll_records` ADD COLUMN `roundingMode` TEXT NOT NULL DEFAULT 'TANPA'")
                db.execSQL("ALTER TABLE `payroll_records` ADD COLUMN `roundingStep` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `payroll_records` ADD COLUMN `roundingDelta` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `payroll_records` ADD COLUMN `manualBonusAmount` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `payroll_records` ADD COLUMN `bonusNote` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `payroll_records` ADD COLUMN `deductionNote` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `payroll_records` ADD COLUMN `paidAt` INTEGER")
                db.execSQL("ALTER TABLE `payroll_records` ADD COLUMN `updatedAt` INTEGER NOT NULL DEFAULT 0")

                db.execSQL("UPDATE `payroll_records` SET `updatedAt` = `createdAt`")
                db.execSQL("UPDATE `payroll_records` SET `paidAt` = `createdAt` WHERE `status` IN ('LUNAS', 'DIBAYAR')")
                db.execSQL("UPDATE `payroll_records` SET `status` = 'DIBAYAR' WHERE `status` = 'LUNAS'")
                db.execSQL("UPDATE `payroll_records` SET `status` = 'DITAHAN' WHERE `status` = 'BELUM_DIBAYAR'")

                db.execSQL("ALTER TABLE `cash_ledger` ADD COLUMN `relatedPayrollId` INTEGER")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_cash_ledger_relatedPayrollId` ON `cash_ledger` (`relatedPayrollId`)"
                )
            }
        }

        @Volatile
        private var INSTANCE: NescaffeeDatabase? = null

        fun getInstance(context: Context): NescaffeeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NescaffeeDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
