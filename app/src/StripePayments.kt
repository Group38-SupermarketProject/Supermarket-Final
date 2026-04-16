import com.stripe.Stripe
import com.stripe.model.PaymentIntent
import com.stripe.param.PaymentIntentCreateParams

object StripePayments {
    init {
        Stripe.apiKey = "sk_test_51TMSaADbWEjONSdMeisM1n3DqGswyr81s6JfDMjjdHz4nNIoYhhCG7MUGHxGwor2mMDBvua1cizSZyXzojY7aDbx00n2vnpWNB"
    }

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

    fun getPaymentIntent(id: String): PaymentIntent =
        PaymentIntent.retrieve(id)
}
