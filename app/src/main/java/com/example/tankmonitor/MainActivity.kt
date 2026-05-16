package com.example.tankmonitor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.LightGray
                ) {
                    TankMonitorScreen()
                }
            }
        }
    }
}

@Composable
fun TankMonitorScreen(viewModel: TankViewModel = viewModel()) {
    val tankData by viewModel.tankData.collectAsState()
    val waterLevel by viewModel.waterLevel.collectAsState()
    val lastUpdated by viewModel.lastUpdated.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Water Level V2",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )
        
        lastUpdated?.let {
            val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
            Text(
                text = "Last updated: ${sdf.format(Date(it))}",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray
            )
        }
        
        Spacer(modifier = Modifier.height(32.dp))
        
        TankVisualization(level = waterLevel)
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Text(
            text = "${(waterLevel * 100).toInt()}%",
            style = MaterialTheme.typography.displayMedium,
            color = when {
                waterLevel < 0.2f -> Color.Red
                waterLevel < 0.5f -> Color(0xFFFFA500)
                else -> Color(0xFF4CAF50)
            }
        )

        tankData?.let {
            Text(
                text = "Distance: ${it.distance} cm",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        val statusText = when {
            waterLevel < 0.2f -> "Critical: Low Water!"
            waterLevel < 0.5f -> "Level: Low"
            waterLevel < 0.8f -> "Level: Good"
            else -> "Level: High/Full"
        }
        
        Text(
            text = statusText,
            style = MaterialTheme.typography.titleMedium,
            color = Color.Gray
        )
        
        Spacer(modifier = Modifier.height(64.dp))
        
        // Simulating level change for demo
        Text("Data from ESP32")
    }
}

@Preview(showBackground = true)
@Composable
fun TankMonitorPreview() {
    MaterialTheme {
        TankMonitorScreen()
    }
}

@Composable
fun TankVisualization(level: Float) {
    Canvas(
        modifier = Modifier
            .size(width = 200.dp, height = 300.dp)
    ) {
        val tankWidth = size.width
        val tankHeight = size.height
        val cornerRadius = 20f
        
        // Draw tank outline
        drawRoundRect(
            color = Color.Gray,
            size = size,
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerRadius, cornerRadius),
            style = Stroke(width = 8f)
        )
        
        // Draw water
        val waterHeight = tankHeight * level
        drawRoundRect(
            color = Color(0xFF2196F3),
            topLeft = Offset(0f, tankHeight - waterHeight),
            size = Size(tankWidth, waterHeight),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerRadius, cornerRadius)
        )
    }
}
