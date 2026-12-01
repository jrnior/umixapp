package com.example.umix.data

import com.example.umix.BuildConfig
import com.google.firebase.firestore.Query
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

/**
 * Repositório de pagamentos: integra a API do Mercado Pago (Mercado Livre) com a persistência
 * dos pedidos no Cloud Firestore (ou em sessão caso o Firebase ainda não esteja configurado).
 */
interface PaymentRepository {
    val hasMercadoPagoCredentials: Boolean
    val payments: StateFlow<List<PaymentRecord>>

    suspend fun createPixPayment(user: UserProfile, planName: String, amount: Double, cpf: String): Result<PaymentRecord>
    suspend fun createCardPayment(
        user: UserProfile,
        planName: String,
        amount: Double,
        cardNumber: String,
        holderName: String,
        expMonth: Int,
        expYear: Int,
        cvv: String,
        cpf: String,
        installments: Int
    ): Result<PaymentRecord>
    suspend fun createCheckoutProPreference(user: UserProfile, planName: String, amount: Double): Result<PaymentRecord>
    suspend fun checkPaymentStatus(record: PaymentRecord): Result<PaymentRecord>
    suspend fun listAllPayments(): Result<List<PaymentRecord>>
    suspend fun approvePaymentManually(paymentId: String): Result<PaymentRecord>
}

object Payments {
    val repository: PaymentRepository = DefaultPaymentRepository
}

object DefaultPaymentRepository : PaymentRepository {
    private val mpApi get() = MercadoPagoModule.api
    private val accessToken get() = BuildConfig.MERCADO_PAGO_ACCESS_TOKEN.trim()
    private val publicKey get() = BuildConfig.MERCADO_PAGO_PUBLIC_KEY.trim()

    override val hasMercadoPagoCredentials: Boolean
        get() = accessToken.isNotBlank()

    private val sessionPayments = MutableStateFlow(
        listOf(
            PaymentRecord(
                id = "pay_seed_1",
                uid = "uid_junior",
                userEmail = "junior@umix.com",
                username = "junior",
                plan = "Anual",
                method = "PIX (Mercado Pago)",
                amount = 150.0,
                status = "approved",
                mpPaymentId = "8841200311",
                createdAt = System.currentTimeMillis() - 172_800_000
            )
        )
    )
    override val payments: StateFlow<List<PaymentRecord>> = sessionPayments.asStateFlow()

    override suspend fun createPixPayment(
        user: UserProfile,
        planName: String,
        amount: Double,
        cpf: String
    ): Result<PaymentRecord> = try {
        val cleanCpf = cpf.filter { it.isDigit() }
        if (hasMercadoPagoCredentials) {
            val response = mpApi.createPayment(
                bearerToken = "Bearer $accessToken",
                idempotencyKey = UUID.randomUUID().toString(),
                request = MpCreatePaymentRequest(
                    transactionAmount = amount,
                    description = "uMix Premium - Plano $planName",
                    paymentMethodId = "pix",
                    payer = MpPayer(
                        email = user.email,
                        firstName = user.firstName.ifBlank { "Usuário" },
                        lastName = user.name.substringAfter(' ', "").ifBlank { user.firstName.ifBlank { "uMix" } },
                        identification = if (cleanCpf.length == 11) MpIdentification("CPF", cleanCpf) else null
                    )
                )
            )
            val record = PaymentRecord(
                id = UUID.randomUUID().toString(),
                uid = user.uid,
                userEmail = user.email,
                username = user.username,
                plan = planName,
                method = "PIX (Mercado Pago)",
                amount = amount,
                status = response.status,
                mpPaymentId = response.id.toString(),
                qrCode = response.pointOfInteraction?.transactionData?.qrCode,
                checkoutUrl = response.pointOfInteraction?.transactionData?.ticketUrl
            )
            persistPayment(record)
            if (record.status == "approved" && user.uid.isNotBlank()) {
                grantPremiumStatus(user.uid)
            }
            Result.success(record)
        } else {
            // Modo Sandbox local quando MERCADO_PAGO_ACCESS_TOKEN ainda não foi preenchido
            val simId = (1000000000L..9999999999L).random().toString()
            val fakePix = "00020126580014BR.GOV.BCB.PIX0136umix-mercadopago-$simId" +
                "5204000053039865405${"%.2f".format(amount).replace(",", ".")}5802BR5913UMIX PREMIUM6009SAO PAULO62070503***6304ABCD"
            val record = PaymentRecord(
                id = UUID.randomUUID().toString(),
                uid = user.uid,
                userEmail = user.email,
                username = user.username,
                plan = planName,
                method = "PIX (Mercado Pago Sandbox)",
                amount = amount,
                status = "pending",
                mpPaymentId = simId,
                qrCode = fakePix
            )
            persistPayment(record)
            Result.success(record)
        }
    } catch (e: Exception) {
        Result.failure(AccountException(extractMpError(e, "Erro ao gerar PIX no Mercado Pago")))
    }

