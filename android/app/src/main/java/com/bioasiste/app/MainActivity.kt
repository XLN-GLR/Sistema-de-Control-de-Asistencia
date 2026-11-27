package com.bioasiste.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import com.bioasiste.app.data.repository.AttendanceRepositoryImpl
import com.bioasiste.app.data.repository.AuthRepositoryImpl
import com.bioasiste.app.domain.model.AuthUser
import com.bioasiste.app.presentation.attendance.AttendanceScreen
import com.bioasiste.app.presentation.attendance.AttendanceViewModel
import com.bioasiste.app.presentation.auth.LoginScreen
import com.bioasiste.app.presentation.auth.LoginViewModel
import com.bioasiste.app.presentation.theme.BioAsisteTheme

/**
 * Actividad principal de BioAsiste.
 * Aloja la navegación declarativa y los flujos de autenticación biométrica y marcación.
 */
class MainActivity : FragmentActivity() {

    private val authRepository by lazy { AuthRepositoryImpl(applicationContext) }
    private val loginViewModel by lazy { LoginViewModel(authRepository) }

    private val attendanceRepository by lazy {
        val app = application as BioAsisteApp
        AttendanceRepositoryImpl(app.database.attendanceDao(), applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BioAsisteTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    var currentUser by remember { mutableStateOf(authRepository.getSavedUser()) }

                    if (currentUser == null) {
                        LoginScreen(
                            viewModel = loginViewModel,
                            onLoginSuccess = { user -> currentUser = user },
                            modifier = Modifier.padding(innerPadding)
                        )
                    } else {
                        val attendanceViewModel = remember(currentUser) {
                            AttendanceViewModel(
                                attendanceRepository = attendanceRepository,
                                authUser = currentUser!!,
                                deviceId = "device_assigned_id"
                            )
                        }

                        AttendanceScreen(
                            viewModel = attendanceViewModel,
                            activity = this@MainActivity,
                            authUser = currentUser!!,
                            onLogout = {
                                authRepository.logout()
                                currentUser = null
                            },
                            modifier = Modifier.padding(innerPadding)
                        )
                    }
                }
            }
        }
    }
}
