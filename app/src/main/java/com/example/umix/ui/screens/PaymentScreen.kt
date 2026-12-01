package com.example.umix.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.umix.data.Notifications
import com.example.umix.data.PaymentRecord
import com.example.umix.data.Payments
import com.example.umix.data.UserProfile
import com.example.umix.ui.components.UmixButton
import com.example.umix.ui.components.UmixTextField
import com.example.umix.ui.theme.*
import kotlinx.coroutines.launch

private enum class PaymentMethodOption(val label: String, val icon: ImageVector) {
    Pix("PIX", Icons.Outlined.QrCode2),
    Card("Cartão", Icons.Outlined.CreditCard),
    MercadoPagoPro("Mercado Pago", Icons.Outlined.AccountBalanceWallet)
}

/**
 * Tela de pagamento do uMix Premium integrada à API do Mercado Pago (Mercado Livre):
 * - PIX (gera código Copia e Cola via POST /v1/payments e consulta status)
 * - Cartão de Crédito (tokenização + pagamento)
 * - Checkout Pro Mercado Pago (POST /checkout/preferences -> abre checkout web/app)
 */
@Composable
fun PaymentScreen(
    plan: PremiumPlan,
    user: UserProfile,
    onClose: () -> Unit,
    onPaymentApproved: (UserProfile) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val amount = if (plan == PremiumPlan.Monthly) 15.0 else 150.0
    val formattedAmount = if (plan == PremiumPlan.Monthly) "R$ 15,00" else "R$ 150,00"

    var method by remember { mutableStateOf(PaymentMethodOption.Pix) }
    var busy by remember { mutableStateOf(false) }
    var currentRecord by remember { mutableStateOf<PaymentRecord?>(null) }

    // Campos PIX / CPF
    var cpf by remember { mutableStateOf("") }

    // Campos Cartão
    var cardNumber by remember { mutableStateOf("") }
    var holderName by remember { mutableStateOf(user.name) }
    var expiry by remember { mutableStateOf("") } // MMAA
    var cvv by remember { mutableStateOf("") }
    var installments by remember { mutableIntStateOf(1) }

    suspend fun activatePremium(record: PaymentRecord) {
        val updated = user.copy(isPremium = true)
        Notifications.repository.push(
            targetUid = user.uid,
            title = "uMix Premium ativado!",
            body = "Seu pagamento (${record.method}) foi aprovado. Aproveite todos os benefícios!",
            type = "payment"
        )
        Toast.makeText(context, "Pagamento aprovado! Bem-vindo ao uMix Premium!", Toast.LENGTH_LONG).show()
        onPaymentApproved(updated)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(UmixCream)
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
            IconButton(onClick = onClose, modifier = Modifier.offset(x = (-10).dp)) {
                Icon(Icons.Outlined.Close, contentDescription = "Fechar", tint = UmixInk)
            }
            Text(
                text = "Pagamento",
                style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 22.sp),
                color = UmixTextDark
            )
        }

        Spacer(Modifier.height(10.dp))

        // Resumo do plano
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(UmixNavy)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "uMix Premium · Plano ${plan.label}",
                    style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 14.sp),
                    color = UmixWhite
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (Payments.repository.hasMercadoPagoCredentials)
                        "Processado via API Mercado Pago"
                    else
                        "Modo Sandbox Mercado Pago (configure seu token no local.properties para produção)",
                    style = TextStyle(fontFamily = Montserrat, fontSize = 10.sp),
                    color = UmixYellowBright
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = formattedAmount,
                style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 20.sp),
                color = UmixYellowBright
            )
        }

        Spacer(Modifier.height(18.dp))
        Text(
            text = "Escolha a forma de pagamento",
            style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 15.sp),
            color = UmixTextDark
        )
        Spacer(Modifier.height(10.dp))

        // Opções de pagamento
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            PaymentMethodOption.entries.forEach { option ->
                val selected = method == option
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) UmixNavy else UmixCardYellow)
                        .border(2.dp, if (selected) UmixNavy else UmixDivider, RoundedCornerShape(16.dp))
                        .clickable {
                            method = option
                            currentRecord = null
                        }
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = option.icon,
                        contentDescription = option.label,
                        tint = if (selected) UmixYellowBright else UmixNavy,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = option.label,
                        style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 11.sp),
                        color = if (selected) UmixWhite else UmixTextDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        when (method) {
            PaymentMethodOption.Pix -> {
                UmixTextField(
                    label = "CPF do pagador (opcional em sandbox):",
                    value = cpf,
                    onValueChange = { cpf = it.filter { ch -> ch.isDigit() }.take(11) },
                    placeholder = "00000000000",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Spacer(Modifier.height(16.dp))

                val record = currentRecord
                if (record == null) {
                    UmixButton(
                        text = if (busy) "Gerando PIX…" else "Gerar QR Code PIX ($formattedAmount)",
                        onClick = {
                            if (busy) return@UmixButton
                            busy = true
                            scope.launch {
                                Payments.repository.createPixPayment(user, plan.label, amount, cpf)
                                    .onSuccess { res ->
                                        currentRecord = res
                                        if (res.status == "approved") activatePremium(res)
                                    }
                                    .onFailure {
                                        Toast.makeText(context, it.message ?: "Erro ao gerar PIX", Toast.LENGTH_LONG).show()
                                    }
                                busy = false
                            }
                        }
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(UmixCardYellow)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "PIX Copia e Cola gerado (#${record.mpPaymentId ?: record.id.take(8)})",
                            style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 13.sp),
                            color = UmixTextDark
                        )
                        Text(
                            text = record.qrCode ?: "Código PIX indisponível",
                            style = TextStyle(fontFamily = Mono, fontSize = 10.sp),
                            color = UmixTextSoft,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(CircleShape)
                                    .background(UmixNavy)
                                    .clickable {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("PIX uMix", record.qrCode.orEmpty()))
                                        Toast.makeText(context, "Código PIX copiado!", Toast.LENGTH_SHORT).show()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, tint = UmixYellowBright, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copiar código", style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 12.sp), color = UmixYellowBright)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(CircleShape)
                                    .background(UmixButtonYellow)
                                    .clickable(enabled = !busy) {
                                        busy = true
                                        scope.launch {
                                            Payments.repository.checkPaymentStatus(record)
                                                .onSuccess { checked ->
                                                    currentRecord = checked
                                                    if (checked.status == "approved") {
                                                        activatePremium(checked)
                                                    } else {
                                                        Toast.makeText(context, "Status atual: ${checked.status}", Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                                .onFailure {
                                                    Toast.makeText(context, it.message ?: "Erro ao verificar PIX", Toast.LENGTH_SHORT).show()
                                                }
                                            busy = false
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = UmixInk, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Já paguei", style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 12.sp), color = UmixInk)
                                }
                            }
                        }
                    }
                }
            }

            PaymentMethodOption.Card -> {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    UmixTextField(
                        label = "Número do cartão:",
                        value = cardNumber,
                        onValueChange = { cardNumber = it.filter { ch -> ch.isDigit() }.take(16) },
                        placeholder = "0000 0000 0000 0000",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    UmixTextField(
                        label = "Nome impresso no cartão:",
                        value = holderName,
                        onValueChange = { holderName = it }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        UmixTextField(
                            label = "Validade (MMAA):",
                            value = expiry,
                            onValueChange = { expiry = it.filter { ch -> ch.isDigit() }.take(4) },
                            placeholder = "1229",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        UmixTextField(
                            label = "CVV:",
                            value = cvv,
                            onValueChange = { cvv = it.filter { ch -> ch.isDigit() }.take(4) },
                            placeholder = "123",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    UmixTextField(
                        label = "CPF do titular:",
                        value = cpf,
                        onValueChange = { cpf = it.filter { ch -> ch.isDigit() }.take(11) },
                        placeholder = "00000000000",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )

                    if (plan == PremiumPlan.Yearly) {
                        Text("Parcelamento (até 12x):", style = UmixText.FieldLabel, modifier = Modifier.padding(start = 10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1, 3, 6, 12).forEach { count ->
                                val selected = installments == count
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (selected) UmixNavy else UmixCardYellow)
                                        .clickable { installments = count }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "${count}x",
                                        style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 12.sp),
                                        color = if (selected) UmixYellowBright else UmixTextDark
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    UmixButton(
                        text = if (busy) "Processando…" else "Pagar $formattedAmount",
                        onClick = {
                            if (busy) return@UmixButton
                            if (cardNumber.length < 13 || holderName.isBlank() || expiry.length != 4 || cvv.length < 3 || cpf.length != 11) {
                                Toast.makeText(context, "Preencha todos os dados do cartão e CPF válido (11 dígitos)", Toast.LENGTH_SHORT).show()
                                return@UmixButton
                            }
                            val currentYearTwoDigits = java.util.Calendar.getInstance()[java.util.Calendar.YEAR] % 100
                            val expMonth = expiry.take(2).toIntOrNull() ?: 0
                            val expYear = expiry.drop(2).toIntOrNull() ?: 0
                            if (expMonth !in 1..12 || expYear < currentYearTwoDigits) {
                                Toast.makeText(context, "Data de validade do cartão inválida ou expirada", Toast.LENGTH_SHORT).show()
                                return@UmixButton
                            }
                            busy = true
                            scope.launch {
                                Payments.repository.createCardPayment(
                                    user = user,
                                    planName = plan.label,
                                    amount = amount,
                                    cardNumber = cardNumber,
                                    holderName = holderName,
                                    expMonth = expMonth,
                                    expYear = expYear,
                                    cvv = cvv,
                                    cpf = cpf,
                                    installments = if (plan == PremiumPlan.Yearly) installments else 1
                                ).onSuccess { res ->
                                    currentRecord = res
                                    if (res.status == "approved") {
                                        activatePremium(res)
                                    } else {
                                        Toast.makeText(context, "Pagamento em processamento (${res.status})", Toast.LENGTH_LONG).show()
                                    }
                                }.onFailure {
                                    Toast.makeText(context, it.message ?: "Pagamento recusado", Toast.LENGTH_LONG).show()
                                }
                                busy = false
                            }
                        }
                    )
                }
            }

            PaymentMethodOption.MercadoPagoPro -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(UmixCardYellow)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Checkout Pro — Mercado Livre / Mercado Pago",
                        style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 14.sp),
                        color = UmixTextDark
                    )
                    Text(
                        text = "Você será redirecionado ao ambiente seguro do Mercado Pago para pagar com saldo Mercado Livre, boleto, débito ou cartão.",
                        style = TextStyle(fontFamily = Montserrat, fontSize = 12.sp, lineHeight = 17.sp),
                        color = UmixTextSoft
                    )
                    val record = currentRecord
                    if (record == null) {
                        UmixButton(
                            text = if (busy) "Abrindo Mercado Pago…" else "Ir para Mercado Pago ($formattedAmount)",
                            onClick = {
                                if (busy) return@UmixButton
                                busy = true
                                scope.launch {
                                    Payments.repository.createCheckoutProPreference(user, plan.label, amount)
                                        .onSuccess { res ->
                                            currentRecord = res
                                            res.checkoutUrl?.let { url ->
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
                                                }
                                            }
                                        }
                                        .onFailure {
                                            Toast.makeText(context, it.message ?: "Erro ao iniciar Checkout Pro", Toast.LENGTH_LONG).show()
                                        }
                                    busy = false
                                }
                            }
                        )
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(CircleShape)
                                    .background(UmixNavy)
                                    .clickable {
                                        record.checkoutUrl?.let { url ->
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.OpenInBrowser, contentDescription = null, tint = UmixYellowBright, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Reabrir link", style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 12.sp), color = UmixYellowBright)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(CircleShape)
                                    .background(UmixButtonYellow)
                                    .clickable(enabled = !busy) {
                                        busy = true
                                        scope.launch {
                                            Payments.repository.checkPaymentStatus(record)
                                                .onSuccess { checked ->
                                                    currentRecord = checked
                                                    if (checked.status == "approved") activatePremium(checked)
                                                }
                                            busy = false
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Confirmar pagamento", style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 12.sp), color = UmixInk)
                            }
                        }
                    }
                }
            }
        }

        if (busy) {
            Spacer(Modifier.height(16.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = UmixNavy)
            }
        }
    }
}
