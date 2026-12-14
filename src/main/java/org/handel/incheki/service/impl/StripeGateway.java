package org.handel.incheki.service.impl;

import com.stripe.exception.SignatureVerificationException;
import com.stripe.exception.StripeException;
import com.stripe.model.Charge;
import com.stripe.model.Event;
import com.stripe.model.PaymentIntent;
import com.stripe.model.StripeObject;
import com.stripe.model.checkout.Session;
import com.stripe.net.RequestOptions;
import com.stripe.net.Webhook;
import com.stripe.param.checkout.SessionCreateParams;
import lombok.RequiredArgsConstructor;
import org.handel.incheki.service.StripeEventData;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class StripeGateway {
    @Value("${app.stripe.secret-key:}")
    private String secretKey;

    @Value("${app.stripe.webhook-secret:}")
    private String webhookSecret;

    public Session crearSesion(Long pedidoId, Long pagoId, long importe,
                               long expiresAt, String successUrl, String cancelUrl) {
        requireApiKey();
        SessionCreateParams params = SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.PAYMENT)
                .setSuccessUrl(successUrl)
                .setCancelUrl(cancelUrl)
                .setClientReferenceId(pedidoId.toString())
                .setExpiresAt(expiresAt)
                .addAllowedPaymentMethodType(SessionCreateParams.AllowedPaymentMethodType.CARD)
                .addLineItem(SessionCreateParams.LineItem.builder()
                        .setQuantity(1L)
                        .setPriceData(SessionCreateParams.LineItem.PriceData.builder()
                                .setCurrency("mxn")
                                .setUnitAmount(importe)
                                .setProductData(SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                        .setName("Pedido Incheky #" + pedidoId)
                                        .build())
                                .build())
                        .build())
                .putMetadata("checkoutAttemptId", pagoId.toString())
                .setPaymentIntentData(SessionCreateParams.PaymentIntentData.builder()
                        .putMetadata("checkoutAttemptId", pagoId.toString())
                        .build())
                .build();
        try {
            return Session.create(params, RequestOptions.builder()
                    .setApiKey(secretKey)
                    .setIdempotencyKey("incheky-checkout-" + pagoId)
                    .build());
        } catch (StripeException exception) {
            throw unavailable();
        }
    }

    public void validarConfiguracionCheckout() {
        requireApiKey();
    }

    public void expirarSesion(String sessionId) {
        requireApiKey();
        try {
            RequestOptions options = RequestOptions.builder()
                    .setApiKey(secretKey)
                    .setConnectTimeout(3_000)
                    .setReadTimeout(10_000)
                    .build();
            Session session = Session.retrieve(sessionId, options);
            if ("expired".equals(session.getStatus())) {
                return;
            }
            if (!"open".equals(session.getStatus())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "La sesión de pago ya fue completada y no puede cancelarse.");
            }
            session.expire(options);
        } catch (StripeException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudo cerrar la sesión de pago. El pedido no fue cancelado.");
        }
    }

    public StripeEventData verificarYLeerEvento(String payload, String signature) {
        if (webhookSecret == null || webhookSecret.isBlank()) {
            throw unavailable();
        }
        Event event;
        try {
            event = Webhook.constructEvent(payload, signature, webhookSecret);
        } catch (SignatureVerificationException | RuntimeException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Firma o contenido de webhook inválido.");
        }

        StripeObject object = event.getDataObjectDeserializer().getObject()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "No se pudo interpretar el evento de Stripe."));
        if ("checkout.session.completed".equals(event.getType())
                || "checkout.session.expired".equals(event.getType())) {
            if (!(object instanceof Session session)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Evento Checkout inválido.");
            }
            Map<String, String> metadata = session.getMetadata();
            return new StripeEventData(
                    event.getId(), event.getType(), session.getId(),
                    metadata == null ? null : metadata.get("checkoutAttemptId"),
                    session.getPaymentIntent(), session.getPaymentStatus(),
                    session.getAmountTotal(), session.getCurrency(), null);
        }
        if ("charge.refunded".equals(event.getType()) && object instanceof Charge charge) {
            String attemptId = null;
            if (charge.getPaymentIntent() != null) {
                requireApiKey();
                try {
                    PaymentIntent intent = PaymentIntent.retrieve(charge.getPaymentIntent(),
                            RequestOptions.builder().setApiKey(secretKey).build());
                    Map<String, String> metadata = intent.getMetadata();
                    attemptId = metadata == null ? null : metadata.get("checkoutAttemptId");
                } catch (StripeException exception) {
                    throw unavailable();
                }
            }
            return new StripeEventData(event.getId(), event.getType(), null, attemptId,
                    charge.getPaymentIntent(), null, null, charge.getCurrency(),
                    charge.getAmountRefunded());
        }
        return new StripeEventData(event.getId(), event.getType(), null, null,
                null, null, null, null, null);
    }

    private void requireApiKey() {
        if (secretKey == null || secretKey.isBlank()) {
            throw unavailable();
        }
    }

    private ResponseStatusException unavailable() {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "El servicio de pago no está configurado o no se encuentra disponible.");
    }
}
