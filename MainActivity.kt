package com.example.wifihelper

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.wifihelper.ui.WifiHelperRoot
import com.example.wifihelper.ui.theme.WifiHelperTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            WifiHelperTheme {
                WifiHelperRoot()
            }
        }
    }
}
