package com.atlasopen.client

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.atlasopen.client.ui.AtlasApp
import com.atlasopen.client.ui.theme.AtlasOpenTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AtlasOpenTheme {
                AtlasApp()
            }
        }
    }
}
