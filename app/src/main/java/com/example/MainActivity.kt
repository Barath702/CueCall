package com.example

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import android.content.Context
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.AppDatabase
import com.example.data.CallRepository
import com.example.service.AlarmService
import com.example.ui.MainViewModel
import com.example.ui.MainViewModelFactory
import com.example.ui.addedit.AddEditScreen
import com.example.ui.home.HomeScreen
import com.example.ui.theme.MyApplicationTheme
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalPermissionsApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val sharedPrefs = getSharedPreferences("CueCallPrefs", Context.MODE_PRIVATE)
            var useJosefin by remember { mutableStateOf(sharedPrefs.getBoolean("use_josefin_font", true)) }

            val updateFont: (Boolean) -> Unit = { use ->
                sharedPrefs.edit().putBoolean("use_josefin_font", use).apply()
                useJosefin = use
            }

            MyApplicationTheme(useJosefin = useJosefin) {
                val db = AppDatabase.getDatabase(this)
                val repository = CallRepository(db.scheduledCallDao())
                val alarmService = AlarmService(this)
                val factory = MainViewModelFactory(repository, alarmService)
                val viewModel: MainViewModel = viewModel(factory = factory)
                val navController = rememberNavController()

                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    NavHost(navController = navController, startDestination = "home") {
                        composable("home") {
                            HomeScreen(
                                viewModel = viewModel, 
                                useJosefin = useJosefin,
                                onUpdateFont = updateFont,
                                onNavigateToAdd = { navController.navigate("addEdit") },
                                onNavigateToEdit = { callId -> navController.navigate("addEdit?callId=$callId") }
                            )
                        }
                        composable(
                            "addEdit?callId={callId}",
                            arguments = listOf(androidx.navigation.navArgument("callId") { nullable = true; defaultValue = null; type = androidx.navigation.NavType.StringType })
                        ) { backStackEntry ->
                            val callId = backStackEntry.arguments?.getString("callId")?.toIntOrNull()
                            AddEditScreen(viewModel = viewModel, callId = callId, onNavigateBack = { navController.popBackStack() })
                        }
                    }
                }
            }
        }
    }
}
