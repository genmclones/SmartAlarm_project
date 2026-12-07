package com.smartalarm.interactivealarmpose

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.smartalarm.interactivealarmpose.ui.navigation.AppNavHost
import com.smartalarm.interactivealarmpose.ui.theme.InteractiveAlarmPoseTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            InteractiveAlarmPoseTheme {
                AppNavHost()
            }
        }
    }
}
