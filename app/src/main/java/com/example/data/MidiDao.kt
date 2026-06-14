package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MidiDao {
    @Query("SELECT * FROM midi_templates ORDER BY timestamp DESC")
    fun getAllTemplates(): Flow<List<MidiTemplate>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(template: MidiTemplate): Long

    @Query("DELETE FROM midi_templates WHERE id = :id")
    suspend fun deleteTemplateById(id: Int)

    @Query("SELECT * FROM midi_controls WHERE templateId = :templateId")
    fun getControlsForTemplate(templateId: Int): Flow<List<MidiControl>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertControl(control: MidiControl)
    
    @Update
    suspend fun updateControl(control: MidiControl)

    @Query("DELETE FROM midi_controls WHERE id = :id")
    suspend fun deleteControlById(id: Int)
}
