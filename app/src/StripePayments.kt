import com.stripe.Stripe
import com.stripe.model.PaymentIntent
import com.stripe.model.Refund
import com.stripe.param.PaymentIntentCreateParams

/**
 * Functions to Handle all interactions with the Stripe API, including:
 * - Creating payment intents for checkout
 * - Retrieving payment intent details
 * - Issuing refunds
 *
 * The API key is configured once during object initialization.
 */
object StripePayments {
    init {
        Stripe.apiKey = "sk_test_51TMSaADbWEjONSdMeisM1n3DqGswyr81s6JfDMjjdHz4nNIoYhhCG7MUGHxGwor2mMDBvua1cizSZyXzojY7aDbx00n2vnpWNB"
    }

    /**
     * Creates a Stripe PaymentIntent for the given amount.
     *
     * @param amountInPence The payment amount in pence
     * @return The created PaymentIntent
     */
    fun createPaymentIntent(amountInPence: Long): PaymentIntent {
        val params = PaymentIntentCreateParams.builder()
            .setAmount(amountInPence)
            .setCurrency("gbp")
            .setAutomaticPaymentMethods(
                PaymentIntentCreateParams.AutomaticPaymentMethods.builder()
                    .setEnabled(true)
                    .build(),
            )
            .build()

        return PaymentIntent.create(params)
    }

    /**
     * Retrieves an existing PaymentIntent from Stripe.
     *
     * @param id The PaymentIntent ID returned during creation.
     * @return The corresponding PaymentIntent
     */
    fun getPaymentIntent(id: String): PaymentIntent =
        PaymentIntent.retrieve(id)

    /**
     * Issues a full or partial refund for a completed payment.
     *
     * @param paymentIntent_id The ID of the PaymentIntent to refund.
     * @param amountInPence Optional partial refund amount in pence.
     *
     * If no amount is provided, Stripe refunds the full payment.
     */
    fun makeRefund(paymentIntent_id: String, amountInPence: Long? = null) {
        if (amountInPence == null) {
            Refund.create(
                mapOf(
                    "payment_intent" to paymentIntent_id,
                ),
            )
        } else {
            Refund.create(
                mapOf(
                    "payment_intent" to paymentIntent_id,
                    "amount" to amountInPence,
                ),
            )
        }
    }
}