    override suspend fun createCardPayment(
        user: UserProfile,
        planName: String,
        amount: Double,
        cardNumber: String,
        holderName: String,
        expMonth: Int,
        expYear: Int,
        cvv: String,
        cpf: String,
        installments: Int
    ): Result<PaymentRecord> = try {
        val digitsCard = cardNumber.filter { it.isDigit() }
        val cleanCpf = cpf.filter { it.isDigit() }
        val paymentMethodId = guessCardBrand(digitsCard)
        val effectiveInstallments = if (planName.equals("Anual", ignoreCase = true)) installments.coerceIn(1, 12) else 1
        if (hasMercadoPagoCredentials && publicKey.isNotBlank()) {
            val tokenResponse = mpApi.createCardToken(
                publicKey = publicKey,
                request = MpCardTokenRequest(
                    cardNumber = digitsCard,
                    expirationMonth = expMonth,
                    expirationYear = if (expYear < 100) 2000 + expYear else expYear,
                    securityCode = cvv,
                    cardholder = MpCardholder(
                        name = holderName.trim(),
                        identification = MpIdentification("CPF", cleanCpf)
                    )
                )
            )
            val response = mpApi.createPayment(
                bearerToken = "Bearer $accessToken",
                idempotencyKey = UUID.randomUUID().toString(),
                request = MpCreatePaymentRequest(
                    transactionAmount = amount,
                    description = "uMix Premium - Plano $planName",
                    paymentMethodId = paymentMethodId,
                    installments = effectiveInstallments,
                    token = tokenResponse.id,
                    payer = MpPayer(
                        email = user.email,
                        firstName = user.firstName.ifBlank { "Usuário" },
                        identification = MpIdentification("CPF", cleanCpf)
                    )
                )
            )
            val record = PaymentRecord(
                id = UUID.randomUUID().toString(),
                uid = user.uid,
                userEmail = user.email,
                username = user.username,
                plan = planName,
                method = "Cartão ${paymentMethodId.uppercase()} (Mercado Pago)",
                amount = amount,
                status = response.status,
                mpPaymentId = response.id.toString()
            )
            persistPayment(record)
            if (record.status == "approved" && user.uid.isNotBlank()) {
                grantPremiumStatus(user.uid)
            }
            Result.success(record)
        } else if (hasMercadoPagoCredentials && publicKey.isBlank()) {
            Result.failure(AccountException("Configure MERCADO_PAGO_PUBLIC_KEY no local.properties para tokenizar cartão"))
        } else {
            val record = PaymentRecord(
                id = UUID.randomUUID().toString(),
                uid = user.uid,
                userEmail = user.email,
                username = user.username,
                plan = planName,
                method = "Cartão ${paymentMethodId.uppercase()} (Sandbox)",
                amount = amount,
                status = "approved",
                mpPaymentId = (1000000000L..9999999999L).random().toString()
            )
            persistPayment(record)
            if (user.uid.isNotBlank()) {
                grantPremiumStatus(user.uid)
            }
            Result.success(record)
        }
    } catch (e: Exception) {
        Result.failure(AccountException(extractMpError(e, "Erro ao processar cartão no Mercado Pago")))
    }

    override suspend fun createCheckoutProPreference(
        user: UserProfile,
        planName: String,
        amount: Double
    ): Result<PaymentRecord> = try {
        if (hasMercadoPagoCredentials) {
            val pref = mpApi.createPreference(
                bearerToken = "Bearer $accessToken",
                request = MpPreferenceRequest(
                    items = listOf(
                        MpPreferenceItem(
                            title = "uMix Premium ($planName)",
                            quantity = 1,
                            currencyId = "BRL",
                            unitPrice = amount
                        )
                    ),
                    payer = MpPayer(email = user.email, firstName = user.firstName.ifBlank { "Usuário" }),
                    externalReference = "${user.uid}_${System.currentTimeMillis()}"
                )
            )
            val url = if (accessToken.startsWith("TEST-")) {
                pref.sandboxInitPoint ?: pref.initPoint
            } else {
                pref.initPoint ?: pref.sandboxInitPoint
            }
            val record = PaymentRecord(
                id = UUID.randomUUID().toString(),
                uid = user.uid,
                userEmail = user.email,
                username = user.username,
                plan = planName,
                method = "Checkout Pro (Mercado Pago)",
                amount = amount,
                status = "pending",
                mpPaymentId = pref.id,
                checkoutUrl = url
            )
            persistPayment(record)
            Result.success(record)
        } else {
            val record = PaymentRecord(
                id = UUID.randomUUID().toString(),
                uid = user.uid,
                userEmail = user.email,
                username = user.username,
                plan = planName,
                method = "Checkout Pro (Mercado Livre Sandbox)",
                amount = amount,
                status = "pending",
                mpPaymentId = "pref_${UUID.randomUUID().toString().take(8)}",
                checkoutUrl = "https://www.mercadopago.com.br"
            )
            persistPayment(record)
            Result.success(record)
        }
    } catch (e: Exception) {
        Result.failure(AccountException(extractMpError(e, "Erro ao criar Checkout Pro no Mercado Pago")))
    }

