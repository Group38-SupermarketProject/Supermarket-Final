import com.stripe.Stripe
import com.stripe.model.PaymentIntent
import com.stripe.param.PaymentIntentCreateParams

object StripePayments {
    init {
        Stripe.apiKey = System.getenv("STRIPE_SECRET_KEY")
    }

    fun createPaymentIntent(amountPence: Long): PaymentIntent {
        val params = PaymentIntentCreateParams.builder()
            .setAmount(amountPence)
            .setCurrency("gbp")
            .setAutomaticPaymentMethods(
                PaymentIntentCreateParams.AutomaticPaymentMethods.builder()
                    .setEnabled(true)
                    .build()
            )
            .build()

        return PaymentIntent.create(params)
    }

    fun getPaymentIntent(id: String): PaymentIntent =
        PaymentIntent.retrieve(id)
}
