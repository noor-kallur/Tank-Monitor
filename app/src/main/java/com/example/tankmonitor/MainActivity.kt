package com.example.tankmonitor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.sin

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TankMonitorTheme {
                MainAppContainer()
            }
        }
    }
}

@Composable
fun TankMonitorTheme(content: @Composable () -> Unit) {
    val darkColors = darkColorScheme(
        primary = Color(0xFF2196F3),
        background = Color(0xFF0B141D),
        surface = Color(0xFF16212B)
    )
    MaterialTheme(colorScheme = darkColors, content = content)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppContainer(viewModel: TankViewModel = viewModel()) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination?.route

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Water Tank Monitor", color = Color.White, fontSize = 20.sp) },
                navigationIcon = { 
                    IconButton(onClick = {}) { Icon(Icons.Default.Menu, "Menu", tint = Color.White) } 
                },
                actions = { 
                    IconButton(onClick = { viewModel.refreshData() }) { 
                        Icon(Icons.Default.Refresh, "Refresh", tint = Color.White) 
                    } 
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent)
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF16212B)) {
                NavigationBarItem(
                    selected = currentDestination == "home",
                    onClick = { navController.navigate("home") },
                    icon = { Icon(Icons.Default.Home, "Home") },
                    label = { Text("Home") }
                )
                NavigationBarItem(
                    selected = currentDestination == "history",
                    onClick = { navController.navigate("history") },
                    icon = { Icon(Icons.Default.DateRange, "History") },
                    label = { Text("History") }
                )
                NavigationBarItem(
                    selected = currentDestination == "settings",
                    onClick = { navController.navigate("settings") },
                    icon = { Icon(Icons.Default.Settings, "Settings") },
                    label = { Text("Settings") }
                )
            }
        },
        containerColor = Color(0xFF0B141D)
    ) { padding ->
        NavHost(navController, startDestination = "home", modifier = Modifier.padding(padding)) {
            composable("home") { HomeScreen(viewModel) }
            composable("history") { HistoryScreen(viewModel) }
            composable("settings") { SettingsScreen(viewModel) }
        }
    }
}

@Composable
fun HomeScreen(viewModel: TankViewModel) {
    val tankData by viewModel.tankData.collectAsState()
    val waterLevel by viewModel.waterLevel.collectAsState()
    val lastUpdated by viewModel.lastUpdated.collectAsState()

    val animatedLevel by animateFloatAsState(
        targetValue = waterLevel,
        animationSpec = tween(durationMillis = 1000),
        label = "WaterLevelAnimation"
    )

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StatusBadge(level = waterLevel)
        Spacer(modifier = Modifier.height(24.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1.2f), contentAlignment = Alignment.Center) {
                TankVisualizationCylinder(level = animatedLevel)
            }

            Column(modifier = Modifier.weight(1f)) {
                Text("${(waterLevel * 100).toInt()}%", fontSize = 48.sp, fontWeight = FontWeight.Bold, color = getLevelColor(waterLevel))
                Text("Tank is", fontSize = 16.sp, color = Color.Gray)
                Text(getStatusText(waterLevel).uppercase(), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = getLevelColor(waterLevel))
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            InfoCard(Modifier.weight(1f), Icons.Default.Info, "Approx. Water", "${(waterLevel * 1000).toInt()} Liters", getLevelColor(waterLevel))
            InfoCard(Modifier.weight(1f), Icons.Default.Notifications, "Last Updated", formatTimestamp(lastUpdated), Color(0xFF00BCD4))
        }
        
        tankData?.let {
            Spacer(modifier = Modifier.height(16.dp))
            Text("Raw Distance: ${it.distance} cm", color = Color.Gray, fontSize = 12.sp)
        }
    }
}

