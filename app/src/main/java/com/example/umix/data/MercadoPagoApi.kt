package com.example.umix.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Integração REST oficial com a API do Mercado Pago (Grupo Mercado Livre):
 * - PIX (`POST /v1/payments`)
 * - Cartão de Crédito (`POST /v1/card_tokens` + `POST /v1/payments`)
 * - Checkout Pro (`POST /checkout/preferences`)
 * - Consulta de status (`GET /v1/payments/{id}`)
 */
interface MercadoPagoApi {
    @POST("v1/payments")
    suspend fun createPayment(
        @Header("Authorization") bearerToken: String,
        @Header("X-Idempotency-Key") idempotencyKey: String,
        @Body request: MpCreatePaymentRequest
    ): MpPaymentResponse

    @GET("v1/payments/{id}")
    suspend fun getPayment(
        @Header("Authorization") bearerToken: String,
        @Path("id") paymentId: Long
    ): MpPaymentResponse

    @POST("v1/card_tokens")
    suspend fun createCardToken(
        @Query("public_key") publicKey: String,
        @Body request: MpCardTokenRequest
    ): MpCardTokenResponse

    @POST("checkout/preferences")
    suspend fun createPreference(
        @Header("Authorization") bearerToken: String,
        @Body request: MpPreferenceRequest
    ): MpPreferenceResponse
}

object MercadoPagoModule {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    val api: MercadoPagoApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.mercadopago.com/")
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(MercadoPagoApi::class.java)
    }
}

@Serializable
data class MpCreatePaymentRequest(
    @SerialName("transaction_amount") val transactionAmount: Double,
    val description: String,
    @SerialName("payment_method_id") val paymentMethodId: String,
    val installments: Int = 1,
    val token: String? = null,
    val payer: MpPayer
)

@Serializable
data class MpPayer(
    val email: String,
    @SerialName("first_name") val firstName: String? = null,
    @SerialName("last_name") val lastName: String? = null,
    val identification: MpIdentification? = null
)

@Serializable
data class MpIdentification(
    val type: String = "CPF",
    val number: String
)

@Serializable
data class MpPaymentResponse(
    val id: Long,
    val status: String,
    @SerialName("status_detail") val statusDetail: String? = null,
    @SerialName("payment_method_id") val paymentMethodId: String? = null,
    @SerialName("transaction_amount") val transactionAmount: Double? = null,
    @SerialName("point_of_interaction") val pointOfInteraction: MpPointOfInteraction? = null
)

@Serializable
data class MpPointOfInteraction(
    @SerialName("transaction_data") val transactionData: MpTransactionData? = null
)

@Serializable
data class MpTransactionData(
    @SerialName("qr_code") val qrCode: String? = null,
    @SerialName("qr_code_base64") val qrCodeBase64: String? = null,
    @SerialName("ticket_url") val ticketUrl: String? = null
)

@Serializable
data class MpCardTokenRequest(
    @SerialName("card_number") val cardNumber: String,
    @SerialName("expiration_month") val expirationMonth: Int,
    @SerialName("expiration_year") val expirationYear: Int,
    @SerialName("security_code") val securityCode: String,
    val cardholder: MpCardholder
)

@Serializable
data class MpCardholder(
    val name: String,
    val identification: MpIdentification
)

@Serializable
data class MpCardTokenResponse(
    val id: String
)

@Serializable
data class MpPreferenceRequest(
    val items: List<MpPreferenceItem>,
    val payer: MpPayer? = null,
    @SerialName("external_reference") val externalReference: String? = null
)

@Serializable
data class MpPreferenceItem(
    val title: String,
    val quantity: Int = 1,
    @SerialName("currency_id") val currencyId: String = "BRL",
    @SerialName("unit_price") val unitPrice: Double
)

@Serializable
data class MpPreferenceResponse(
    val id: String,
    @SerialName("init_point") val initPoint: String? = null,
    @SerialName("sandbox_init_point") val sandboxInitPoint: String? = null
)
