package org.handel.incheki.controller;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.handel.incheki.service.impl.StripeCheckoutService;
import org.handel.incheki.service.impl.StripeGateway;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/webhooks/stripe")
@RequiredArgsConstructor
public class StripeWebhookController {
    private final StripeGateway stripeGateway;
    private final StripeCheckoutService stripeCheckoutService;

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Recibir eventos firmados de Stripe")
    public ResponseEntity<Void> recibirEvento(
            @RequestBody byte[] rawBody,
            @RequestHeader("Stripe-Signature") String signature) {
        var event = stripeGateway.verificarYLeerEvento(
                new String(rawBody, java.nio.charset.StandardCharsets.UTF_8), signature);
        stripeCheckoutService.procesarEvento(event);
        return ResponseEntity.ok().build();
    }
}