@Composable
fun HistoryScreen(viewModel: TankViewModel) {
    val history by viewModel.history.collectAsState()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Usage History", style = MaterialTheme.typography.headlineSmall, color = Color.White)
        Text("Logs changes greater than 5%", fontSize = 12.sp, color = Color.Gray)
        Spacer(modifier = Modifier.height(16.dp))
        
        if (history.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No history recorded yet", color = Color.Gray)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(history.reversed()) { entry ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF16212B))) {
                        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("${(entry.level * 100).toInt()}% Level", fontWeight = FontWeight.Bold, color = getLevelColor(entry.level))
                                Text(formatTimestamp(entry.timestamp), fontSize = 12.sp, color = Color.Gray)
                            }
                            Icon(Icons.Default.Info, null, tint = getLevelColor(entry.level))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(viewModel: TankViewModel) {
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsState()
    val soundEnabled by viewModel.alertSoundEnabled.collectAsState()
    val lowThreshold by viewModel.lowLevelThreshold.collectAsState()
    val rapidThreshold by viewModel.rapidDropThreshold.collectAsState()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Settings & Alerts", style = MaterialTheme.typography.headlineSmall, color = Color.White)
        Spacer(modifier = Modifier.height(24.dp))

        // Notification Toggles
        SettingToggle("Enable Notifications", notificationsEnabled) { viewModel.notificationsEnabled.value = it }
        SettingToggle("Enable Alert Sound", soundEnabled) { viewModel.alertSoundEnabled.value = it }
        
        Spacer(modifier = Modifier.height(24.dp))
        Text("Alert Thresholds", color = Color.Gray, fontSize = 14.sp)
        
        Text("Low Water Level: ${(lowThreshold * 100).toInt()}%", color = Color.White, modifier = Modifier.padding(top = 16.dp))
        Slider(value = lowThreshold, onValueChange = { viewModel.lowLevelThreshold.value = it }, valueRange = 0.05f..0.5f)
        
        Text("Rapid Drop Detection: ${(rapidThreshold * 100).toInt()}% / min", color = Color.White, modifier = Modifier.padding(top = 16.dp))
        Slider(value = rapidThreshold, onValueChange = { viewModel.rapidDropThreshold.value = it }, valueRange = 0.02f..0.2f)
    }
}

@Composable
fun SettingToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.White)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun StatusBadge(level: Float) {
    val color = getLevelColor(level)
    Surface(color = color.copy(alpha = 0.1f), shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, color.copy(alpha = 0.5f))) {
        Text(getStatusText(level).uppercase(), color = color, modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun InfoCard(modifier: Modifier, icon: ImageVector, label: String, value: String, iconColor: Color) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = Color(0xFF16212B)), shape = RoundedCornerShape(12.dp)) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = iconColor, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(8.dp))
            Column {
                Text(label, fontSize = 11.sp, color = Color.Gray)
                Text(value, fontSize = 13.sp, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun TankVisualizationCylinder(level: Float) {
    val infiniteTransition = rememberInfiniteTransition(label = "wave")
    val waveOffset by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 2 * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(animation = tween(2000, easing = LinearEasing), repeatMode = RepeatMode.Restart),
        label = "waveOffset"
    )

    Box(contentAlignment = Alignment.Center) {
        Column(modifier = Modifier.height(240.dp).offset(x = 90.dp), verticalArrangement = Arrangement.SpaceBetween) {
            listOf("100%", "75%", "50%", "25%", "0%").forEach { Text(it, color = Color.Gray, fontSize = 10.sp) }
        }

        Canvas(modifier = Modifier.size(140.dp, 240.dp)) {
            val width = size.width
            val height = size.height
            
            // Tank Shell
            val shellPath = Path().apply {
                moveTo(0f, 20f); cubicTo(0f, 0f, width, 0f, width, 20f)
                lineTo(width, height - 20f); cubicTo(width, height, 0f, height, 0f, height - 20f)
                close()
            }
            drawPath(shellPath, color = Color.Gray.copy(alpha = 0.3f), style = Stroke(width = 4f))

            // Water with Wave Animation
            val waterLevelHeight = height * level
            if (level > 0.02f) {
                val waterPath = Path().apply {
                    moveTo(0f, height - 20f)
                    cubicTo(0f, height, width, height, width, height - 20f)
                    lineTo(width, height - waterLevelHeight)
                    
                    // Animated Wave
                    for (x in width.toInt() downTo 0 step 5) {
                        val waveY = height - waterLevelHeight + (5 * sin((x / width * 2 * Math.PI) + waveOffset)).toFloat()
                        lineTo(x.toFloat(), waveY)
                    }
                    close()
                }
                
                val waterGradient = Brush.verticalGradient(
                    colors = listOf(getLevelColor(level).copy(alpha = 0.8f), getLevelColor(level)),
                    startY = height - waterLevelHeight, endY = height
                )
                drawPath(waterPath, brush = waterGradient)
            }
        }
    }
}

fun getLevelColor(level: Float): Color = when {
    level > 0.7f -> Color(0xFF00E5FF)
    level > 0.3f -> Color(0xFFFFC107)
    else -> Color(0xFFFF5252)
}

fun getStatusText(level: Float): String = when {
    level > 0.8f -> "Excellent"
    level > 0.6f -> "Good"
    level > 0.3f -> "Low"
    else -> "Empty"
}

fun formatTimestamp(timestamp: Long?): String {
    if (timestamp == null) return "--:--:--"
    val sdf = SimpleDateFormat("hh:mm:ss a", Locale.getDefault())
    return sdf.format(Date(timestamp))
}
