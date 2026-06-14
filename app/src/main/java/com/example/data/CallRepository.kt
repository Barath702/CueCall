package com.example.data

import kotlinx.coroutines.flow.Flow

class CallRepository(private val dao: ScheduledCallDao) {

    val allCalls: Flow<List<ScheduledCall>> = dao.getAllCalls()

    suspend fun insertCall(call: ScheduledCall): Long = dao.insertCall(call)

    suspend fun updateCall(call: ScheduledCall) = dao.updateCall(call)

    suspend fun deleteCall(id: Int) = dao.deleteCallById(id)
    
    suspend fun getCallById(id: Int): ScheduledCall? = dao.getCallById(id)
}