    override suspend fun checkPaymentStatus(record: PaymentRecord): Result<PaymentRecord> = try {
        val mpId = record.mpPaymentId?.toLongOrNull()
        val updated = if (hasMercadoPagoCredentials && mpId != null) {
            val remote = mpApi.getPayment("Bearer $accessToken", mpId)
            record.copy(status = remote.status)
        } else {
            record.copy(status = "approved")
        }
        persistPayment(updated)
        if (updated.status == "approved" && record.status != "approved" && record.uid.isNotBlank()) {
            grantPremiumStatus(record.uid)
        }
        Result.success(updated)
    } catch (e: Exception) {
        Result.failure(AccountException(extractMpError(e, "Erro ao consultar status no Mercado Pago")))
    }

    override suspend fun listAllPayments(): Result<List<PaymentRecord>> {
        if (!FirebaseRuntime.isConfigured) {
            return Result.success(sessionPayments.value.sortedByDescending { it.createdAt })
        }
        return try {
            val snap = FirebaseRuntime.firestore.collection("payments")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .awaitResult()
            val list = snap.documents.map { d ->
                PaymentRecord(
                    id = d.id,
                    uid = d.getString("uid") ?: "",
                    userEmail = d.getString("userEmail") ?: "",
                    username = d.getString("username") ?: "",
                    plan = d.getString("plan") ?: "",
                    method = d.getString("method") ?: "",
                    amount = d.getDouble("amount") ?: 0.0,
                    status = d.getString("status") ?: "pending",
                    mpPaymentId = d.getString("mpPaymentId"),
                    qrCode = d.getString("qrCode"),
                    checkoutUrl = d.getString("checkoutUrl"),
                    createdAt = d.getLong("createdAt") ?: 0L
                )
            }
            sessionPayments.value = list
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun approvePaymentManually(paymentId: String): Result<PaymentRecord> {
        val current = sessionPayments.value.firstOrNull { it.id == paymentId }
            ?: return Result.failure(AccountException("Pagamento não encontrado"))
        val updated = current.copy(status = "approved")
        persistPayment(updated)
        if (current.uid.isNotBlank()) {
            grantPremiumStatus(current.uid)
        }
        return Result.success(updated)
    }

    private suspend fun grantPremiumStatus(uid: String) {
        val user = Accounts.repository.listAllUsers().getOrNull()?.firstOrNull { it.uid == uid }
        val isAdmin = user?.isAdmin ?: false
        val isBanned = user?.isBanned ?: false
        Accounts.repository.updateUserFlags(
            uid = uid,
            isPremium = true,
            isAdmin = isAdmin,
            isBanned = isBanned
        )
    }

    private suspend fun persistPayment(record: PaymentRecord) {
        sessionPayments.update { list -> listOf(record) + list.filterNot { it.id == record.id } }
        if (FirebaseRuntime.isConfigured) {
            runCatching {
                FirebaseRuntime.firestore.collection("payments").document(record.id).set(
                    mapOf(
                        "uid" to record.uid,
                        "userEmail" to record.userEmail,
                        "username" to record.username,
                        "plan" to record.plan,
                        "method" to record.method,
                        "amount" to record.amount,
                        "status" to record.status,
                        "mpPaymentId" to record.mpPaymentId,
                        "qrCode" to record.qrCode,
                        "checkoutUrl" to record.checkoutUrl,
                        "createdAt" to record.createdAt
                    )
                ).awaitResult()
            }
        }
    }

    private fun extractMpError(e: Throwable, fallback: String): String {
        if (e is retrofit2.HttpException) {
            val errorJson = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
            if (!errorJson.isNullOrBlank()) {
                runCatching {
                    val obj = org.json.JSONObject(errorJson)
                    if (obj.has("message") && obj.getString("message").isNotBlank()) {
                        return "Mercado Pago: ${obj.getString("message")}"
                    }
                    if (obj.has("cause")) {
                        val causeArr = obj.getJSONArray("cause")
                        if (causeArr.length() > 0) {
                            val firstCause = causeArr.getJSONObject(0)
                            if (firstCause.has("description")) {
                                return "Mercado Pago: ${firstCause.getString("description")}"
                            }
                        }
                    }
                }
            }
            return "Mercado Pago: $fallback (HTTP ${e.code()})"
        }
        return e.message ?: fallback
    }

    private fun guessCardBrand(digits: String): String = when {
        digits.startsWith("4") -> "visa"
        digits.startsWith("5") || digits.startsWith("2") -> "master"
        digits.startsWith("34") || digits.startsWith("37") -> "amex"
        else -> "elo"
    }
}
