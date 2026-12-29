package com.aistudio.nescoffee.kasirpos.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.aistudio.nescoffee.kasirpos.data.db.entity.EmployeeEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.PayrollRecordEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.VoiceClipEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.VoicePackEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PayrollDao {
    @Query("SELECT * FROM employees ORDER BY isActive DESC, name ASC")
    fun observeEmployees(): Flow<List<EmployeeEntity>>
    @Query("SELECT * FROM employees WHERE id = :id LIMIT 1")
    fun observeEmployeeById(id: Long): Flow<EmployeeEntity?>
    @Query("SELECT * FROM employees WHERE id = :id LIMIT 1")
    suspend fun getEmployeeById(id: Long): EmployeeEntity?
    @Query("SELECT * FROM employees ORDER BY name ASC")
    suspend fun getAllEmployees(): List<EmployeeEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEmployee(employee: EmployeeEntity): Long
    @Update
    suspend fun updateEmployee(employee: EmployeeEntity)
    @Query("DELETE FROM employees WHERE id = :id")
    suspend fun deleteEmployeeById(id: Long)

    @Query("SELECT * FROM payroll_records ORDER BY createdAt DESC")
    fun observeAllPayrollRecords(): Flow<List<PayrollRecordEntity>>
    @Query("SELECT * FROM payroll_records WHERE employeeId = :employeeId ORDER BY createdAt DESC")
    fun observePayrollForEmployee(employeeId: Long): Flow<List<PayrollRecordEntity>>
    @Query("SELECT * FROM payroll_records WHERE id = :id LIMIT 1")
    suspend fun getPayrollRecordById(id: Long): PayrollRecordEntity?
    @Query("SELECT * FROM payroll_records ORDER BY createdAt DESC")
    suspend fun getAllPayrollRecords(): List<PayrollRecordEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPayrollRecord(record: PayrollRecordEntity): Long
    @Update
    suspend fun updatePayrollRecord(record: PayrollRecordEntity)
    @Query("DELETE FROM payroll_records WHERE id = :id")
    suspend fun deletePayrollRecordById(id: Long)

    @Query("DELETE FROM employees")
    suspend fun clearEmployees()
    @Query("DELETE FROM payroll_records")
    suspend fun clearPayrollRecords()
}

@Dao
interface VoicePackDao {
    @Query("SELECT * FROM voice_packs ORDER BY isBuiltIn DESC, name ASC")
    fun observeVoicePacks(): Flow<List<VoicePackEntity>>
    @Query("SELECT * FROM voice_packs WHERE isActive = 1 LIMIT 1")
    fun observeActiveVoicePack(): Flow<VoicePackEntity?>
    @Query("SELECT * FROM voice_packs ORDER BY isBuiltIn DESC, name ASC")
    suspend fun getAllVoicePacks(): List<VoicePackEntity>
    @Query("SELECT * FROM voice_packs WHERE id = :id LIMIT 1")
    suspend fun getVoicePackById(id: String): VoicePackEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVoicePack(pack: VoicePackEntity)
    @Query("UPDATE voice_packs SET isActive = CASE WHEN id = :packId THEN 1 ELSE 0 END")
    suspend fun setActiveVoicePack(packId: String)

    @Query("SELECT * FROM voice_clips WHERE packId = :packId")
    fun observeClipsForPack(packId: String): Flow<List<VoiceClipEntity>>
    @Query("SELECT * FROM voice_clips WHERE packId = :packId")
    suspend fun getClipsForPack(packId: String): List<VoiceClipEntity>
    @Query("SELECT * FROM voice_clips")
    suspend fun getAllClips(): List<VoiceClipEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClip(clip: VoiceClipEntity): Long
    @Query("DELETE FROM voice_clips WHERE packId = :packId AND tokenKey = :tokenKey")
    suspend fun deleteClip(packId: String, tokenKey: String)

    @Query("DELETE FROM voice_packs")
    suspend fun clearVoicePacks()
    @Query("DELETE FROM voice_clips")
    suspend fun clearVoiceClips()
}
