package com.estebancoloradogonzalez.tension

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.estebancoloradogonzalez.tension.ui.navigation.MainViewModel
import com.estebancoloradogonzalez.tension.ui.navigation.TensionNavHost
import com.estebancoloradogonzalez.tension.ui.theme.TensionTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // On recreation the navigation restores itself; only a fresh tap opens the countdown.
        if (savedInstanceState == null) openCountdownFrom(intent)
        setContent {
            TensionTheme {
                TensionNavHost(mainViewModel = mainViewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openCountdownFrom(intent)
    }

    /** The notification of the countdown brings its session (HU-55, CA-55.05). */
    private fun openCountdownFrom(intent: Intent?) {
        if (intent?.hasExtra(EXTRA_CARDIO_SESSION_ID) == true) mainViewModel.onCountdownOpened()
    }

    companion object {
        const val EXTRA_CARDIO_SESSION_ID = "cardio_session_id"
    }
}
