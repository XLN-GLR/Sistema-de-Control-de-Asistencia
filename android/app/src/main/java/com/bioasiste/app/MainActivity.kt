package com.bioasiste.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bioasiste.app.data.repository.AuthRepositoryImpl
import com.bioasiste.app.domain.model.AuthUser
import com.bioasiste.app.presentation.auth.LoginScreen
import com.bioasiste.app.presentation.auth.LoginViewModel
import com.bioasiste.app.presentation.theme.BioAsisteTheme
import com.bioasiste.app.presentation.theme.PrimaryBlue

/**
 * Actividad principal de BioAsiste.
 * Aloja la navegación declarativa y los flujos de autenticación biométrica.
 */
class MainActivity : FragmentActivity() {

    private val authRepository by lazy { AuthRepositoryImpl(applicationContext) }
    private val loginViewModel by lazy { LoginViewModel(authRepository) }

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
                        EmployeeHomeScreen(
                            user = currentUser!!,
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

@Composable
fun EmployeeHomeScreen(
    user: AuthUser,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Bienvenido, ${user.firstName}",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Dispositivo vinculado correctamente",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(onClick = onLogout) {
                    Text("Cerrar Sesión")
                }
            }
        }
    }
}
