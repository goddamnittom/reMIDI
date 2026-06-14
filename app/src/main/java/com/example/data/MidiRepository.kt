package com.example.data

import kotlinx.coroutines.flow.Flow

class MidiRepository(private val midiDao: MidiDao) {
    val allTemplates: Flow<List<MidiTemplate>> = midiDao.getAllTemplates()

    suspend fun insertTemplate(template: MidiTemplate): Long = midiDao.insertTemplate(template)
    
    suspend fun deleteTemplateById(id: Int) = midiDao.deleteTemplateById(id)

    fun getControlsForTemplate(templateId: Int): Flow<List<MidiControl>> = midiDao.getControlsForTemplate(templateId)

    suspend fun insertControl(control: MidiControl) = midiDao.insertControl(control)
    
    suspend fun updateControl(control: MidiControl) = midiDao.updateControl(control)

    suspend fun deleteControlById(id: Int) = midiDao.deleteControlById(id)
}
