package com.example.umix

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class ForgotPasswordResultActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val uri = intent.data
        val oobCode = uri?.getQueryParameter("oobCode").orEmpty()
        val mode = uri?.getQueryParameter("mode").orEmpty()

        if (oobCode.isBlank() || (mode != "resetPassword")) {
            Toast.makeText(this, "Link inválido ou expirado", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        setContent {
            ResetPasswordScreen(oobCode = oobCode) { finish() }
        }
    }
}

@Composable
private fun ResetPasswordScreen(oobCode: String, onDone: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(value = false) }
    var success by remember { mutableStateOf(value = false) }

    val cream = Color(0xFFF5F0E8)
    val brown = Color(0xFF5C4033)

    Surface(modifier = Modifier.fillMaxSize(), color = cream) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp)
                .safeDrawingPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (success) {
                Text(
                    text = "Senha alterada com sucesso!",
                    style = MaterialTheme.typography.headlineSmall,
                    color = brown,
                )
                Spacer(Modifier.height(24.dp))
                Text(
                    text = "Volte ao app e faça login com a nova senha.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = brown,
                )
                Spacer(Modifier.height(32.dp))
                Button(
                    onClick = onDone,
                    colors = ButtonDefaults.buttonColors(containerColor = brown),
                ) {
                    Text("Fechar", color = Color.White)
                }
            } else {
                Text(
                    text = "Redefinir senha",
                    style = MaterialTheme.typography.headlineSmall,
                    color = brown,
                )
                Spacer(Modifier.height(32.dp))

                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { Text("Nova senha") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text("Confirmar nova senha") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(32.dp))

                Button(
                    onClick = {
                        when {
                            newPassword.length < 6 -> {
                                Toast.makeText(context, "A senha precisa ter ao menos 6 caracteres", Toast.LENGTH_SHORT).show()
                            }
                            newPassword != confirmPassword -> {
                                Toast.makeText(context, "As senhas não coincidem", Toast.LENGTH_SHORT).show()
                            }
                            else -> {
                                busy = true
                                scope.launch {
                                    try {
                                        FirebaseAuth.getInstance()
                                            .confirmPasswordReset(oobCode, newPassword)
                                            .await()
                                        success = true
                                    } catch (e: Exception) {
                                        Toast.makeText(
                                            context,
                                            e.message ?: "Erro ao redefinir senha",
                                            Toast.LENGTH_LONG,
                                        ).show()
                                    } finally {
                                        busy = false
                                    }
                                }
                            }
                        }
                    },
                    enabled = !busy,
                    colors = ButtonDefaults.buttonColors(containerColor = brown),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (busy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text("Redefinir senha", color = Color.White)
                    }
                }
            }
        }
    }
}
