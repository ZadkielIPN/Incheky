package org.handel.incheki.controller;

import org.handel.incheki.service.StripeEventData;
import org.handel.incheki.service.impl.StripeCheckoutService;
import org.handel.incheki.service.impl.StripeGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class StripeWebhookControllerTest {
    @Mock
    private StripeGateway stripeGateway;
    @Mock
    private StripeCheckoutService checkoutService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(
                new StripeWebhookController(stripeGateway, checkoutService)).build();
    }

    @Test
    void validaFirmaYProcesaElEventoAntesDeResponder() throws Exception {
        String payload = "{\"id\":\"evt_1\"}";
        StripeEventData event = new StripeEventData(
                "evt_1", "checkout.session.completed", "cs_1", "9",
                "pi_1", "paid", 12550L, "mxn", null);
        when(stripeGateway.verificarYLeerEvento(payload, "signature")).thenReturn(event);

        mockMvc.perform(post("/api/webhooks/stripe")
                        .contentType("application/json")
                        .header("Stripe-Signature", "signature")
                        .content(payload))
                .andExpect(status().isOk());

        verify(checkoutService).procesarEvento(event);
    }

    @Test
    void exigeLaCabeceraDeFirmaDeStripe() throws Exception {
        mockMvc.perform(post("/api/webhooks/stripe")
                        .contentType("application/json")
                        .content("{\"id\":\"evt_1\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(checkoutService);
    }
}
