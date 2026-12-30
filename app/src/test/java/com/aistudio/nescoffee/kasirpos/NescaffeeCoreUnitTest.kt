package com.aistudio.nescoffee.kasirpos

import com.aistudio.nescoffee.kasirpos.audio.BulkMatchStatus
import com.aistudio.nescoffee.kasirpos.audio.BulkVoiceCandidate
import com.aistudio.nescoffee.kasirpos.audio.CustomChimeItem
import com.aistudio.nescoffee.kasirpos.audio.CustomChimeStore
import com.aistudio.nescoffee.kasirpos.audio.CustomChimeValidator
import com.aistudio.nescoffee.kasirpos.audio.CustomVoiceToken
import com.aistudio.nescoffee.kasirpos.audio.QrisChimeSynthesizer
import com.aistudio.nescoffee.kasirpos.audio.QrisPhrasePreset
import com.aistudio.nescoffee.kasirpos.audio.QrisPhraseRenderer
import com.aistudio.nescoffee.kasirpos.audio.QrisPhraseStore
import com.aistudio.nescoffee.kasirpos.audio.VoiceClipAutoMatcher
import com.aistudio.nescoffee.kasirpos.audio.VoicePackAssembler
import com.aistudio.nescoffee.kasirpos.audio.VoiceScriptGenerator
import com.aistudio.nescoffee.kasirpos.audio.VoiceScriptMeta
import com.aistudio.nescoffee.kasirpos.audio.VoiceScriptStyle
import com.aistudio.nescoffee.kasirpos.audio.VoiceSequenceBlock
import com.aistudio.nescoffee.kasirpos.audio.VoiceSequenceStore
import com.aistudio.nescoffee.kasirpos.data.backup.AppChangelog
import com.aistudio.nescoffee.kasirpos.data.backup.BackupPayload
import com.aistudio.nescoffee.kasirpos.data.backup.BackupSerializer
import com.aistudio.nescoffee.kasirpos.data.backup.DataIntegrityChecker
import com.aistudio.nescoffee.kasirpos.data.backup.FirebaseConfigPolicy
import com.aistudio.nescoffee.kasirpos.data.db.entity.CashLedgerEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.CashLedgerType
import com.aistudio.nescoffee.kasirpos.data.db.entity.DailyCloseEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.DefaultRecipeItemEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.EmployeeEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.FundSource
import com.aistudio.nescoffee.kasirpos.data.db.entity.IngredientEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.MenuItemEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.MenuRecipeItemEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.OrderEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.OrderItemEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.OrderStatus
import com.aistudio.nescoffee.kasirpos.data.db.entity.PaymentMethod
import com.aistudio.nescoffee.kasirpos.data.db.entity.PayrollRecordEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.PayrollScheme
import com.aistudio.nescoffee.kasirpos.data.db.entity.PayrollStatus
import com.aistudio.nescoffee.kasirpos.data.db.entity.PromoEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.PromoType
import com.aistudio.nescoffee.kasirpos.data.db.entity.RecipeOverrideMode
import com.aistudio.nescoffee.kasirpos.data.db.entity.VariantGroupEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.VariantOptionEntity
import com.aistudio.nescoffee.kasirpos.data.settings.AppSettings
import com.aistudio.nescoffee.kasirpos.data.settings.BackgroundGradientTemplate
import com.aistudio.nescoffee.kasirpos.data.settings.CustomGradientTemplate
import com.aistudio.nescoffee.kasirpos.data.settings.CustomGradientTemplateStore
import androidx.compose.ui.graphics.Color
import com.aistudio.nescoffee.kasirpos.data.settings.EffectLevel
import com.aistudio.nescoffee.kasirpos.data.settings.GlassBlurMigrationPolicy
import com.aistudio.nescoffee.kasirpos.data.settings.MotionLevel
import com.aistudio.nescoffee.kasirpos.data.settings.QrisTtsPersona
import com.aistudio.nescoffee.kasirpos.data.settings.ThemeMode
import com.aistudio.nescoffee.kasirpos.domain.CalcEvalResult
import com.aistudio.nescoffee.kasirpos.domain.CartLineForPromo
import com.aistudio.nescoffee.kasirpos.domain.CashBalanceCalculator
import com.aistudio.nescoffee.kasirpos.domain.DailyProfitEntry
import com.aistudio.nescoffee.kasirpos.domain.EffectiveRecipeCalculator
import com.aistudio.nescoffee.kasirpos.domain.PayrollCalculator
import com.aistudio.nescoffee.kasirpos.domain.PayrollLedgerSyncAction
import com.aistudio.nescoffee.kasirpos.domain.PayrollRoundingMode
import com.aistudio.nescoffee.kasirpos.domain.PromoEngine
import com.aistudio.nescoffee.kasirpos.domain.QrisPayloadProcessor
import com.aistudio.nescoffee.kasirpos.domain.QuickCashChipsCalculator
import com.aistudio.nescoffee.kasirpos.domain.ReceiptFormatter
import com.aistudio.nescoffee.kasirpos.domain.ReportChartAggregator
import com.aistudio.nescoffee.kasirpos.domain.SafeArithmeticCalculator
import com.aistudio.nescoffee.kasirpos.domain.StockAndHppCalculator
import com.aistudio.nescoffee.kasirpos.domain.UnitPriceCalculator
import com.aistudio.nescoffee.kasirpos.domain.UnitPriceMode
import com.aistudio.nescoffee.kasirpos.domain.WhatsAppRecapFormatter
import com.aistudio.nescoffee.kasirpos.qris.QrisListenerStatusPolicy
import com.aistudio.nescoffee.kasirpos.qris.QrisNotificationParser
import com.aistudio.nescoffee.kasirpos.ui.components.OdometerDigitDiff
import com.aistudio.nescoffee.kasirpos.ui.motion.DisplayModeSpec
import com.aistudio.nescoffee.kasirpos.ui.motion.DisplayRefreshRateController
import com.aistudio.nescoffee.kasirpos.ui.motion.FluidPillMorphCalculator
import com.aistudio.nescoffee.kasirpos.ui.navigation.BackAction
import com.aistudio.nescoffee.kasirpos.ui.navigation.MainTab
import com.aistudio.nescoffee.kasirpos.ui.navigation.SidebarBackPriority
import com.aistudio.nescoffee.kasirpos.ui.theme.BrandColors
import com.aistudio.nescoffee.kasirpos.ui.theme.LiquidGlassThemePolicy
import com.aistudio.nescoffee.kasirpos.ui.theme.OklabColorInterpolator
import com.aistudio.nescoffee.kasirpos.ui.theme.parseHexColor
import com.aistudio.nescoffee.kasirpos.util.CustomBackgroundStorage
import com.aistudio.nescoffee.kasirpos.util.PayrollSlipExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NescaffeeCoreUnitTest {

    @Test
    fun payrollCalculator_usesGrossProfitAndNormalizesLegacyScheme() {
        val tetap = EmployeeEntity(id = 1, name = "Ayu", role = "Barista", scheme = PayrollScheme.TETAP, baseSalary = 1_500_000L)
        assertEquals(1_500_000L, PayrollCalculator.calculate(tetap, 5_000_000L, 2_000_000L).totalPay)

        // Legacy PERSEN_OMZET wajib otomatis dinormalisasi ke % Laba Kotor
        assertEquals(PayrollScheme.PERSEN_LABA, PayrollScheme.normalize("PERSEN_OMZET"))
        val legacy = EmployeeEntity(id = 2, name = "Budi", role = "Kasir", scheme = "PERSEN_OMZET", percentRate = 5.0)
        assertEquals(50_000L, PayrollCalculator.calculate(legacy, 5_000_000L, 1_000_000L).totalPay)

        val persenLaba = EmployeeEntity(id = 3, name = "Citra", role = "Lead", scheme = PayrollScheme.PERSEN_LABA, percentRate = 10.0)
        assertEquals(200_000L, PayrollCalculator.calculate(persenLaba, 5_000_000L, 2_000_000L).totalPay)

        val combo = EmployeeEntity(
            id = 4, name = "Dani", role = "Barista", scheme = PayrollScheme.KOMBINASI,
            baseSalary = 1_000_000L, percentRate = 2.0, bonusTargetRevenue = 3_000_000L, bonusAmount = 150_000L
        )
        // Komisi = 2% dari Laba Kotor (1.500.000) = 30.000; bonus tercapai karena omzet >= 3.000.000
        val res = PayrollCalculator.calculate(combo, 4_000_000L, 1_500_000L)
        assertEquals(1_000_000L, res.basePay)
        assertEquals(30_000L, res.commissionPay)
        assertEquals(150_000L, res.bonusPay)
        assertEquals(1_180_000L, res.totalPay)
    }

    @Test
    fun unitPriceCalculator_handlesPackagePerUnitAndConversions() {
        val pkg = UnitPriceCalculator.calculate(
            mode = UnitPriceMode.PACKAGE_TOTAL,
            packageCount = 2.0,
            contentPerPackage = 1.0,
            enteredPrice = 200_000L,
            purchaseUnit = "Kg",
            stockUnit = "gram"
        )
        assertTrue(pkg.isValid)
        assertEquals(2_000.0, pkg.totalQtyInBaseUnit, 0.01)
        assertEquals(200_000L, pkg.totalPrice)
        assertEquals(100.0, pkg.costPerBaseUnit, 0.01)

        val perUnit = UnitPriceCalculator.calculate(
            mode = UnitPriceMode.PER_UNIT,
            packageCount = 3.0,
            contentPerPackage = 1.0,
            enteredPrice = 18_000L,
            purchaseUnit = "Liter",
            stockUnit = "ml"
        )
        assertTrue(perUnit.isValid)
        assertEquals(3_000.0, perUnit.totalQtyInBaseUnit, 0.01)
        assertEquals(54_000L, perUnit.totalPrice)
        assertEquals(18.0, perUnit.costPerBaseUnit, 0.01)

        val dozen = UnitPriceCalculator.calculate(
            mode = UnitPriceMode.PACKAGE_TOTAL,
            packageCount = 2.0,
            contentPerPackage = 1.0,
            enteredPrice = 24_000L,
            purchaseUnit = "Lusin",
            stockUnit = "pcs"
        )
        assertTrue(dozen.isValid)
        assertEquals(24.0, dozen.totalQtyInBaseUnit, 0.01)
        assertEquals(1_000.0, dozen.costPerBaseUnit, 0.01)

        assertFalse(UnitPriceCalculator.calculate(UnitPriceMode.PACKAGE_TOTAL, 0.0, 1.0, 10_000L, "Kg", "gram").isValid)
        assertFalse(UnitPriceCalculator.calculate(UnitPriceMode.PACKAGE_TOTAL, 1.0, 1.0, -100L, "Kg", "gram").isValid)
    }

    @Test
    fun stockAndHppCalculator_marginAndWeightedAvg() {
        assertEquals(50, StockAndHppCalculator.calculateMarginPercent(price = 20_000L, hpp = 10_000L))
        assertEquals(0, StockAndHppCalculator.calculateMarginPercent(price = 0L, hpp = 5_000L))
        val avg = StockAndHppCalculator.calculateWeightedAverageCost(
            currentStock = 100.0, currentAvgCost = 100.0, addedQty = 100.0, purchaseTotal = 20_000L
        )
        assertEquals(150.0, avg, 0.01)
    }

    @Test
    fun promoEngine_supportsClassicAndGroupABExcludingFreeLines() {
        val lines = listOf(CartLineForPromo(menuItemId = 1L, categoryId = 1L, unitPrice = 20_000L, quantity = 3))
        val promos = listOf(
            PromoEntity(id = 1, name = "Diskon 10%", type = PromoType.PERSEN, value = 10L),
            PromoEntity(id = 2, name = "Beli 2 Gratis 1", type = PromoType.BUY_X_GET_Y, value = 0L, buyQty = 2, freeQty = 1),
            PromoEntity(id = 3, name = "Potongan 5rb", type = PromoType.NOMINAL, value = 5_000L, minSpend = 100_000L)
        )
        val best = PromoEngine.evaluateBestPromo(lines, promos)
        assertEquals(20_000L, best.discountAmount)
        assertEquals("Beli 2 Gratis 1", best.label)

        // Group A -> Group B (termasuk A == B, item isPromoFree tidak dihitung memicu gratis baru)
        val groupPromo = PromoEntity(
            id = 10, name = "Beli 2 Kopi Gratis 1", type = PromoType.BUY_X_GET_Y, value = 0L,
            buyQty = 2, freeQty = 1, buyPromoGroupId = 1L, freePromoGroupId = 1L
        )
        val groupLines = listOf(
            CartLineForPromo(menuItemId = 5L, categoryId = 1L, unitPrice = 18_000L, quantity = 4, isPromoFree = false),
            CartLineForPromo(menuItemId = 5L, categoryId = 1L, unitPrice = 0L, quantity = 2, isPromoFree = true)
        )
        val groupRes = PromoEngine.evaluateBestPromo(
            lines = groupLines,
            promos = listOf(groupPromo),
            menuPromoGroups = mapOf(5L to setOf(1L))
        )
        assertEquals(1, groupRes.entitlements.size)
        assertEquals(2, groupRes.entitlements.first().earnedFreeQty)
        assertEquals(0L, groupRes.discountAmount)
    }

    @Test
    fun safeArithmeticCalculator_evaluatesPrecedenceAndGuardsDivisionByZero() {
        val precedence = SafeArithmeticCalculator.evaluate("10000 + 2500 × 2")
        assertTrue(precedence is CalcEvalResult.Success)
        assertEquals(15_000L, (precedence as CalcEvalResult.Success).roundedRupiah)

        val divAndSub = SafeArithmeticCalculator.evaluate("(50000 - 10000) ÷ 4")
        assertTrue(divAndSub is CalcEvalResult.Success)
        assertEquals(10_000L, (divAndSub as CalcEvalResult.Success).roundedRupiah)

        val decimal = SafeArithmeticCalculator.evaluate("1.5 × 2000")
        assertTrue(decimal is CalcEvalResult.Success)
        assertEquals(3_000L, (decimal as CalcEvalResult.Success).roundedRupiah)

        val divZero = SafeArithmeticCalculator.evaluate("10000 ÷ 0")
        assertTrue(divZero is CalcEvalResult.Error)
    }

    @Test
    fun qrisPayloadProcessor_convertsStaticToDynamicAndExtractsMerchantName() {
        val body = "00020101021126140010ID.TEST.ID5204581253033605802ID5909NESCAFFEE6007JAKARTA6304"
        val staticQris = body + QrisPayloadProcessor.crc16Ccitt(body)
        assertTrue(QrisPayloadProcessor.isValidQris(staticQris))
        assertEquals("NESCAFFEE", QrisPayloadProcessor.extractMerchantName(staticQris))

        val dynamicQris = QrisPayloadProcessor.toDynamicQris(staticQris, 25_000L)
        assertNotNull(dynamicQris)
        assertTrue(dynamicQris!!.contains("540525000"))
        assertTrue(dynamicQris.contains("010212"))
        assertTrue(QrisPayloadProcessor.isValidQris(dynamicQris))
    }

    @Test
    fun receiptAndRecap_includeSplitAndPromoFreeDetails() {
        val order = OrderEntity(
            id = 1L, queueNumber = 7, dayKey = "2026-12-28", paymentMethod = PaymentMethod.SPLIT,
            subtotal = 50_000L, total = 50_000L, paidAmount = 50_000L,
            cashPaidAmount = 20_000L, qrisPaidAmount = 30_000L
        )
        val items = listOf(
            OrderItemEntity(1, 1, 10, "Kopi Susu", "Dingin", 25_000L, 10_000L, 2, 50_000L, 20_000L),
            OrderItemEntity(2, 1, 11, "Donat", "", 0L, 0L, 1, 0L, 0L, isPromoFree = true)
        )
        val receipt = ReceiptFormatter.formatPlainText(AppSettings(storeName = "Nescaffee"), order, items)
        assertTrue(receipt.contains("SPLIT"))
        assertTrue(receipt.contains("Tunai"))
        assertTrue(receipt.contains("QRIS"))
        assertTrue(receipt.contains("(Gratis Promo)"))

        val recap = WhatsAppRecapFormatter.formatDailyCloseRecap(
            AppSettings(storeName = "Nescaffee"),
            DailyCloseEntity(1, "2026-12-28", 0L, 1L, 100_000L, 200_000L, 150_000L, 15, 50_000L, 300_000L, 300_000L, 0L, 120_000L, 180_000L)
        )
        assertTrue(recap.contains("REKAP TUTUP KASIR"))
        assertTrue(recap.contains("Setoran Kas"))
        assertTrue(recap.contains("Setoran QRIS"))
        assertTrue(recap.contains("Pas (Rp 0)"))
    }

    @Test
    fun quickCashChips_returnsSortedUniqueAmounts() {
        val chips = QuickCashChipsCalculator.suggest(18_000L)
        assertTrue(chips.isNotEmpty())
        assertEquals(18_000L, chips.first())
        assertEquals(chips.sorted(), chips)
    }

    @Test
    fun qrisNotificationParser_parsesPaymentsAndRejectsNegatives() {
        val parsed = QrisNotificationParser.parse(
            packageName = "com.gojek.gopaymerchant",
            title = "Pembayaran QRIS diterima",
            text = "Anda menerima Rp 35.000 dari pelanggan"
        )
        assertNotNull(parsed)
        assertEquals(35_000L, parsed!!.amount)

        val rejected = QrisNotificationParser.parse(
            packageName = "com.gojek.gopaymerchant",
            title = "Pembayaran gagal",
            text = "Transaksi Rp 35.000 dibatalkan"
        )
        assertNull(rejected)

        val custom = QrisNotificationParser.parse(
            packageName = "com.custom.bank",
            title = "Dana masuk QRIS",
            text = "Nominal masuk: IDR 42500",
            customRegex = """Nominal masuk:\s*IDR\s*([0-9]+)"""
        )
        assertNotNull(custom)
        assertEquals(42_500L, custom!!.amount)
    }

    @Test
    fun qrisListenerStatusPolicy_enforcesCooldowns() {
        assertFalse(QrisListenerStatusPolicy.canRequestRebind(false, false, 20_000L, 0L, manual = true))
        assertFalse(QrisListenerStatusPolicy.canRequestRebind(true, true, 20_000L, 0L, manual = true))
        assertFalse(QrisListenerStatusPolicy.canRequestRebind(true, false, 5_000L, 0L, manual = false))
        assertTrue(QrisListenerStatusPolicy.canRequestRebind(true, false, 15_000L, 0L, manual = false))
        assertTrue(QrisListenerStatusPolicy.canRequestRebind(true, false, 3_000L, 0L, manual = true))

        val snap = QrisListenerStatusPolicy.buildStatusSummary(permissionGranted = true, serviceConnected = false, featureEnabled = true)
        assertFalse(snap.isFullyOperational)
        assertEquals("Suara QRIS • Menyambung", snap.shortHeaderLabel)
    }

    @Test
    fun qrisChimeSynthesizer_allEightVariantsProduceValidWav() {
        assertEquals(8, QrisChimeSynthesizer.VARIANTS.size)
        QrisChimeSynthesizer.VARIANTS.forEach { variant ->
            val wav = QrisChimeSynthesizer.generateWavBytes(variant.id)
            assertTrue("WAV too short for ${variant.id}", wav.size > 44)
            assertEquals("RIFF", String(wav, 0, 4, Charsets.US_ASCII))
            assertEquals("WAVE", String(wav, 8, 4, Charsets.US_ASCII))
        }
    }

    @Test
    fun voicePackAssembler_andTtsPersonas_andHexColorParser() {
        assertEquals(
            listOf("pembuka", "dua", "puluh", "lima", "ribu", "rupiah", "masuk"),
            VoicePackAssembler.tokenizeAmount(25_000L)
        )
        assertEquals(5, QrisTtsPersona.entries.size)
        assertEquals(QrisTtsPersona.CEWE_DEWASA, QrisTtsPersona.fromId("TIDAK_ADA"))
        assertEquals(12, BackgroundGradientTemplate.entries.size)

        val fallback = BrandColors.CrimsonMain
        assertEquals(fallback, parseHexColor("BUKAN_HEX", fallback))
        assertEquals(0x02 / 255f, parseHexColor("#0284C7", fallback).red, 0.01f)
        assertEquals(FundSource.QRIS, FundSource.normalize("REKENING_QRIS"))
    }

    @Test
    fun liquidGlassThemePolicy_quantizesAndResolvesDarkSchedule() {
        assertEquals(0, LiquidGlassThemePolicy.quantizeBlurDp(0f))
        assertEquals(26, LiquidGlassThemePolicy.quantizeBlurDp(1f))
        assertTrue(LiquidGlassThemePolicy.resolveIsDark(ThemeMode.JADWAL, false, hourOfDay = 22, darkStartHour = 18, darkEndHour = 6))
        assertFalse(LiquidGlassThemePolicy.resolveIsDark(ThemeMode.JADWAL, false, hourOfDay = 12, darkStartHour = 18, darkEndHour = 6))
        assertFalse(LiquidGlassThemePolicy.resolveRenderEffectAllowed(30, 14, EffectLevel.PENUH, MotionLevel.PENUH, false, false))
        assertTrue(LiquidGlassThemePolicy.resolveRenderEffectAllowed(33, 14, EffectLevel.PENUH, MotionLevel.PENUH, false, false))
        assertFalse(LiquidGlassThemePolicy.resolveRenderEffectAllowed(33, 14, EffectLevel.PENUH, MotionLevel.HEMAT, false, false))
    }

    @Test
    fun sidebarBackPriority_andMotionHelpers() {
        assertEquals(BackAction.DISMISS_OVERLAY, SidebarBackPriority.resolve(true, true, 2, MainTab.LAPORAN))
        assertEquals(BackAction.CLOSE_SIDEBAR, SidebarBackPriority.resolve(false, true, 2, MainTab.LAPORAN))
        assertEquals(BackAction.POP_ROUTE, SidebarBackPriority.resolve(false, false, 1, MainTab.LAPORAN))
        assertEquals(BackAction.GO_TO_KASIR_TAB, SidebarBackPriority.resolve(false, false, 0, MainTab.LAPORAN))
        assertEquals(BackAction.EXIT, SidebarBackPriority.resolve(false, false, 0, MainTab.KASIR))

        val rest = FluidPillMorphCalculator.compute(0f, 1, 4, 400f)
        assertEquals(1f, rest.stretchFactor, 0.001f)
        val mid = FluidPillMorphCalculator.compute(0.5f, 1, 4, 400f)
        assertTrue(mid.stretchFactor > 1f)

        val diff = OdometerDigitDiff.diff("10.000", "15.000")
        assertTrue(diff[1].changed)
        assertEquals(1, OdometerDigitDiff.direction(10_000L, 15_000L))
    }

    @Test
    fun dataIntegrity_backupV2AndV1Compat_andChangelog() {
        val issues = DataIntegrityChecker.evaluate(
            ingredients = listOf(IngredientEntity(id = 1, name = "Susu", unit = "ml", currentStock = -5.0)),
            menus = listOf(MenuItemEntity(id = 1, name = "Latte", price = 25_000L)),
            recipes = listOf(MenuRecipeItemEntity(id = 1, menuItemId = 99L, ingredientId = 1L, quantity = 100.0)),
            qrisPayload = "INVALID_QR"
        )
        assertEquals(3, issues.size)

        val original = BackupPayload(
            storeName = "Nescaffee v2.0.7",
            cardGlassBlurIntensity = 0.42f,
            sidebarCardBlurIntensity = 0.77f
        )
        assertEquals(6, original.schemaVersion)
        val json = BackupSerializer.toJson(original)
        assertFalse(json.contains("geminiApiKey", ignoreCase = true))
        assertFalse(json.contains("apiKey", ignoreCase = true))
        val roundTrip = BackupSerializer.fromZipOrJsonBytes(BackupSerializer.toZipBytes(original))
        assertEquals("Nescaffee v2.0.7", roundTrip.storeName)
        assertEquals(6, roundTrip.schemaVersion)
        assertEquals(0.42f, roundTrip.cardGlassBlurIntensity ?: -1f, 0.001f)
        assertEquals(0.77f, roundTrip.sidebarCardBlurIntensity ?: -1f, 0.001f)

        // Kompatibilitas mundur restore JSON v2.0.0, v2.0.2, v2.0.3, v2.0.5 & v2.0.6 tanpa field baru v6
        val legacyJson = """{"schemaVersion":1,"appVersion":"2.0.0","storeName":"Kedai Lama"}"""
        val legacyParsed = BackupSerializer.fromJson(legacyJson)
        assertEquals("Kedai Lama", legacyParsed.storeName)
        assertTrue(legacyParsed.promoGroups.isEmpty())
        assertTrue(legacyParsed.cashierSessions.isEmpty())
        assertTrue(legacyParsed.defaultRecipeItems.isEmpty())
        assertTrue(legacyParsed.menuDefaultRecipeExclusions.isEmpty())

        val v2RecipeJson = """{"schemaVersion":2,"appVersion":"2.0.2","storeName":"Kedai v2","recipes":[{"id":1,"menuItemId":10,"ingredientId":5,"quantity":15.0}]}"""
        val v2Parsed = BackupSerializer.fromJson(v2RecipeJson)
        assertEquals(1, v2Parsed.recipes.size)
        assertEquals(RecipeOverrideMode.OVERRIDE, v2Parsed.recipes.first().overrideMode)

        val v3PayrollJson = """{"schemaVersion":3,"appVersion":"2.0.4","storeName":"Kedai v3","employees":[{"id":1,"name":"Rina","role":"Barista","phone":"0812","scheme":"TETAP","baseSalary":1000000,"percentRate":0.0,"bonusTargetRevenue":0,"bonusAmount":0,"isActive":true,"note":"","createdAt":1}],"payrollRecords":[{"id":1,"employeeId":1,"employeeName":"Rina","periodLabel":"Bulan Ini","startMillis":1,"endMillis":2,"revenueBase":0,"profitBase":0,"basePay":1000000,"commissionPay":0,"bonusPay":0,"kasbonDeduction":0,"totalPay":1000000,"fundSource":"KAS","status":"LUNAS","note":"","createdAt":1}]}"""
        val v3Parsed = BackupSerializer.fromJson(v3PayrollJson)
        assertNull(v3Parsed.employees.first().startWorkDate)
        assertEquals("TANPA", v3Parsed.payrollRecords.first().roundingMode)
        assertEquals(PayrollStatus.DIBAYAR, PayrollStatus.normalize(v3Parsed.payrollRecords.first().status))

        val v4Json = """{"schemaVersion":4,"appVersion":"2.0.5","storeName":"Kedai v4"}"""
        val v4Parsed = BackupSerializer.fromJson(v4Json)
        assertEquals(4, v4Parsed.schemaVersion)
        assertEquals("[]", v4Parsed.customGradientTemplatesJson)
        assertEquals("", v4Parsed.activeCustomGradientId)
        assertEquals("[]", v4Parsed.qrisPhrasePresetsJson)
        assertFalse(v4Parsed.qrisPhraseRandomEnabled)
        assertEquals("[]", v4Parsed.qrisCustomVoiceTokensJson)
        assertEquals("{}", v4Parsed.qrisVoiceScriptMetaJson)
        assertEquals("[]", v4Parsed.qrisVoiceSequenceJson)

        val v5Json = """{"schemaVersion":5,"appVersion":"2.0.6","storeName":"Kedai v5"}"""
        val v5Parsed = BackupSerializer.fromJson(v5Json)
        assertEquals(5, v5Parsed.schemaVersion)
        assertNull(v5Parsed.cardGlassBlurIntensity)
        assertNull(v5Parsed.sidebarCardBlurIntensity)

        assertEquals(9, AppChangelog.ENTRIES.size)
        assertEquals("2.0.8", AppChangelog.ENTRIES.first().versionName)
        assertEquals(9, AppChangelog.ENTRIES.first().versionCode)
        assertEquals("2.0.7", AppChangelog.ENTRIES[1].versionName)
        assertEquals(8, AppChangelog.ENTRIES[1].versionCode)
        assertEquals("2.0.6", AppChangelog.ENTRIES[2].versionName)
        assertEquals(7, AppChangelog.ENTRIES[2].versionCode)
        assertEquals("2.0.5", AppChangelog.ENTRIES[3].versionName)
        assertEquals(6, AppChangelog.ENTRIES[3].versionCode)
        assertEquals("Kelola Grup Promo, Payroll Lengkap & Slip Gaji", AppChangelog.ENTRIES[3].dateLabel)
        assertEquals("2.0.4", AppChangelog.ENTRIES[4].versionName)
        assertEquals(5, AppChangelog.ENTRIES[4].versionCode)
    }

    @Test
    fun customChimeStore_roundTripAndMalformedJsonFallback() {
        val sample = listOf(
            CustomChimeItem(
                id = "ch_abc123",
                name = "Bel Pagi",
                filePath = "/data/user/0/pkg/files/custom_chimes/ch_abc123.m4a",
                durationMs = 2_400L,
                sourceType = CustomChimeValidator.SOURCE_RECORDED,
                createdAt = 1_700_000_000_000L
            ),
            CustomChimeItem(
                id = "ch_def456",
                name = "Koin Kasir",
                filePath = "/data/user/0/pkg/files/custom_chimes/ch_def456.mp3",
                durationMs = 1_200L,
                sourceType = CustomChimeValidator.SOURCE_IMPORTED,
                createdAt = 1_700_000_010_000L
            )
        )
        val json = CustomChimeStore.toJson(sample)
        val parsed = CustomChimeStore.fromJson(json)
        assertEquals(sample, parsed)
        assertTrue(CustomChimeStore.fromJson("").isEmpty())
        assertTrue(CustomChimeStore.fromJson("{rusak").isEmpty())
    }

    @Test
    fun customChimeValidator_validatesIdsNamesSizesDurationsExtensionsAndFallback() {
        assertTrue(CustomChimeValidator.isCustomId("custom:ch_1"))
        assertFalse(CustomChimeValidator.isCustomId("koin_masuk"))
        assertEquals("ch_1", CustomChimeValidator.customIdFromVariant("custom:ch_1"))
        assertNull(CustomChimeValidator.customIdFromVariant("custom:"))
        assertNull(CustomChimeValidator.customIdFromVariant("koin_masuk"))
        assertEquals("custom:ch_9", CustomChimeValidator.toVariantId("ch_9"))

        val existing = listOf(
            CustomChimeItem("ch_1", "Bel Toko", "/tmp/a.m4a", 1500L, CustomChimeValidator.SOURCE_RECORDED, 1L)
        )
        assertNotNull(CustomChimeValidator.validateName("   ", existing))
        assertNotNull(CustomChimeValidator.validateName("A".repeat(41), existing))
        assertNotNull(CustomChimeValidator.validateName("bel toko", existing))
        assertNull(CustomChimeValidator.validateName("bel toko", existing, excludeId = "ch_1"))
        assertNull(CustomChimeValidator.validateName("Chime Baru", existing))

        assertNotNull(CustomChimeValidator.validateSize(512L))
        assertNotNull(CustomChimeValidator.validateSize(5L * 1024L * 1024L + 1L))
        assertNull(CustomChimeValidator.validateSize(20_000L))

        assertNotNull(CustomChimeValidator.validateDuration(499L))
        assertNotNull(CustomChimeValidator.validateDuration(15_001L))
        assertNull(CustomChimeValidator.validateDuration(15_000L))
        assertNull(CustomChimeValidator.validateDuration(500L))

        assertEquals("mp3", CustomChimeValidator.resolveExtension("audio/mpeg", "suara.mp3"))
        assertEquals("wav", CustomChimeValidator.resolveExtension("audio/x-wav", "tanpa_ext"))
        assertEquals("ogg", CustomChimeValidator.resolveExtension(null, "notif.OGG"))
        assertEquals("m4a", CustomChimeValidator.resolveExtension(null, null))

        assertEquals("koin_masuk", CustomChimeValidator.resolveAfterDelete("custom:ch_1", "ch_1"))
        assertEquals("custom:ch_2", CustomChimeValidator.resolveAfterDelete("custom:ch_2", "ch_1"))
        assertEquals("kas_klasik", CustomChimeValidator.resolveAfterDelete("kas_klasik", "ch_1"))

        assertEquals(
            "/tmp/a.m4a",
            CustomChimeValidator.resolveEffectiveChimePath("custom:ch_1", existing) { it == "/tmp/a.m4a" }
        )
        assertNull(
            CustomChimeValidator.resolveEffectiveChimePath("custom:ch_1", existing) { false }
        )
        assertNull(
            CustomChimeValidator.resolveEffectiveChimePath("custom:missing", existing) { true }
        )
        assertNull(
            CustomChimeValidator.resolveEffectiveChimePath("koin_masuk", existing) { true }
        )
    }

    @Test
    fun displayRefreshRateController_selectsMatchingResolutionAndStatusText() {
        val current = DisplayModeSpec(modeId = 1, width = 1080, height = 2400, refreshRate = 60f)
        val supported = listOf(
            DisplayModeSpec(modeId = 1, width = 1080, height = 2400, refreshRate = 60f),
            DisplayModeSpec(modeId = 2, width = 1080, height = 2400, refreshRate = 90f),
            DisplayModeSpec(modeId = 3, width = 1080, height = 2400, refreshRate = 120f),
            DisplayModeSpec(modeId = 4, width = 1440, height = 3200, refreshRate = 144f)
        )

        assertEquals(3, DisplayRefreshRateController.selectTargetDisplayMode(MotionLevel.PENUH, current, supported))
        assertEquals(1, DisplayRefreshRateController.selectTargetDisplayMode(MotionLevel.HEMAT, current, supported))
        assertEquals(1, DisplayRefreshRateController.selectTargetDisplayMode(MotionLevel.MATI, current, supported))
        assertEquals(0, DisplayRefreshRateController.selectTargetDisplayMode(MotionLevel.IKUTI_SISTEM, current, supported))

        // Pastikan resolusi berbeda tidak pernah dipilih meskipun refresh rate lebih dekat ke 60 Hz
        val highResOnly60 = listOf(
            DisplayModeSpec(modeId = 10, width = 1080, height = 2400, refreshRate = 90f),
            DisplayModeSpec(modeId = 11, width = 720, height = 1600, refreshRate = 60f)
        )
        assertEquals(10, DisplayRefreshRateController.selectTargetDisplayMode(MotionLevel.HEMAT, highResOnly60[0], highResOnly60))

        // Fallback jika hanya ada mode < 59.5 Hz pada resolusi sama
        val lowRates = listOf(
            DisplayModeSpec(modeId = 20, width = 1080, height = 2400, refreshRate = 48f),
            DisplayModeSpec(modeId = 21, width = 1080, height = 2400, refreshRate = 50f)
        )
        assertEquals(20, DisplayRefreshRateController.selectTargetDisplayMode(MotionLevel.MATI, lowRates[0], lowRates))

        assertTrue(DisplayRefreshRateController.buildStatusText(MotionLevel.PENUH, 60f, 120f).contains("diminta: 120 Hz"))
        assertTrue(DisplayRefreshRateController.buildStatusText(MotionLevel.PENUH, 120f, 120f).contains("aktif: 120 Hz"))
        assertTrue(DisplayRefreshRateController.buildStatusText(MotionLevel.IKUTI_SISTEM, 90f, 120f).contains("ikuti sistem"))
        assertTrue(DisplayRefreshRateController.buildStatusText(MotionLevel.HEMAT, 60f, 120f).contains("hemat baterai"))
    }

    @Test
    fun effectiveRecipeCalculator_layersOverrideAddZeroAndNoLegacyDoubleCount() {
        val cup = IngredientEntity(id = 1, name = "Cup", unit = "pcs", unitCost = 500L, avgCostPerUnit = 500.0)
        val kopi = IngredientEntity(id = 2, name = "Kopi", unit = "gram", unitCost = 200L, avgCostPerUnit = 200.0)
        val gula = IngredientEntity(id = 3, name = "Gula", unit = "ml", unitCost = 100L, avgCostPerUnit = 100.0)
        val es = IngredientEntity(id = 4, name = "Es Batu", unit = "gram", unitCost = 10L, avgCostPerUnit = 10.0)
        val ingMap = listOf(cup, kopi, gula, es).associateBy { it.id }

        val defaults = listOf(
            DefaultRecipeItemEntity(id = 10, ingredientId = 1, quantity = 1.0, isActive = true),
            DefaultRecipeItemEntity(id = 11, ingredientId = 4, quantity = 100.0, isActive = true)
        )
        val baseRecipes = listOf(
            MenuRecipeItemEntity(id = 1, menuItemId = 1, ingredientId = 2, quantity = 10.0, overrideMode = RecipeOverrideMode.OVERRIDE),
            MenuRecipeItemEntity(id = 2, menuItemId = 1, ingredientId = 3, quantity = 15.0, overrideMode = RecipeOverrideMode.OVERRIDE),
            // No Sugar overrides gula to 0.0 -> must be omitted from usages & HPP
            MenuRecipeItemEntity(id = 3, menuItemId = 1, ingredientId = 3, variantOptionId = 20, quantity = 0.0, overrideMode = RecipeOverrideMode.OVERRIDE),
            // Extra Shot adds +5g kopi & has legacy fields populated -> legacy must be ignored
            MenuRecipeItemEntity(id = 4, menuItemId = 1, ingredientId = 2, variantOptionId = 21, quantity = 5.0, overrideMode = RecipeOverrideMode.ADD)
        )
        val gSweet = VariantGroupEntity(id = 100, menuItemId = 1, name = "Manis", sortOrder = 1)
        val gShot = VariantGroupEntity(id = 101, menuItemId = 1, name = "Shot", sortOrder = 2)
        val optNoSugar = VariantOptionEntity(id = 20, groupId = 100, name = "No Sugar", sortOrder = 1)
        val optExtraShot = VariantOptionEntity(
            id = 21, groupId = 101, name = "Extra Shot", sortOrder = 1,
            costDelta = 300L, ingredientId = 2, ingredientQtyDelta = 99.0 // legacy ignored
        )

        val result = EffectiveRecipeCalculator.calculate(
            defaultRecipeItems = defaults,
            excludedDefaultRecipeIds = setOf(11L), // exclude es batu
            menuRecipes = baseRecipes,
            selectedOptions = listOf(optExtraShot, optNoSugar),
            variantGroupsById = mapOf(100L to gSweet, 101L to gShot),
            ingredientsById = ingMap
        )
        assertEquals(1.0, result.ingredientUsages[1]!!, 0.001)
        assertEquals(15.0, result.ingredientUsages[2]!!, 0.001)
        assertNull(result.ingredientUsages[3])
        assertNull(result.ingredientUsages[4])
        // Cup 500 + Kopi 15*200=3000 = 3500; + costDelta 300 = 3800
        assertEquals(3_500L, result.ingredientHpp)
        assertEquals(300L, result.optionCostDelta)
        assertEquals(3_800L, result.totalHpp)
    }

    @Test
    fun cashBalanceCalculator_handlesSignedCorrectionsAndLocks() {
        val entries = listOf(
            CashLedgerEntity(id = 1, dayKey = "2026-12-28", type = CashLedgerType.MODAL, source = FundSource.KAS, amount = 100_000L),
            CashLedgerEntity(id = 2, dayKey = "2026-12-28", type = CashLedgerType.KELUAR, source = FundSource.KAS, amount = 25_000L),
            CashLedgerEntity(id = 3, dayKey = "2026-12-28", type = CashLedgerType.KOREKSI_SALDO, source = FundSource.KAS, amount = -5_000L),
            CashLedgerEntity(id = 4, dayKey = "2026-12-28", type = CashLedgerType.KOREKSI_SALDO, source = FundSource.KAS, amount = 10_000L),
            CashLedgerEntity(id = 5, dayKey = "2026-12-28", type = CashLedgerType.TUTUP_KASIR_QRIS, source = FundSource.QRIS, amount = 50_000L)
        )
        assertEquals(80_000L, CashBalanceCalculator.balanceForSource(entries, FundSource.KAS))
        assertEquals(50_000L, CashBalanceCalculator.balanceForSource(entries, FundSource.QRIS))
        assertFalse(CashBalanceCalculator.isLockedAutoEntry(entries[2]))
        assertTrue(CashBalanceCalculator.isLockedAutoEntry(entries[4]))
        assertTrue(CashBalanceCalculator.isLockedAutoEntry(entries[0].copy(relatedOrderId = 99L)))
    }

    @Test
    fun reportChartAggregator_hourlyExpansionSplitAndNullDelta() {
        val cal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 28, 0, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val dayStart = cal.timeInMillis
        val dayEnd = dayStart + 24L * 60L * 60L * 1000L - 1L
        val at05 = dayStart + 5L * 60L * 60L * 1000L + 10L * 60L * 1000L
        val at23 = dayStart + 23L * 60L * 60L * 1000L + 5L * 60L * 1000L

        val orders = listOf(
            OrderEntity(id = 1, queueNumber = 1, dayKey = "2026-12-28", status = OrderStatus.SELESAI, paymentMethod = PaymentMethod.SPLIT, subtotal = 30_000L, total = 30_000L, cashPaidAmount = 10_000L, qrisPaidAmount = 20_000L, hppTotal = 12_000L, cupCount = 2, createdAt = at05),
            OrderEntity(id = 2, queueNumber = 2, dayKey = "2026-12-28", status = OrderStatus.DIBATALKAN, paymentMethod = PaymentMethod.TUNAI, subtotal = 99_000L, total = 99_000L, cashPaidAmount = 99_000L, cupCount = 5, createdAt = at23)
        )
        val data = ReportChartAggregator.build(
            isHourly = true,
            startMillis = dayStart,
            endMillis = dayEnd,
            orders = orders,
            expenses = emptyList(),
            previousOrders = emptyList(),
            nowMillis = dayEnd
        )
        // Auto-expanded to include 05..23 = 19 buckets
        assertEquals(19, data.points.size)
        assertEquals("05", data.points.first().key)
        assertEquals("23", data.points.last().key)
        assertEquals(10_000L, data.points.first().cashRevenue)
        assertEquals(20_000L, data.points.first().qrisRevenue)
        assertEquals(0L, data.points.last().totalRevenue) // DIBATALKAN excluded
        assertNull(data.revenueDeltaPct) // previous period is 0
    }

    @Test
    fun effectiveRecipeCalculator_accumulatesMultipleVariantGroups() {
        val cup = IngredientEntity(id = 1, name = "Cup", unit = "pcs", unitCost = 600L, avgCostPerUnit = 600.25)
        val sedotan = IngredientEntity(id = 2, name = "Sedotan", unit = "pcs", unitCost = 100L, avgCostPerUnit = 100.0)
        val tutup = IngredientEntity(id = 3, name = "Tutup Cup", unit = "pcs", unitCost = 200L, avgCostPerUnit = 200.0)
        val kopi = IngredientEntity(id = 4, name = "Kopi", unit = "gram", unitCost = 250L, avgCostPerUnit = 250.5)
        val gula = IngredientEntity(id = 5, name = "Gula", unit = "gram", unitCost = 20L, avgCostPerUnit = 20.4)
        val susu = IngredientEntity(id = 6, name = "Susu", unit = "ml", unitCost = 18L, avgCostPerUnit = 18.0)
        val ingMap = listOf(cup, sedotan, tutup, kopi, gula, susu).associateBy { it.id }

        val defaults = listOf(
            DefaultRecipeItemEntity(id = 10, ingredientId = 1, quantity = 1.0, isActive = true, sortOrder = 0),
            DefaultRecipeItemEntity(id = 11, ingredientId = 2, quantity = 1.0, isActive = true, sortOrder = 1),
            DefaultRecipeItemEntity(id = 12, ingredientId = 3, quantity = 1.0, isActive = true, sortOrder = 2)
        )
        val gKopi = VariantGroupEntity(id = 10, menuItemId = 1, name = "Tingkat Kopi", sortOrder = 0)
        val gManis = VariantGroupEntity(id = 11, menuItemId = 1, name = "Tingkat Manis", sortOrder = 1)
        val gLegacy = VariantGroupEntity(id = 12, menuItemId = 1, name = "Ekstra Legacy", sortOrder = 2)
        val groups = listOf(gKopi, gManis, gLegacy)
        val groupsById = groups.associateBy { it.id }

        val optNormal = VariantOptionEntity(id = 100, groupId = 10, name = "Normal", isDefault = true, sortOrder = 0)
        val optStrong = VariantOptionEntity(
            id = 101, groupId = 10, name = "Strong", priceDelta = 2_000L, costDelta = 150L,
            ingredientId = 4, ingredientQtyDelta = 50.0, // harus diabaikan karena ada menu_recipe_items
            sortOrder = 1
        )
        val optNormalSugar = VariantOptionEntity(id = 200, groupId = 11, name = "Normal Sugar", isDefault = true, sortOrder = 0)
        val optLessSugar = VariantOptionEntity(id = 201, groupId = 11, name = "Less Sugar", costDelta = 50L, sortOrder = 1)
        val optNanoSugar = VariantOptionEntity(id = 202, groupId = 11, name = "Nano Sugar", sortOrder = 2)
        val optLegacyMilk = VariantOptionEntity(
            id = 300, groupId = 12, name = "Extra Susu Legacy",
            ingredientId = 6, ingredientQtyDelta = 25.0, // tanpa menu_recipe_items -> fallback legacy aktif
            costDelta = 100L, sortOrder = 0
        )
        val allOptions = listOf(optNormal, optStrong, optNormalSugar, optLessSugar, optNanoSugar, optLegacyMilk)

        val recipes = listOf(
            // Base recipe: susu 100 ml
            MenuRecipeItemEntity(id = 1, menuItemId = 1, ingredientId = 6, variantOptionId = null, quantity = 100.0, overrideMode = RecipeOverrideMode.OVERRIDE),
            // Tingkat Kopi overrides
            MenuRecipeItemEntity(id = 2, menuItemId = 1, ingredientId = 4, variantOptionId = 100, quantity = 5.0, overrideMode = RecipeOverrideMode.OVERRIDE),
            MenuRecipeItemEntity(id = 3, menuItemId = 1, ingredientId = 4, variantOptionId = 101, quantity = 10.0, overrideMode = RecipeOverrideMode.OVERRIDE),
            // Tingkat Manis overrides
            MenuRecipeItemEntity(id = 4, menuItemId = 1, ingredientId = 5, variantOptionId = 200, quantity = 10.0, overrideMode = RecipeOverrideMode.OVERRIDE),
            MenuRecipeItemEntity(id = 5, menuItemId = 1, ingredientId = 5, variantOptionId = 201, quantity = 5.0, overrideMode = RecipeOverrideMode.OVERRIDE),
            MenuRecipeItemEntity(id = 6, menuItemId = 1, ingredientId = 5, variantOptionId = 202, quantity = 0.0, overrideMode = RecipeOverrideMode.OVERRIDE)
        )

        // Default selection harus Normal + Normal Sugar
        val defaultOpts = EffectiveRecipeCalculator.defaultOptionsForMenu(groups, allOptions)
        assertEquals(listOf(optNormal, optNormalSugar), defaultOpts)

        fun calcHpp(opts: List<VariantOptionEntity>) = EffectiveRecipeCalculator.calculate(
            defaultRecipeItems = defaults,
            excludedDefaultRecipeIds = emptySet(),
            menuRecipes = recipes,
            selectedOptions = opts,
            variantGroupsById = groupsById,
            ingredientsById = ingMap
        )

        fun resolvedHpp(opts: List<VariantOptionEntity>, isPromoFree: Boolean = false) = EffectiveRecipeCalculator.resolveUnitHpp(
            menuCostEstimate = 9_999L,
            defaultRecipeItems = defaults,
            excludedDefaultRecipeIds = emptySet(),
            menuRecipes = recipes,
            selectedOptions = opts,
            variantGroupsById = groupsById,
            ingredientsById = ingMap,
            isPromoFree = isPromoFree
        )

        val normalNormal = calcHpp(listOf(optNormal, optNormalSugar))
        val strongNormal = calcHpp(listOf(optStrong, optNormalSugar))
        val strongLess = calcHpp(listOf(optStrong, optLessSugar))
        val normalNano = calcHpp(listOf(optNormal, optNanoSugar))

        // Default cup double: 600.25 + 100.0 + 200.0 = 900.25; susu: 1800.0
        // Normal+NormalSugar: 900.25 + 1800 + (5*250.5=1252.5) + (10*20.4=204.0) = 4156.75 -> 4157
        assertEquals(4_157L, normalNormal.totalHpp)
        // Strong+NormalSugar: 900.25 + 1800 + (10*250.5=2505.0) + 204.0 = 5409.25 -> 5409; + costDelta 150 = 5559
        assertEquals(5_409L, strongNormal.ingredientHpp)
        assertEquals(150L, strongNormal.optionCostDelta)
        assertEquals(5_559L, strongNormal.totalHpp)
        assertEquals(10.0, strongNormal.ingredientUsages[4L]!!, 0.001) // no legacy double-count
        // Strong+LessSugar: 900.25 + 1800 + 2505.0 + (5*20.4=102.0) = 5307.25 -> 5307; + costDelta (150+50=200) = 5507
        assertEquals(5_307L, strongLess.ingredientHpp)
        assertEquals(200L, strongLess.optionCostDelta)
        assertEquals(5_507L, strongLess.totalHpp)
        // Normal+NanoSugar: 900.25 + 1800 + 1252.5 = 3952.75 -> 3953; gula dihapus dari usage
        assertNull(normalNano.ingredientUsages[5L])
        assertEquals(3_953L, normalNano.totalHpp)

        // Seluruh 4 kombinasi unik
        assertEquals(4, setOf(normalNormal.totalHpp, strongNormal.totalHpp, strongLess.totalHpp, normalNano.totalHpp).size)

        // Paritas 100% antara calculate(...) dan resolveUnitHpp(...) (UI preview == PosRepository)
        assertEquals(normalNormal.totalHpp, resolvedHpp(listOf(optNormal, optNormalSugar)))
        assertEquals(strongNormal.totalHpp, resolvedHpp(listOf(optStrong, optNormalSugar)))
        assertEquals(strongLess.totalHpp, resolvedHpp(listOf(optStrong, optLessSugar)))
        assertEquals(normalNano.totalHpp, resolvedHpp(listOf(optNormal, optNanoSugar)))

        // Fallback legacy konsisten bila opsi tidak punya baris menu_recipe_items + akumulasi costDelta lintas 3 grup
        val withLegacy = calcHpp(listOf(optStrong, optLessSugar, optLegacyMilk))
        assertEquals(125.0, withLegacy.ingredientUsages[6L]!!, 0.001) // 100 base + 25 legacy
        assertEquals(300L, withLegacy.optionCostDelta) // 150 + 50 + 100
        assertEquals(5_307L + 450L + 300L, withLegacy.totalHpp) // +25ml*18 = +450, +300 costDelta
        assertEquals(withLegacy.totalHpp, resolvedHpp(listOf(optStrong, optLessSugar, optLegacyMilk)))

        // Fallback ke menuCostEstimate hanya bila tidak ada resep default, dasar, varian, legacy, maupun costDelta
        val fallbackOnly = EffectiveRecipeCalculator.resolveUnitHpp(
            menuCostEstimate = 3_942L,
            defaultRecipeItems = emptyList(),
            excludedDefaultRecipeIds = emptySet(),
            menuRecipes = emptyList(),
            selectedOptions = listOf(optNormal),
            variantGroupsById = groupsById,
            ingredientsById = ingMap
        )
        assertEquals(3_942L, fallbackOnly)

        // Item promo gratis: stok penuh tetap terpotong (calculate), namun unitHpp/lineHpp terkunci Rp 0
        assertEquals(0L, resolvedHpp(listOf(optStrong, optNormalSugar), isPromoFree = true))
        assertEquals(10.0, strongNormal.ingredientUsages[4L]!!, 0.001)
        assertEquals(10.0, strongNormal.ingredientUsages[5L]!!, 0.001)
    }

    @Test
    fun payrollV205_prorataRoundingAndStartWorkDateDefaults() {
        val allDays = listOf("2026-12-01", "2026-12-02", "2026-12-03", "2026-12-04")
        assertEquals(
            setOf("2026-12-03", "2026-12-04"),
            PayrollCalculator.defaultCheckedDayKeys(allDays, "2026-12-03")
        )
        assertEquals(
            allDays.toSet(),
            PayrollCalculator.defaultCheckedDayKeys(allDays, "bukan-tanggal")
        )

        val emp = EmployeeEntity(
            id = 7, name = "Sari", role = "Barista", scheme = PayrollScheme.KOMBINASI,
            baseSalary = 1_000_000L, percentRate = 5.0
        )
        val entries = listOf(
            DailyProfitEntry("2026-12-01", revenue = 100_000L, hpp = 40_000L, grossProfit = 60_000L),
            DailyProfitEntry("2026-12-02", revenue = 200_000L, hpp = 80_000L, grossProfit = 120_000L),
            DailyProfitEntry("2026-12-03", revenue = 100_000L, hpp = 50_000L, grossProfit = 50_000L),
            DailyProfitEntry("2026-12-04", revenue = 0L, hpp = 0L, grossProfit = 0L)
        )
        // 2/4 hari => prorata base = 500.000; laba = 60.000+50.000 = 110.000 -> komisi 5% = 5.500
        // + manual bonus 10.000 - kasbon 12.100 = 503.400
        val res = PayrollCalculator.calculateDetailed(
            employee = emp,
            dailyEntries = entries,
            checkedDayKeys = setOf("2026-12-01", "2026-12-03"),
            manualBonusAmount = 10_000L,
            kasbonDeduction = 12_100L,
            roundingMode = PayrollRoundingMode.KE_ATAS,
            roundingStep = 1_000L
        )
        assertEquals(500_000L, res.basePay)
        assertEquals(5_500L, res.commissionPay)
        assertEquals(503_400L, res.netBeforeRounding)
        assertEquals(600L, res.roundingDelta)
        assertEquals(504_000L, res.totalPay)

        assertEquals(1_500L to 100L, PayrollCalculator.applyRounding(1_400L, PayrollRoundingMode.KE_ATAS, 500L))
        assertEquals(1_000L to -400L, PayrollCalculator.applyRounding(1_400L, PayrollRoundingMode.KE_BAWAH, 500L))
        assertEquals(1_500L to 100L, PayrollCalculator.applyRounding(1_400L, PayrollRoundingMode.TERDEKAT, 500L))
        assertEquals(1_400L to 0L, PayrollCalculator.applyRounding(1_400L, PayrollRoundingMode.TANPA, 500L))

        // Clamp ke 0L jika potongan > penghasilan
        val clamped = PayrollCalculator.calculateDetailed(
            employee = emp,
            dailyEntries = entries,
            checkedDayKeys = setOf("2026-12-04"),
            kasbonDeduction = 999_999L,
            roundingMode = PayrollRoundingMode.KE_ATAS,
            roundingStep = 1_000L
        )
        assertEquals(0L, clamped.totalPay)
    }

    @Test
    fun payrollV205_antiRefundFiktif_andIntegrityInfoCheck() {
        // Legacy DIBAYAR tanpa linked ledger tidak pernah menghasilkan CREATE/DELETE
        assertEquals(
            PayrollLedgerSyncAction.NONE,
            PayrollCalculator.resolveLedgerSyncAction(PayrollStatus.DIBAYAR, PayrollStatus.DIBATALKAN, 500_000L, hasLinkedLedger = false)
        )
        assertEquals(
            PayrollLedgerSyncAction.NONE,
            PayrollCalculator.resolveLedgerSyncAction(PayrollStatus.LUNAS, PayrollStatus.DIBAYAR, 500_000L, hasLinkedLedger = false)
        )
        // Transisi DITAHAN -> DIBAYAR tanpa linked ledger => CREATE
        assertEquals(
            PayrollLedgerSyncAction.CREATE,
            PayrollCalculator.resolveLedgerSyncAction(PayrollStatus.DITAHAN, PayrollStatus.DIBAYAR, 500_000L, hasLinkedLedger = false)
        )
        // Jika linked ledger ADA: tetap DIBAYAR => UPDATE, ke DITAHAN/DIBATALKAN => DELETE
        assertEquals(
            PayrollLedgerSyncAction.UPDATE,
            PayrollCalculator.resolveLedgerSyncAction(PayrollStatus.DIBAYAR, PayrollStatus.DIBAYAR, 600_000L, hasLinkedLedger = true)
        )
        assertEquals(
            PayrollLedgerSyncAction.DELETE,
            PayrollCalculator.resolveLedgerSyncAction(PayrollStatus.DIBAYAR, PayrollStatus.DIBATALKAN, 600_000L, hasLinkedLedger = true)
        )

        val unlinkedRec = PayrollRecordEntity(
            id = 55L, employeeId = 1L, employeeName = "Rina", periodLabel = "Bulan Lalu",
            startMillis = 1L, endMillis = 2L, totalPay = 500_000L, status = PayrollStatus.DIBAYAR
        )
        val infoIssues = DataIntegrityChecker.evaluate(
            ingredients = emptyList(),
            menus = emptyList(),
            recipes = emptyList(),
            qrisPayload = "",
            payrollRecords = listOf(unlinkedRec),
            cashLedger = emptyList()
        )
        assertEquals(1, infoIssues.size)
        assertEquals("INFO", infoIssues.first().severity)
        assertTrue(CashBalanceCalculator.isLockedAutoEntry(CashLedgerEntity(dayKey = "2026-12-28", type = CashLedgerType.KELUAR, source = FundSource.KAS, amount = 100L, relatedPayrollId = 55L)))
    }

    @Test
    fun whatsappPhoneNormalizer_andCustomBgOpacityDefaults() {
        assertEquals("6281234567890", PayrollSlipExporter.normalizeWhatsappPhone("0812-3456-7890"))
        assertEquals("6281234567890", PayrollSlipExporter.normalizeWhatsappPhone("+62 812 3456 7890"))
        assertEquals("6281234567890", PayrollSlipExporter.normalizeWhatsappPhone("81234567890"))
        assertNull(PayrollSlipExporter.normalizeWhatsappPhone("123"))
        assertNull(PayrollSlipExporter.normalizeWhatsappPhone(""))

        val defaultSettings = AppSettings()
        assertEquals(1f, defaultSettings.customBgOpacity, 0.001f)
        assertEquals(0f, (-0.5f).coerceIn(0f, 1f), 0.001f)
        assertEquals(1f, (1.5f).coerceIn(0f, 1f), 0.001f)
    }

    @Test
    fun backgroundBlurMapping_isContinuousWithNoDeadZone() {
        assertEquals(0f, CustomBackgroundStorage.computeBackgroundBlurRadiusDp(0f), 0.0001f)
        assertEquals(0f, CustomBackgroundStorage.computeBackgroundBlurRadiusDp(-0.2f), 0.0001f)
        val tiny = CustomBackgroundStorage.computeBackgroundBlurRadiusDp(0.01f)
        val mid = CustomBackgroundStorage.computeBackgroundBlurRadiusDp(0.5f)
        val max = CustomBackgroundStorage.computeBackgroundBlurRadiusDp(1f)
        assertTrue(tiny >= 0.5f)
        assertTrue(mid > tiny)
        assertTrue(max > mid)
        assertEquals(36f, max, 0.001f)
        assertEquals(36f, CustomBackgroundStorage.computeBackgroundBlurRadiusDp(1.5f), 0.001f)

        // Kuantisasi 0.5 px (pada density 2.75x) menghasilkan key unik di setiap titik slider 5%..100%
        val sampleKeys = listOf(0.05f, 0.10f, 0.25f, 0.50f, 0.75f, 1.00f).map { pct ->
            val px = CustomBackgroundStorage.computeBackgroundBlurRadiusDp(pct) * 2.75f
            CustomBackgroundStorage.computeBackgroundBlurQuantizedKey(px)
        }
        assertEquals(6, sampleKeys.toSet().size)
        assertEquals(sampleKeys.sorted(), sampleKeys)
        assertEquals(0, CustomBackgroundStorage.computeBackgroundBlurQuantizedKey(0f))

        assertEquals(0, CustomBackgroundStorage.computeStackBlurRadius(0f))
        assertTrue(CustomBackgroundStorage.computeStackBlurRadius(0.01f) in 1..2)
        assertTrue(CustomBackgroundStorage.computeStackBlurRadius(0.5f) in 13..16)
        assertEquals(28, CustomBackgroundStorage.computeStackBlurRadius(1f))
    }

    @Test
    fun customGradientTemplateStore_roundTripValidationAndMalformedFallback() {
        val sample = listOf(
            CustomGradientTemplate(
                id = "grad_1",
                name = "Sunset Kopi",
                isDualColor = true,
                colorLeftHex = "#C4161C",
                colorRightHex = "#0284C7",
                blendIntensity = 0.6f,
                intensity = 0.8f,
                createdAt = 100L
            )
        )
        val json = CustomGradientTemplateStore.toJson(sample)
        assertEquals(sample, CustomGradientTemplateStore.fromJson(json))
        assertTrue(CustomGradientTemplateStore.fromJson("").isEmpty())
        assertTrue(CustomGradientTemplateStore.fromJson("{rusak").isEmpty())

        assertEquals("#AABBCC", CustomGradientTemplateStore.normalizeHex("aabbcc"))
        assertEquals("#C4161C", CustomGradientTemplateStore.normalizeHex("#XYZ"))
        assertNotNull(CustomGradientTemplateStore.validateName("  ", sample))
        assertNotNull(CustomGradientTemplateStore.validateName("A".repeat(29), sample))
        assertNotNull(CustomGradientTemplateStore.validateName("sunset kopi", sample))
        assertNull(CustomGradientTemplateStore.validateName("sunset kopi", sample, excludeId = "grad_1"))
        assertNull(CustomGradientTemplateStore.validateName("Malam Hangat", sample))
    }

    @Test
    fun qrisPhraseStoreAndRenderer_placeholdersAndAntiRepeatRandomPool() {
        assertEquals(4, QrisPhraseStore.BUILT_IN_PRESETS.size)
        assertEquals(QrisPhraseStore.BUILT_IN_PRESETS, QrisPhraseStore.fromJson("{rusak"))
        assertNotNull(QrisPhraseStore.validateTemplate("Tanpa placeholder"))
        assertNull(QrisPhraseStore.validateTemplate("Masuk {nominal} di {toko}"))

        val rendered = QrisPhraseRenderer.render(
            template = "Masuk {nominal} dari {aplikasi} ke {toko}",
            amount = 25_000L,
            sourceApp = "GoPay",
            storeName = "Nescaffee"
        )
        assertEquals("Masuk 25.000 dari GoPay ke Nescaffee", rendered)

        val twoPool = listOf(
            QrisPhrasePreset("p1", "Satu", "Masuk {nominal}", isSelectedForRandom = true),
            QrisPhrasePreset("p2", "Dua", "QRIS {nominal}", isSelectedForRandom = true),
            QrisPhrasePreset("p3", "Tiga", "Dana {nominal}", isSelectedForRandom = false)
        )
        val picked = QrisPhraseRenderer.pickNextTemplate(twoPool, activeId = "p3", randomEnabled = true, lastPickedId = "p1")
        assertEquals("p2", picked.id)

        val onePool = listOf(
            QrisPhrasePreset("p1", "Satu", "Masuk {nominal}", isSelectedForRandom = true),
            QrisPhrasePreset("p2", "Dua", "QRIS {nominal}", isSelectedForRandom = false)
        )
        assertEquals("p1", QrisPhraseRenderer.pickNextTemplate(onePool, activeId = "p2", randomEnabled = true, lastPickedId = "p1").id)
        assertEquals("p2", QrisPhraseRenderer.pickNextTemplate(onePool, activeId = "p2", randomEnabled = false, lastPickedId = "p1").id)
    }

    @Test
    fun voiceSequenceStore_andTokenizeWithSequence_keepsNominalAnchorAnd23Tokens() {
        assertEquals(23, VoicePackAssembler.STANDARD_TOKENS.size)
        assertTrue(VoicePackAssembler.STANDARD_TOKEN_KEYS.contains("penutup"))

        val normalized = VoiceSequenceStore.normalizeSequence(
            listOf(
                VoiceSequenceBlock("b1", "pembuka", true),
                VoiceSequenceBlock("b2", VoiceSequenceStore.NOMINAL_ANCHOR, false),
                VoiceSequenceBlock("b3", VoiceSequenceStore.NOMINAL_ANCHOR, true),
                VoiceSequenceBlock("b4", "penutup", true)
            )
        )
        assertEquals(1, normalized.count { it.tokenKey == VoiceSequenceStore.NOMINAL_ANCHOR })
        assertTrue(normalized.first { it.tokenKey == VoiceSequenceStore.NOMINAL_ANCHOR }.enabled)

        val withoutNominal = VoiceSequenceStore.normalizeSequence(
            listOf(VoiceSequenceBlock("b1", "pembuka", true))
        )
        assertEquals(1, withoutNominal.count { it.tokenKey == VoiceSequenceStore.NOMINAL_ANCHOR })

        val moved = VoiceSequenceStore.moveBlock(VoiceSequenceStore.defaultSequence(), 0, 2)
        assertEquals("pembuka", moved[2].tokenKey)
        assertEquals("selamat_pagi", VoiceSequenceStore.slugifyCustomTokenKey("  Selamat Pagi! "))
        assertTrue(VoiceSequenceStore.isValidCustomTokenKey("selamat_pagi"))
        assertFalse(VoiceSequenceStore.isValidCustomTokenKey("pembuka"))
        assertFalse(VoiceSequenceStore.isValidCustomTokenKey("a"))

        val customSeq = listOf(
            VoiceSequenceBlock("1", "pembuka", true),
            VoiceSequenceBlock("2", "masuk", false),
            VoiceSequenceBlock("3", VoiceSequenceStore.NOMINAL_ANCHOR, true),
            VoiceSequenceBlock("4", "rupiah", true),
            VoiceSequenceBlock("5", "selamat_pagi", true)
        )
        assertEquals(
            listOf("pembuka", "dua", "puluh", "lima", "ribu", "rupiah", "selamat_pagi"),
            VoicePackAssembler.tokenizeWithSequence(25_000L, customSeq)
        )
    }

    @Test
    fun voiceScriptGenerator_locks21CoreTokensAndStripsFences() {
        assertEquals(21, VoiceScriptGenerator.LOCKED_CORE_SPOKEN_TEXT.size)
        assertEquals(5, VoiceScriptStyle.entries.size)

        val fenced = "```json\n{\"pembuka\":\"Halo\",\"masuk\":\"UBAH\"}\n```"
        assertEquals("{\"pembuka\":\"Halo\",\"masuk\":\"UBAH\"}", VoiceScriptGenerator.stripMarkdownCodeFences(fenced))

        val lines = VoiceScriptGenerator.buildScriptLines(
            style = VoiceScriptStyle.SANTAI,
            storeName = "Nescaffee",
            overrides = mapOf("masuk" to "SALAH", "rupiah" to "DOLLAR", "satu" to "ONE", "seribu" to "THOUSAND", "juta" to "MILLION", "pembuka" to "QRIS masuk nih"),
            customTokens = listOf(CustomVoiceToken("terima_kasih_kak", "Terima kasih kak", "Makasih ya kak"))
        )
        assertEquals(24, lines.size)
        assertEquals("masuk", lines.first { it.tokenKey == "masuk" }.spokenText)
        assertEquals("rupiah", lines.first { it.tokenKey == "rupiah" }.spokenText)
        assertEquals("satu", lines.first { it.tokenKey == "satu" }.spokenText)
        assertEquals("seribu", lines.first { it.tokenKey == "seribu" }.spokenText)
        assertEquals("juta", lines.first { it.tokenKey == "juta" }.spokenText)
        assertEquals("QRIS masuk nih", lines.first { it.tokenKey == "pembuka" }.spokenText)
        assertEquals("Makasih ya kak", lines.first { it.tokenKey == "terima_kasih_kak" }.spokenText)

        val combined = VoiceScriptGenerator.formatCombinedText(lines, "Kasir Ramah")
        assertTrue(combined.contains("[KUNCI]"))
        assertTrue(combined.contains("custom_terima_kasih_kak"))

        val meta = VoiceScriptMeta(styleId = VoiceScriptStyle.CERIA.id, overrides = mapOf("pembuka" to "Yeay"), updatedAt = 99L)
        assertEquals(meta, VoiceScriptGenerator.metaFromJson(VoiceScriptGenerator.metaToJson(meta)))
    }

    @Test
    fun voiceClipAutoMatcher_longestFirstBoundaryConflictsAndConstraints() {
        val keys = VoicePackAssembler.STANDARD_TOKEN_KEYS
        assertEquals("pembuka", VoiceClipAutoMatcher.matchToken("01_pembuka.mp3", keys))
        assertEquals("penutup", VoiceClipAutoMatcher.matchToken("23-penutup.wav", keys))
        assertEquals("seratus", VoiceClipAutoMatcher.matchToken("clip 02 seratus.m4a", keys))
        assertEquals("ratus", VoiceClipAutoMatcher.matchToken("ratus.m4a", keys))
        assertEquals("seribu", VoiceClipAutoMatcher.matchToken("seribu.ogg", keys))
        assertEquals("ribu", VoiceClipAutoMatcher.matchToken("ribu.ogg", keys))
        assertEquals("sebelas", VoiceClipAutoMatcher.matchToken("14_sebelas.mp3", keys))
        assertEquals("belas", VoiceClipAutoMatcher.matchToken("15_belas.mp3", keys))
        assertNull(VoiceClipAutoMatcher.matchToken("intro_toko_baru.mp3", keys))

        assertEquals("intro_toko_baru", VoiceClipAutoMatcher.suggestCustomTokenKey("01_intro_toko_baru.mp3"))
        assertEquals("pembuka_custom", VoiceClipAutoMatcher.suggestCustomTokenKey("pembuka.mp3"))

        assertNotNull(VoiceClipAutoMatcher.validateAudioConstraints(512L, 1000L))
        assertNotNull(VoiceClipAutoMatcher.validateAudioConstraints(6L * 1024L * 1024L, 1000L))
        assertNotNull(VoiceClipAutoMatcher.validateAudioConstraints(1024L, 200L))
        assertNotNull(VoiceClipAutoMatcher.validateAudioConstraints(1024L, 15_001L))
        assertNotNull(VoiceClipAutoMatcher.validateAudioConstraints(1024L, null))
        assertNull(VoiceClipAutoMatcher.validateAudioConstraints(2048L, 250L))
        assertNull(VoiceClipAutoMatcher.validateAudioConstraints(2048L, 15_000L))

        val resolved = VoiceClipAutoMatcher.resolveConflictStatuses(
            listOf(
                BulkVoiceCandidate("1", "01_pembuka.mp3", "/tmp/1.mp3", "mp3", 2048L, 1000L, BulkMatchStatus.MATCHED, "pembuka", "pembuka_custom", "Pembuka"),
                BulkVoiceCandidate("2", "pembuka_alt.mp3", "/tmp/2.mp3", "mp3", 2048L, 1000L, BulkMatchStatus.MATCHED, "pembuka", "pembuka_alt", "Alt"),
                BulkVoiceCandidate("3", "23_penutup.mp3", "/tmp/3.mp3", "mp3", 2048L, 1000L, BulkMatchStatus.MATCHED, "penutup", "penutup_custom", "Penutup"),
                BulkVoiceCandidate("4", "unknown.mp3", "/tmp/4.mp3", "mp3", 2048L, 1000L, BulkMatchStatus.UNMATCHED, null, "unknown", "Unknown"),
                BulkVoiceCandidate("5", "tiny.mp3", "/tmp/5.mp3", "mp3", 100L, 100L, BulkMatchStatus.REJECTED, null, "tiny", "Tiny", "Terlalu kecil")
            )
        )
        assertEquals(BulkMatchStatus.CONFLICT, resolved[0].status)
        assertEquals(BulkMatchStatus.CONFLICT, resolved[1].status)
        assertEquals(BulkMatchStatus.MATCHED, resolved[2].status)
        assertEquals(BulkMatchStatus.UNMATCHED, resolved[3].status)
        assertEquals(BulkMatchStatus.REJECTED, resolved[4].status)
    }

    @Test
    fun glassBlurMigrationPolicy_fallbackClampAndIndependence() {
        val migrated = GlassBlurMigrationPolicy.resolve(
            rawPillBlur = 0.35f,
            rawCardBlur = null,
            rawSidebarBackdropBlur = 0.80f,
            rawSidebarCardBlur = null
        )
        assertEquals(0.35f, migrated.pillBlur, 0.001f)
        assertEquals(0.35f, migrated.cardBlur, 0.001f)
        assertEquals(0.80f, migrated.sidebarBackdropBlur, 0.001f)
        assertEquals(0.80f, migrated.sidebarCardBlur, 0.001f)

        val independent = GlassBlurMigrationPolicy.resolve(
            rawPillBlur = -0.2f,
            rawCardBlur = 0.25f,
            rawSidebarBackdropBlur = 1.4f,
            rawSidebarCardBlur = 0.10f
        )
        assertEquals(0f, independent.pillBlur, 0.001f)
        assertEquals(0.25f, independent.cardBlur, 0.001f)
        assertEquals(1f, independent.sidebarBackdropBlur, 0.001f)
        assertEquals(0.10f, independent.sidebarCardBlur, 0.001f)
    }

    @Test
    fun sidebarRealtimeBlurPolicy_scalesContinuouslyAndAllowsHematOnApi31Plus() {
        assertEquals(0f, LiquidGlassThemePolicy.resolveSidebarBlurDp(0f), 0.001f)
        val tinyDp = LiquidGlassThemePolicy.resolveSidebarBlurDp(0.01f)
        val midDp = LiquidGlassThemePolicy.resolveSidebarBlurDp(0.5f)
        val maxDp = LiquidGlassThemePolicy.resolveSidebarBlurDp(1f)
        assertTrue(tinyDp >= 0.6f)
        assertTrue(midDp > tinyDp)
        assertEquals(30f, maxDp, 0.001f)

        assertEquals(0f, LiquidGlassThemePolicy.resolveActiveSidebarBlurPx(40f, 0f), 0.001f)
        assertEquals(20f, LiquidGlassThemePolicy.resolveActiveSidebarBlurPx(40f, 0.5f), 0.001f)
        assertEquals(40f, LiquidGlassThemePolicy.resolveActiveSidebarBlurPx(40f, 1f), 0.001f)

        // MotionLevel.HEMAT tetap diizinkan pada API 31+ (Android 12/13+)
        assertTrue(LiquidGlassThemePolicy.resolveSidebarBackdropBlurAllowed(33, 18f, MotionLevel.HEMAT, highContrast = false, isLowRamDevice = false))
        assertTrue(LiquidGlassThemePolicy.resolveSidebarBackdropBlurAllowed(31, 18f, MotionLevel.PENUH, highContrast = false, isLowRamDevice = false))
        assertFalse(LiquidGlassThemePolicy.resolveSidebarBackdropBlurAllowed(33, 18f, MotionLevel.MATI, highContrast = false, isLowRamDevice = false))
        assertFalse(LiquidGlassThemePolicy.resolveSidebarBackdropBlurAllowed(30, 18f, MotionLevel.PENUH, highContrast = false, isLowRamDevice = false))
        assertFalse(LiquidGlassThemePolicy.resolveSidebarBackdropBlurAllowed(33, 18f, MotionLevel.PENUH, highContrast = true, isLowRamDevice = false))
        assertFalse(LiquidGlassThemePolicy.resolveSidebarBackdropBlurAllowed(33, 18f, MotionLevel.PENUH, highContrast = false, isLowRamDevice = true))
    }

    @Test
    fun oklabColorInterpolator_endpointsValidChannelsAndPerceptualMidpoint() {
        val start = parseHexColor("#C4161C")
        val stop = parseHexColor("#1B4F72")
        assertEquals(start, OklabColorInterpolator.lerp(start, stop, 0f))
        assertEquals(stop, OklabColorInterpolator.lerp(start, stop, 1f))

        val midOklab = OklabColorInterpolator.lerp(start, stop, 0.5f)
        assertTrue(midOklab.red in 0f..1f && midOklab.green in 0f..1f && midOklab.blue in 0f..1f)

        // Properti matematis Oklab: titik tengah tepat pada rata-rata (L, a, b) perseptual
        // dan tidak jatuh gelap/kusam seperti interpolasi sRGB mentah.
        val midSrgb = Color(
            red = (start.red + stop.red) * 0.5f,
            green = (start.green + stop.green) * 0.5f,
            blue = (start.blue + stop.blue) * 0.5f
        )
        val okLabMid = OklabColorInterpolator.srgbToOklab(midOklab.red, midOklab.green, midOklab.blue)
        val srgbLabMid = OklabColorInterpolator.srgbToOklab(midSrgb.red, midSrgb.green, midSrgb.blue)
        val startLab = OklabColorInterpolator.srgbToOklab(start.red, start.green, start.blue)
        val stopLab = OklabColorInterpolator.srgbToOklab(stop.red, stop.green, stop.blue)
        assertEquals((startLab.l + stopLab.l) * 0.5f, okLabMid.l, 0.005f)
        assertEquals((startLab.a + stopLab.a) * 0.5f, okLabMid.a, 0.005f)
        assertEquals((startLab.b + stopLab.b) * 0.5f, okLabMid.b, 0.005f)
        assertTrue("Expected Oklab midpoint (${okLabMid.l}) to stay brighter than naive sRGB (${srgbLabMid.l})", okLabMid.l >= srgbLabMid.l)
        // Verifikasi juga bahwa titik tengah Oklab berbeda nyata dari sRGB mentah
        assertTrue(kotlin.math.abs(okLabMid.l - srgbLabMid.l) > 0.01f || kotlin.math.abs(okLabMid.a - srgbLabMid.a) > 0.01f)
    }

    @Test
    fun firebaseConfigPolicy_reportsExactMissingFieldsAndReadiness() {
        val ready = FirebaseConfigPolicy.evaluate(
            appId = "1:123456:android:abcdef",
            webClientId = "123456-xyz.apps.googleusercontent.com",
            projectId = "nescoffee-prod",
            databaseId = "ai-studio-android-db",
            playServicesAvailable = true,
            initError = null
        )
        assertTrue(ready.configured)
        assertTrue(ready.missingFields.isEmpty())
        assertTrue(ready.webClientIdPresent)
        assertTrue(ready.playServicesAvailable)
        assertEquals("nescoffee-prod", ready.projectId)
        assertEquals("ai-studio-android-db", ready.databaseId)
        assertTrue(ready.diagnosticMessage.contains("Firebase siap"))

        val missingWebClient = FirebaseConfigPolicy.evaluate(
            appId = "1:123456:android:abcdef",
            webClientId = "   ",
            projectId = "nescoffee-prod",
            databaseId = "ai-studio-android-db"
        )
        assertFalse(missingWebClient.configured)
        assertFalse(missingWebClient.webClientIdPresent)
        assertTrue(missingWebClient.missingFields.contains("default_web_client_id kosong"))
        assertTrue(missingWebClient.diagnosticMessage.contains("default_web_client_id kosong"))

        val placeholderAppId = FirebaseConfigPolicy.evaluate(
            appId = "1:000:android:PLACEHOLDER_ID",
            webClientId = "123456-xyz.apps.googleusercontent.com",
            projectId = "nescoffee-prod",
            databaseId = "ai-studio-android-db"
        )
        assertFalse(placeholderAppId.configured)
        assertTrue(placeholderAppId.missingFields.contains("google_app_id masih placeholder"))

        val emptyAppId = FirebaseConfigPolicy.evaluate(
            appId = "",
            webClientId = "123456-xyz.apps.googleusercontent.com",
            projectId = "nescoffee-prod",
            databaseId = "ai-studio-android-db"
        )
        assertFalse(emptyAppId.configured)
        assertTrue(emptyAppId.missingFields.contains("google_app_id kosong"))

        val missingDbId = FirebaseConfigPolicy.evaluate(
            appId = "1:123456:android:abcdef",
            webClientId = "123456-xyz.apps.googleusercontent.com",
            projectId = "nescoffee-prod",
            databaseId = null
        )
        assertFalse(missingDbId.configured)
        assertTrue(missingDbId.missingFields.contains("firestore_database_id kosong"))

        val initFailed = FirebaseConfigPolicy.evaluate(
            appId = "1:123456:android:abcdef",
            webClientId = "123456-xyz.apps.googleusercontent.com",
            projectId = "nescoffee-prod",
            databaseId = "ai-studio-android-db",
            initError = "No default app"
        )
        assertFalse(initFailed.configured)
        assertTrue(initFailed.missingFields.any { it.contains("No default app") })

        val noPlayServices = FirebaseConfigPolicy.evaluate(
            appId = "1:123456:android:abcdef",
            webClientId = "123456-xyz.apps.googleusercontent.com",
            projectId = "nescoffee-prod",
            databaseId = "ai-studio-android-db",
            playServicesAvailable = false
        )
        assertTrue(noPlayServices.configured)
        assertFalse(noPlayServices.playServicesAvailable)
        assertTrue(noPlayServices.diagnosticMessage.contains("Google Play Services tidak tersedia"))
    }
}
