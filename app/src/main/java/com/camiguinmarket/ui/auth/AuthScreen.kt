package com.camiguinmarket.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.camiguinmarket.data.AuthStage
import com.camiguinmarket.ui.theme.IslandDeep
import com.camiguinmarket.ui.theme.IslandLagoon
import com.camiguinmarket.ui.theme.IslandTeal
import com.camiguinmarket.ui.theme.Slate500
import com.camiguinmarket.ui.theme.Slate700
import com.camiguinmarket.ui.theme.Slate900
import com.camiguinmarket.ui.theme.White

private enum class AuthMode { SIGN_IN, REGISTER }

@Composable
fun AuthScreen(
    stage: AuthStage,
    accountEmail: String,
    busy: Boolean,
    onSignIn: (String, String) -> Unit,
    onRegister: (String, String, String) -> Unit,
    onResetPassword: (String) -> Unit,
    onResendVerification: () -> Unit,
    onRefreshVerification: () -> Unit,
    onSignOut: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(IslandDeep, Color(0xFF0F766E)))),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "🏝️",
                style = MaterialTheme.typography.displayMedium,
            )
            Text(
                text = "Camiguin Market",
                style = MaterialTheme.typography.headlineMedium,
                color = White,
                modifier = Modifier.padding(top = 6.dp),
            )
            Text(
                text = "Fresh harvests, island deals",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF99F6E4),
            )
            Spacer(modifier = Modifier.height(22.dp))

            when (stage) {
                AuthStage.LOADING -> CircularProgressIndicator(color = IslandLagoon)

                AuthStage.NEEDS_VERIFICATION -> VerificationCard(
                    email = accountEmail,
                    busy = busy,
                    onResend = onResendVerification,
                    onRefresh = onRefreshVerification,
                    onSignOut = onSignOut,
                )

                else -> SignInCard(
                    busy = busy,
                    onSignIn = onSignIn,
                    onRegister = onRegister,
                    onResetPassword = onResetPassword,
                )
            }
        }
    }
}

@Composable
private fun SignInCard(
    busy: Boolean,
    onSignIn: (String, String) -> Unit,
    onRegister: (String, String, String) -> Unit,
    onResetPassword: (String) -> Unit,
) {
    var mode by remember { mutableStateOf(AuthMode.SIGN_IN) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Surface(shape = RoundedCornerShape(22.dp), color = White) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                ModeTab(
                    text = "Sign in",
                    selected = mode == AuthMode.SIGN_IN,
                    modifier = Modifier.weight(1f),
                    onClick = { mode = AuthMode.SIGN_IN },
                )
                ModeTab(
                    text = "Create account",
                    selected = mode == AuthMode.REGISTER,
                    modifier = Modifier.weight(1f),
                    onClick = { mode = AuthMode.REGISTER },
                )
            }
            Spacer(modifier = Modifier.height(14.dp))

            if (mode == AuthMode.REGISTER) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    label = { Text("Your name") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                singleLine = true,
                label = { Text("Email") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                singleLine = true,
                label = { Text("Password") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            if (mode == AuthMode.REGISTER) {
                Text(
                    text = "We send a verification link. Open it, then come back here.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate500,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }

            Button(
                onClick = {
                    if (mode == AuthMode.SIGN_IN) {
                        onSignIn(email, password)
                    } else {
                        onRegister(name, email, password)
                    }
                },
                enabled = !busy,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IslandTeal),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
            ) {
                if (busy) {
                    CircularProgressIndicator(
                        color = White,
                        strokeWidth = 2.dp,
                        modifier = Modifier
                            .width(18.dp)
                            .height(18.dp),
                    )
                } else {
                    Text(if (mode == AuthMode.SIGN_IN) "Sign in" else "Create account")
                }
            }

            TextButton(
                onClick = { onResetPassword(email) },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = "Forgot password?", color = Slate700)
            }
        }
    }
}

@Composable
private fun VerificationCard(
    email: String,
    busy: Boolean,
    onResend: () -> Unit,
    onRefresh: () -> Unit,
    onSignOut: () -> Unit,
) {
    Surface(shape = RoundedCornerShape(22.dp), color = White) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text = "✉️", style = MaterialTheme.typography.headlineLarge)
            Text(
                text = "Verify your email",
                style = MaterialTheme.typography.titleLarge,
                color = Slate900,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                text = "We sent a link to $email. Open it, then tap the button below.",
                style = MaterialTheme.typography.bodyMedium,
                color = Slate700,
                modifier = Modifier.padding(top = 6.dp),
            )
            Button(
                onClick = onRefresh,
                enabled = !busy,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IslandTeal),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
            ) {
                Text(text = "I verified my email")
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(onClick = onResend, enabled = !busy) {
                    Text(text = "Resend link", color = Slate700)
                }
                TextButton(onClick = onSignOut, enabled = !busy) {
                    Text(text = "Sign out", color = Slate500)
                }
            }
        }
    }
}

@Composable
private fun ModeTab(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        color = if (selected) IslandLagoon else Color(0xFFF1F5F9),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .padding(horizontal = 3.dp)
            .clickable(onClick = onClick),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) IslandDeep else Slate700,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
        )
    }
}
