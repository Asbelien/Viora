package com.tecsup.viora.ui.auth

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.tecsup.viora.ui.components.*
import com.tecsup.viora.ui.theme.*

@Composable
fun LoginScreen(
    onNavigateToRegister: () -> Unit,
    onLoginSuccess: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current

    val user by viewModel.user.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val resetEmailSent by viewModel.resetEmailSent.collectAsState()

    val googleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        GoogleSignInHelper.handleSignInResult(
            data = result.data,
            onToken = viewModel::signInWithGoogle,
            onError = viewModel::reportError,
            onCancelled = viewModel::clearError
        )
    }

    AuthScreenLayout(
        title = "¡Bienvenido de nuevo!",
        subtitle = "Inicia sesión para continuar tu camino hacia una alimentación más inteligente."
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            VioraGoogleButton(
                onClick = {
                    viewModel.clearError()
                    GoogleSignInHelper.launchSignIn(context) { intent ->
                        googleLauncher.launch(intent)
                    }
                },
                isLoading = isLoading
            )

            AuthDivider()

            VioraTextField(
                value = email,
                onValueChange = {
                    email = it
                    viewModel.clearError()
                },
                label = "Correo electrónico",
                leadingIcon = Icons.Default.Email,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
            )

            VioraTextField(
                value = password,
                onValueChange = {
                    password = it
                    viewModel.clearError()
                },
                label = "Contraseña",
                leadingIcon = Icons.Default.Lock,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    focusManager.clearFocus()
                    viewModel.login(email, password)
                })
            )

            TextButton(
                onClick = { viewModel.resetPassword(email) },
                modifier = Modifier.align(Alignment.End),
                enabled = email.isNotBlank() && !isLoading
            ) {
                Text("¿Olvidaste tu contraseña?", color = VioraTextGray)
            }

            if (resetEmailSent) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                    color = VioraGreenMuted
                ) {
                    Text(
                        "Te enviamos un correo para restablecer tu contraseña.",
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = VioraBlack
                    )
                }
            }

            if (error != null) {
                VioraErrorBanner(message = error!!)
            }

            VioraPrimaryButton(
                text = "Iniciar sesión",
                onClick = { viewModel.login(email, password) },
                isLoading = isLoading,
                enabled = email.isNotBlank() && password.isNotBlank()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("¿No tienes cuenta?", style = MaterialTheme.typography.bodyMedium, color = VioraTextMuted)
                TextButton(onClick = onNavigateToRegister) {
                    Text(
                        "Regístrate",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = VioraBlack
                    )
                }
            }
        }
    }
}
