package com.example.umix.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.umix.data.UserProfile
import com.example.umix.data.Reports
import com.example.umix.ui.theme.*
import kotlinx.coroutines.launch

/**
 * Dialog de Denúncia Genérico com campo de motivo OBRIGATÓRIO.
 */
@Composable
fun ReportDialog(
    type: String, // "post", "comment", "topic", "user"
    targetId: String,
    targetTitle: String,
    currentUser: UserProfile,
    onDismiss: () -> Unit,
    onReportSubmitted: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var reason by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    val dialogTitle = when (type) {
        "user" -> "Denunciar Perfil"
        "post" -> "Denunciar Publicação"
        "comment" -> "Denunciar Comentário"
        "topic" -> "Denunciar Tópico"
        else -> "Enviar Denúncia"
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(UmixCream)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Flag,
                    contentDescription = null,
                    tint = UmixRed,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = dialogTitle,
                    style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 18.sp),
                    color = UmixTextDark
                )
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = "Item: $targetTitle",
                style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
                color = UmixTextSoft
            )

            Spacer(Modifier.height(14.dp))
            Text(
                text = "Descreva o motivo da denúncia (obrigatório):",
                style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 12.sp),
                color = UmixTextDark,
                modifier = Modifier.align(Alignment.Start)
            )

            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it },
                placeholder = { Text("Escreva em detalhes o motivo do abuso ou infração...", fontSize = 12.sp) },
                textStyle = TextStyle(fontFamily = Montserrat, fontSize = 12.sp, color = UmixTextDark),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp),
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Cancelar", color = UmixNavy)
                }

                Button(
                    onClick = {
                        if (reason.isBlank()) {
                            Toast.makeText(context, "O motivo da denúncia é obrigatório!", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        busy = true
                        scope.launch {
                            Reports.repository.createReport(
                                type = type,
                                targetId = targetId,
                                targetTitle = targetTitle,
                                reason = reason,
                                currentUser = currentUser
                            ).onSuccess {
                                Toast.makeText(context, "Denúncia enviada com sucesso para a moderação!", Toast.LENGTH_LONG).show()
                                onReportSubmitted()
                            }.onFailure {
                                Toast.makeText(context, it.message ?: "Erro ao enviar denúncia", Toast.LENGTH_SHORT).show()
                            }
                            busy = false
                        }
                    },
                    enabled = !busy && reason.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = UmixRed),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (busy) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = UmixWhite, strokeWidth = 2.dp)
                    } else {
                        Text("Denunciar", color = UmixWhite)
                    }
                }
            }
        }
    }
}
