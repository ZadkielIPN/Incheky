package org.handel.incheki.controller;

import org.handel.incheki.dtos.UsuarioSession;
import org.handel.incheki.dtos.response.PedidoResponse;
import org.handel.incheki.dtos.response.CheckoutSessionResponse;
import org.handel.incheki.enums.Rol;
import org.handel.incheki.service.PedidoService;
import org.handel.incheki.service.impl.StripeCheckoutService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class PedidoControllerTest {
    @Mock
    private PedidoService pedidoService;
    @Mock
    private StripeCheckoutService stripeCheckoutService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(
                new PedidoController(pedidoService, stripeCheckoutService)).build();
    }

    @Test
    void confirmaPedidoParaClienteAutenticado() throws Exception {
        UsuarioSession principal = new UsuarioSession(
                12L, "Ana", "Compradora", "ana@example.com", null, Rol.CLIENTE);
        PedidoResponse response = PedidoResponse.builder().id(44L).clienteId(12L).build();
        when(pedidoService.confirmar(12L, "clave-1")).thenReturn(response);

        mockMvc.perform(post("/api/pedidos/confirmar")
                        .principal(new UsernamePasswordAuthenticationToken(
                                principal, null,
                                List.of(new SimpleGrantedAuthority("ROLE_CLIENTE"))))
                        .header("Idempotency-Key", "clave-1"))
                .andExpect(status().isCreated());
    }

    @Test
    void creaCheckoutParaCompradorAutenticado() throws Exception {
        UsuarioSession principal = new UsuarioSession(
                12L, "Ana", "Compradora", "ana@example.com", null, Rol.CLIENTE);
        when(stripeCheckoutService.crearCheckout(12L, 44L))
                .thenReturn(CheckoutSessionResponse.builder()
                        .pedidoId(44L)
                        .checkoutUrl("https://checkout.stripe.com/test-session")
                        .build());

        mockMvc.perform(post("/api/pedidos/44/checkout-session")
                        .principal(new UsernamePasswordAuthenticationToken(
                                principal, null,
                                List.of(new SimpleGrantedAuthority("ROLE_CLIENTE")))))
                .andExpect(status().isOk());
    }

    @Test
    void rechazaConfirmacionSinAutenticacion() throws Exception {
        mockMvc.perform(post("/api/pedidos/confirmar")
                        .header("Idempotency-Key", "clave-1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rechazaConfirmacionSinClaveIdempotencia() throws Exception {
        UsuarioSession principal = new UsuarioSession(
                12L, "Ana", "Compradora", "ana@example.com", null, Rol.CLIENTE);

        mockMvc.perform(post("/api/pedidos/confirmar")
                        .principal(new UsernamePasswordAuthenticationToken(
                                principal, null,
                                List.of(new SimpleGrantedAuthority("ROLE_CLIENTE")))))
                .andExpect(status().isBadRequest());
    }
}
