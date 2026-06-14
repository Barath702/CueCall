package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CallRepository
import com.example.data.ScheduledCall
import com.example.service.AlarmService
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val repository: CallRepository,
    private val alarmService: AlarmService
) : ViewModel() {

    val calls: StateFlow<List<ScheduledCall>> = repository.allCalls
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    suspend fun getCallById(id: Int): ScheduledCall? = repository.getCallById(id)

    fun saveCall(id: Int?, contactName: String, phoneNumber: String, scheduledAt: Long, repeatType: String) {
        viewModelScope.launch {
            if (id == null) {
                val call = ScheduledCall(
                    contactName = contactName,
                    phoneNumber = phoneNumber,
                    scheduledAt = scheduledAt,
                    repeatType = repeatType,
                    status = "pending"
                )
                val newId = repository.insertCall(call).toInt()
                alarmService.scheduleAlarm(newId, scheduledAt - 10_000L) // 10 seconds prior for countdown
            } else {
                val call = repository.getCallById(id) ?: return@launch
                val updatedCall = call.copy(
                    contactName = contactName,
                    phoneNumber = phoneNumber,
                    scheduledAt = scheduledAt,
                    repeatType = repeatType,
                    status = "pending"
                )
                repository.updateCall(updatedCall)
                alarmService.scheduleAlarm(id, scheduledAt - 10_000L)
            }
        }
    }

    fun executeCallNow(call: ScheduledCall, context: android.content.Context) {
        viewModelScope.launch {
            repository.updateCall(call.copy(status = "fired"))
            
            if (call.repeatType == "daily") {
                val nextTime = call.scheduledAt + 24 * 60 * 60 * 1000L
                val newCall = call.copy(id = 0, scheduledAt = nextTime, status = "pending")
                val newId = repository.insertCall(newCall).toInt()
                alarmService.scheduleAlarm(newId, nextTime - 10_000L)
            } else if (call.repeatType == "weekly") {
                val nextTime = call.scheduledAt + 7 * 24 * 60 * 60 * 1000L
                val newCall = call.copy(id = 0, scheduledAt = nextTime, status = "pending")
                val newId = repository.insertCall(newCall).toInt()
                alarmService.scheduleAlarm(newId, nextTime - 10_000L)
            }
            
            val callIntent = android.content.Intent(android.content.Intent.ACTION_CALL).apply {
                data = android.net.Uri.parse("tel:${call.phoneNumber}")
            }
            try {
                context.startActivity(callIntent)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun deleteCall(call: ScheduledCall) {
        viewModelScope.launch {
            alarmService.cancelAlarm(call.id)
            repository.deleteCall(call.id)
        }
    }
}
