package org.handel.incheki.service;

public record StripeEventData(
        String id,
        String type,
        String checkoutSessionId,
        String checkoutAttemptId,
        String paymentIntentId,
        String paymentStatus,
        Long amountTotal,
        String currency,
        Long amountRefunded) {
}
