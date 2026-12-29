package com.aistudio.nescoffee.kasirpos.data.db.entity

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object PayrollScheme {
    const val TETAP = "TETAP"
    const val PERSEN_LABA = "PERSEN_LABA"
    const val KOMBINASI = "KOMBINASI"

    val ACTIVE_SCHEMES: List<String> = listOf(TETAP, PERSEN_LABA, KOMBINASI)

    fun normalize(raw: String?): String = when (raw?.trim()?.uppercase()) {
        "PERSEN_OMZET", PERSEN_LABA -> PERSEN_LABA
        KOMBINASI -> KOMBINASI
        else -> TETAP
    }

    fun label(scheme: String): String = when (normalize(scheme)) {
        PERSEN_LABA -> "% Laba Kotor"
        KOMBINASI -> "Kombinasi"
        else -> "Tetap"
    }
}

object PayrollStatus {
    const val DIBAYAR = "DIBAYAR"
    const val DITAHAN = "DITAHAN"
    const val DIBATALKAN = "DIBATALKAN"

    // Konstanta kompatibilitas legacy v1–v3
    const val LUNAS = "LUNAS"
    const val BELUM_DIBAYAR = "BELUM_DIBAYAR"

    val ACTIVE_STATUSES: List<String> = listOf(DIBAYAR, DITAHAN, DIBATALKAN)

    fun normalize(raw: String?): String = when (raw?.trim()?.uppercase()) {
        DIBAYAR, LUNAS -> DIBAYAR
        DITAHAN, BELUM_DIBAYAR -> DITAHAN
        DIBATALKAN -> DIBATALKAN
        else -> DIBAYAR
    }

    fun isPaid(raw: String?): Boolean = normalize(raw) == DIBAYAR

    fun label(raw: String?): String = when (normalize(raw)) {
        DIBAYAR -> "Dibayar"
        DITAHAN -> "Ditahan"
        else -> "Dibatalkan"
    }
}

@Immutable
@Entity(
    tableName = "employees",
    indices = [Index(value = ["isActive"]), Index(value = ["createdAt"])]
)
data class EmployeeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val role: String,
    val phone: String = "",
    val scheme: String = PayrollScheme.TETAP,
    val baseSalary: Long = 0L,
    val percentRate: Double = 0.0,
    val bonusTargetRevenue: Long = 0L,
    val bonusAmount: Long = 0L,
    val isActive: Boolean = true,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val startWorkDate: String? = null
)

@Immutable
@Entity(
    tableName = "payroll_records",
    indices = [
        Index(value = ["employeeId"]),
        Index(value = ["createdAt"]),
        Index(value = ["startMillis", "endMillis"])
    ]
)
data class PayrollRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val employeeId: Long,
    val employeeName: String,
    val periodLabel: String,
    val startMillis: Long,
    val endMillis: Long,
    val revenueBase: Long = 0L,
    val profitBase: Long = 0L,
    val basePay: Long = 0L,
    val commissionPay: Long = 0L,
    val bonusPay: Long = 0L,
    val kasbonDeduction: Long = 0L,
    val totalPay: Long = 0L,
    val fundSource: String = FundSource.KAS,
    val status: String = PayrollStatus.DIBAYAR,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val checkedDayKeysCsv: String = "",
    val totalDaysInPeriod: Int = 0,
    val checkedDaysCount: Int = 0,
    val roundingMode: String = "TANPA",
    val roundingStep: Long = 0L,
    val roundingDelta: Long = 0L,
    val manualBonusAmount: Long = 0L,
    val bonusNote: String = "",
    val deductionNote: String = "",
    val paidAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@Immutable
@Entity(
    tableName = "voice_packs",
    indices = [Index(value = ["isActive"])]
)
data class VoicePackEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String = "",
    val chimeVariantId: String = "koin_masuk",
    val pitch: Float = 1.0f,
    val speed: Float = 1.0f,
    val tokenGapMs: Int = 60,
    val phrasePrefix: String = "pembuka",
    val phraseSuffix: String = "masuk",
    val isBuiltIn: Boolean = true,
    val isActive: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Immutable
@Entity(
    tableName = "voice_clips",
    foreignKeys = [
        ForeignKey(
            entity = VoicePackEntity::class,
            parentColumns = ["id"],
            childColumns = ["packId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["packId"]),
        Index(value = ["packId", "tokenKey"], unique = true)
    ]
)
data class VoiceClipEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val packId: String,
    val tokenKey: String,
    val filePath: String,
    val durationMs: Long = 0L,
    val updatedAt: Long = System.currentTimeMillis()
)
