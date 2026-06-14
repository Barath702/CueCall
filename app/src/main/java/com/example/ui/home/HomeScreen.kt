package com.example.ui.home

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ScheduledCall
import com.example.ui.MainViewModel
import com.example.ui.theme.*
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    useJosefin: Boolean = true,
    onUpdateFont: (Boolean) -> Unit = {},
    onNavigateToAdd: () -> Unit,
    onNavigateToEdit: (Int) -> Unit
) {
    var currentTab by remember { mutableStateOf("home") }
    val calls by viewModel.calls.collectAsStateWithLifecycle()
    val nextCall = calls.filter { it.status == "pending" }.minByOrNull { it.scheduledAt }
    val context = LocalContext.current
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager

    val permissionsToRequest = mutableListOf(
        android.Manifest.permission.CALL_PHONE,
        android.Manifest.permission.READ_CONTACTS
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        permissionsToRequest.add(android.Manifest.permission.POST_NOTIFICATIONS)
    }
    val permissionState = rememberMultiplePermissionsState(permissionsToRequest)

    var hasExactAlarmPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) alarmManager.canScheduleExactAlarms() else true
        )
    }

    var isBatteryUnrestricted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) powerManager.isIgnoringBatteryOptimizations(context.packageName) else true
        )
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    hasExactAlarmPermission = alarmManager.canScheduleExactAlarms()
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    isBatteryUnrestricted = powerManager.isIgnoringBatteryOptimizations(context.packageName)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        if (!permissionState.allPermissionsGranted) {
            permissionState.launchMultiplePermissionRequest()
        }
    }

    var showBatteryDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    
    if (showBatteryDialog) {
        AlertDialog(
            onDismissRequest = { showBatteryDialog = false },
            title = { Text("Unrestricted Battery") },
            text = { Text("To ensure CueCall wakes you up reliably, please allow unrestricted battery usage. Tap 'Settings' to open the app's battery settings and select 'Unrestricted'.") },
            confirmButton = {
                TextButton(onClick = {
                    showBatteryDialog = false
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        try {
                            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            context.startActivity(intent)
                        }
                    }
                }) { Text("Settings") }
            },
            dismissButton = {
                TextButton(onClick = { showBatteryDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showSettingsDialog) {
        val sharedPrefs = context.getSharedPreferences("CueCallPrefs", Context.MODE_PRIVATE)
        
        val ringtonePickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
        ) { result ->
            if (result.resultCode == android.app.Activity.RESULT_OK) {
                val uri: Uri? = result.data?.getParcelableExtra(android.media.RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
                if (uri != null) {
                    sharedPrefs.edit().putString("default_ringtone", uri.toString()).apply()
                    android.widget.Toast.makeText(context, "Default ringtone updated", android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    // Silenced
                    sharedPrefs.edit().putString("default_ringtone", "").apply()
                }
            }
        }
    
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = { Text("Settings") },
            text = {
                Column {
                    Text("Select the default ringtone that will be played when the alarm fires.")
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = {
                        val currentRingtoneStr = sharedPrefs.getString("default_ringtone", null)
                        val intent = Intent(android.media.RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                            putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_TYPE, android.media.RingtoneManager.TYPE_ALARM or android.media.RingtoneManager.TYPE_RINGTONE)
                            putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                            putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
                            if (!currentRingtoneStr.isNullOrEmpty()) {
                                putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(currentRingtoneStr))
                            }
                        }
                        ringtonePickerLauncher.launch(intent)
                    }) {
                        Text("Pick Default Ringtone")
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                    Text("App Font", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = !useJosefin,
                            onClick = { onUpdateFont(false) }
                        )
                        Text("Default Font", modifier = Modifier.clickable { onUpdateFont(false) })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = useJosefin,
                            onClick = { onUpdateFont(true) }
                        )
                        Text("Josefin Sans", modifier = Modifier.clickable { onUpdateFont(true) })
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSettingsDialog = false }) { Text("Close") }
            }
        )
    }

    Scaffold(
        containerColor = DeepNavy,
        topBar = {
            TopAppBar(
                title = { 
                    Text("CueCall", fontWeight = FontWeight.Bold, color = Color.White) 
                },
                actions = {
                    IconButton(onClick = { showSettingsDialog = true }) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DeepNavy
                )
            )
        },
        bottomBar = {
            CustomBottomNavBar(currentTab, { currentTab = it }, onNavigateToAdd)
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            if (currentTab == "home") {
                // Hero section
                HeroBentoCard(nextCall, onCallNow = { 
                    nextCall?.let { viewModel.executeCallNow(it, context) } 
                })

                // Status Info Small Grid
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    val allPermsReady = permissionState.allPermissionsGranted && hasExactAlarmPermission
                    val permTitle = if (allPermsReady) "Ready" else "Required"
                    val permIcon = if (allPermsReady) Icons.Default.Check else Icons.Default.Warning
                    val permColor = if (allPermsReady) Color(0xFF4ADE80) else Color(0xFFFACC15)
                    
                    StatusCard(
                        title = "Permissions",
                        status = permTitle,
                        icon = permIcon,
                        iconTint = permColor,
                        iconBg = permColor.copy(alpha = 0.2f),
                        modifier = Modifier.weight(1f).clickable {
                            if (!permissionState.allPermissionsGranted) {
                                permissionState.launchMultiplePermissionRequest()
                            } else if (!hasExactAlarmPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                context.startActivity(intent)
                            } else {
                                android.widget.Toast.makeText(context, "All permissions are already given.", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                    
                    val batTitle = if (isBatteryUnrestricted) "Active" else "Required"
                    val batIcon = if (isBatteryUnrestricted) Icons.Default.BatteryChargingFull else Icons.Default.BatteryAlert
                    val batColor = if (isBatteryUnrestricted) ElectricBlueLight else Color(0xFFFACC15)
                    
                    StatusCard(
                        title = "Optimized",
                        status = batTitle,
                        icon = batIcon,
                        iconTint = batColor,
                        iconBg = batColor.copy(alpha = 0.2f),
                        modifier = Modifier.weight(1f).clickable {
                            if (!isBatteryUnrestricted) {
                                showBatteryDialog = true
                            } else {
                                android.widget.Toast.makeText(context, "Battery settings are already optimised.", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                }

                // List of Scheduled Calls
                Column(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    val pendingCalls = calls.filter { it.status == "pending" }
                    if (pendingCalls.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No calls scheduled yet", color = MutedText)
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "SCHEDULED QUEUE",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                color = MutedText
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(pendingCalls, key = { it.id }) { call ->
                                NewCallCard(
                                    call = call, 
                                    onDelete = { viewModel.deleteCall(call) },
                                    onClick = { onNavigateToEdit(call.id) }
                                )
                            }
                        }
                    }
                }
            } else {
                // History Tab
                Column(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    val historyCalls = calls.filter { it.status != "pending" }.sortedByDescending { it.scheduledAt }
                    if (historyCalls.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No call history yet", color = MutedText)
                        }
                    } else {
                        Text(
                            "CALL HISTORY",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = MutedText
                        )
                        Spacer(Modifier.height(12.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(historyCalls, key = { it.id }) { call ->
                                NewCallCard(
                                    call = call, 
                                    onDelete = { viewModel.deleteCall(call) },
                                    onClick = { }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomBottomNavBar(currentTab: String, onTabChange: (String) -> Unit, onNavigateToAdd: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp), // increased to fit larger FAB
        contentAlignment = Alignment.BottomCenter
    ) {
        // Bottom nav background
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .background(SurfaceColor)
                .drawBehind {
                    drawLine(
                        color = SurfaceBorder,
                        start = Offset(0f, 0f),
                        end = Offset(size.width, 0f),
                        strokeWidth = 1.dp.toPx()
                    )
                }
                .padding(horizontal = 48.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally, 
                modifier = Modifier
                    .padding(top = 8.dp)
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    ) { onTabChange("home") }
            ) {
                val color = if (currentTab == "home") ElectricBlue else MutedText
                Icon(Icons.Default.Home, contentDescription = "Home", tint = color)
                Spacer(Modifier.height(4.dp))
                Text("HOME", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = color)
            }
            
            Spacer(modifier = Modifier.width(160.dp))
            
            Column(
                horizontalAlignment = Alignment.CenterHorizontally, 
                modifier = Modifier
                    .padding(top = 8.dp)
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    ) { onTabChange("history") }
            ) {
                val color = if (currentTab == "history") ElectricBlue else MutedText
                Icon(Icons.Default.History, contentDescription = "History", tint = color)
                Spacer(Modifier.height(4.dp))
                Text("HISTORY", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = color)
            }
        }

        // Overlapping FAB
        Box(
            modifier = Modifier
                .padding(bottom = 32.dp)
                .size(80.dp) // bigger
                .background(DeepNavy, CircleShape)
                .padding(6.dp)
                .zIndex(2f)
        ) {
            FloatingActionButton(
                onClick = onNavigateToAdd,
                containerColor = ElectricBlue,
                contentColor = Color.White,
                shape = CircleShape,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 0.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add", modifier = Modifier.size(36.dp))
            }
        }
    }
}

@Composable
fun HeroBentoCard(nextCall: ScheduledCall?, onCallNow: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(ElectricBlue)
            .padding(24.dp)
    ) {
        if (nextCall != null) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        Text(
                            "NEXT SCHEDULED CALL",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.8f),
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            nextCall.contactName,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            lineHeight = 1.1.em
                        )
                        Text(
                            nextCall.phoneNumber,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            nextCall.repeatType.uppercase(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        val timeStr = formatTimeOnly(nextCall.scheduledAt)
                        val amPm = getAmPm(nextCall.scheduledAt)

                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                timeStr,
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                            Text(
                                amPm,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.8f),
                                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                            )
                        }
                        Text("Scheduled pending", fontSize = 12.sp, color = Color.White.copy(alpha = 0.7f))
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(Color.White, RoundedCornerShape(16.dp))
                            .clickable { onCallNow() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, tint = ElectricBlue)
                    }
                }
            }
        } else {
            Column {
                Text(
                    "NEXT SCHEDULED CALL",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.8f),
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text("No pending calls", color = Color.White, style = MaterialTheme.typography.headlineSmall)
            }
        }
    }
}

@Composable
fun StatusCard(
    title: String,
    status: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .background(SurfaceColor, RoundedCornerShape(24.dp))
            .border(1.dp, SurfaceBorder, RoundedCornerShape(24.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(iconBg, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(title.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MutedText)
            Text(status, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = LightText)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NewCallCard(call: ScheduledCall, onDelete: () -> Unit, onClick: () -> Unit) {
    var showDelete by remember { mutableStateOf(false) }
    
    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("Delete Call") },
            text = { Text("Are you sure you want to delete this scheduled call?") },
            confirmButton = {
                TextButton(onClick = { onDelete(); showDelete = false }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) { Text("Cancel") }
            }
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceColor.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(16.dp))
            .combinedClickable(onClick = { onClick() }, onLongClick = { showDelete = true })
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(Color(0xFF334155), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    call.contactName.take(1).uppercase(),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(call.contactName, fontWeight = FontWeight.Bold, color = Color.White)
                Text(formatTimeShort(call.scheduledAt), fontSize = 12.sp, color = MutedText)
            }
        }

        // pending badge
        val badgeColor = when (call.status) {
            "pending" -> ElectricBlue
            "fired" -> Color(0xFF4ADE80)
            else -> Color(0xFFF87171)
        }

        Box(
            modifier = Modifier
                .background(badgeColor.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(
                call.status.replaceFirstChar { it.uppercase() },
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = badgeColor
            )
        }
    }
}

fun formatTimeOnly(timeInMillis: Long): String {
    val formatter = SimpleDateFormat("hh:mm", Locale.getDefault())
    return formatter.format(Date(timeInMillis))
}

fun getAmPm(timeInMillis: Long): String {
    val formatter = SimpleDateFormat("a", Locale.getDefault())
    return formatter.format(Date(timeInMillis))
}

fun formatTimeShort(timeInMillis: Long): String {
    val formatter = SimpleDateFormat("EEE • hh:mm a", Locale.getDefault())
    return formatter.format(Date(timeInMillis))
}
