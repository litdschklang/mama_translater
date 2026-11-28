package com.example.mama_translater

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.navigation.compose.rememberNavController
import com.example.mama_translater.app.MamaTranslateApp
import com.example.mama_translater.ui.navigation.MamaTranslateNavGraph
import com.example.mama_translater.ui.theme.Mama_translaterTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Retrieve the AppContainer from the Application class for manual dependency injection
        val appContainer = (application as MamaTranslateApp).container
        
        enableEdgeToEdge()
        setContent {
            Mama_translaterTheme {
                val navController = rememberNavController()
                MamaTranslateNavGraph(
                    navController = navController,
                    container = appContainer
                )
            }
        }
    }
}
