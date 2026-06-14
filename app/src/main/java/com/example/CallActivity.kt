package com.example

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.em
import com.example.data.AppDatabase
import com.example.data.ScheduledCall
import com.example.service.AlarmService
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class CallActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Wake device and show over lock screen
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as android.app.KeyguardManager
            keyguardManager.requestDismissKeyguard(this, null)
        } else {
            window.addFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        val callId = intent.getIntExtra("CALL_ID", -1)
        if (callId == -1) {
            finish()
            return
        }

        setContent {
            val sharedPrefs = getSharedPreferences("CueCallPrefs", Context.MODE_PRIVATE)
            val useJosefin = sharedPrefs.getBoolean("use_josefin_font", true)
            MyApplicationTheme(useJosefin = useJosefin) {
                val db = remember { AppDatabase.getDatabase(this).scheduledCallDao() }
                val alarmService = remember { AlarmService(this) }
                val scope = rememberCoroutineScope()
                var call by remember { mutableStateOf<ScheduledCall?>(null) }
                var countdown by remember { mutableIntStateOf(10) }
                var cancelled by remember { mutableStateOf(false) }
                var calledNow by remember { mutableStateOf(false) }

                DisposableEffect(Unit) {
                    onDispose {
                        // Empty dispose
                    }
                }

                LaunchedEffect(callId) {
                    call = db.getCallById(callId)
                    
                    if (call != null && !cancelled && !calledNow) {
                        for (i in 10 downTo 1) {
                            if (cancelled || calledNow) break
                            countdown = i
                            delay(1000)
                        }
                        
                        if (!cancelled && !calledNow) {
                            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                            notificationManager.cancel(callId)
                            executeCall(call!!)
                        }
                    } else if (call == null) {
                        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                        notificationManager.cancel(callId)
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = DeepNavy
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (call != null) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(top = 64.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(100.dp)
                                        .background(ElectricBlue.copy(alpha = 0.2f), androidx.compose.foundation.shape.CircleShape)
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Call,
                                        contentDescription = null,
                                        tint = ElectricBlue,
                                        modifier = Modifier.size(48.dp)
                                    )
                                }
                                
                                Spacer(Modifier.height(32.dp))
                                
                                Text(
                                    "Calling in $countdown...",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ElectricBlue,
                                    letterSpacing = 2.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                
                                Spacer(Modifier.height(16.dp))
                                
                                Text(
                                    call!!.contactName,
                                    style = MaterialTheme.typography.displayMedium,
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                    fontWeight = FontWeight.Black,
                                    lineHeight = 1.1.em
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    call!!.phoneNumber,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MutedText
                                )
                            }
                            
                            if (cancelled) {
                                Text("Call Cancelled", style = MaterialTheme.typography.headlineMedium, color = Color(0xFFF87171))
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            calledNow = true
                                            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                                            notificationManager.cancel(callId)
                                            executeCall(call!!)
                                        },
                                        modifier = Modifier.fillMaxWidth().height(64.dp),
                                        shape = RoundedCornerShape(24.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                                    ) {
                                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(24.dp))
                                        Spacer(Modifier.width(12.dp))
                                        Text("Call Now", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                    }
                                    
                                    Button(
                                        onClick = { 
                                            cancelled = true
                                            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                                            notificationManager.cancel(callId)
                                            scope.launch {
                                                db.updateCall(call!!.copy(status = "cancelled"))
                                                finish()
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth().height(64.dp),
                                        shape = RoundedCornerShape(24.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SurfaceColor,
                                            contentColor = Color.White
                                        ),
                                        elevation = ButtonDefaults.buttonElevation(0.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = null,
                                            modifier = Modifier.size(24.dp),
                                            tint = Color(0xFFF87171)
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Text("Dismiss", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF87171))
                                    }
                                }
                            }
                        } else {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = ElectricBlue)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun executeCall(call: ScheduledCall) {
        val db = AppDatabase.getDatabase(this).scheduledCallDao()
        val alarmService = AlarmService(this)
        
        val callIntent = Intent(Intent.ACTION_CALL).apply {
            data = Uri.parse("tel:${call.phoneNumber}")
        }
        
        // Setup repeat if necessary
        kotlinx.coroutines.GlobalScope.launch {
            db.updateCall(call.copy(status = "fired"))
            
            if (call.repeatType == "daily") {
                val nextTime = call.scheduledAt + 24 * 60 * 60 * 1000L
                val newCall = call.copy(id = 0, scheduledAt = nextTime, status = "pending")
                val newId = db.insertCall(newCall).toInt()
                alarmService.scheduleAlarm(newId, nextTime)
            } else if (call.repeatType == "weekly") {
                val nextTime = call.scheduledAt + 7 * 24 * 60 * 60 * 1000L
                val newCall = call.copy(id = 0, scheduledAt = nextTime, status = "pending")
                val newId = db.insertCall(newCall).toInt()
                alarmService.scheduleAlarm(newId, nextTime)
            }
        }
        
        try {
            startActivity(callIntent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        
        finish()
    }
}
