package org.handel.incheki.service;

import org.handel.incheki.service.impl.StripeGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;

class StripeGatewayTest {
    private static final String WEBHOOK_SECRET = "whsec_test_value_not_a_real_secret";
    private final StripeGateway gateway = new StripeGateway();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(gateway, "webhookSecret", WEBHOOK_SECRET);
    }

    @Test
    void aceptaEventoCheckoutConFirmaValidaSobreElCuerpoOriginal() throws Exception {
        String payload = """
                {"id":"evt_123","object":"event","api_version":"2026-11-18.endive","created":1740000000,
                 "data":{"object":{"id":"cs_test_123","object":"checkout.session",
                 "metadata":{"checkoutAttemptId":"9"},"payment_status":"paid",
                 "amount_total":12550,"currency":"mxn","payment_intent":"pi_123"}},
                 "livemode":false,"pending_webhooks":1,"type":"checkout.session.completed"}
                """;
        long timestamp = Instant.now().getEpochSecond();
        String signature = signature(payload, timestamp);

        StripeEventData event = gateway.verificarYLeerEvento(payload, signature);

        assertEquals("evt_123", event.id());
        assertEquals("9", event.checkoutAttemptId());
        assertEquals(12550L, event.amountTotal());
        assertEquals("pi_123", event.paymentIntentId());
    }

    @Test
    void rechazaFirmaInvalida() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> gateway.verificarYLeerEvento("{\"id\":\"evt_1\"}", "t=1,v1=invalid"));

        assertEquals(400, error.getStatusCode().value());
    }

    private String signature(String payload, long timestamp) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(WEBHOOK_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] digest = mac.doFinal((timestamp + "." + payload).getBytes(StandardCharsets.UTF_8));
        return "t=" + timestamp + ",v1=" + HexFormat.of().formatHex(digest);
    }
}
