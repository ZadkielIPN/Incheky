package org.handel.incheki.service.impl;

import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.net.RequestOptions;
import com.stripe.param.checkout.SessionCreateParams;
import lombok.RequiredArgsConstructor;
import org.handel.incheki.dtos.response.CheckoutSessionResponse;
import org.handel.incheki.dtos.response.PedidoResponse;
import org.handel.incheki.enums.EstadoPagoPedido;
import org.handel.incheki.model.PagoPedido;
import org.handel.incheki.service.PedidoService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.RoundingMode;

@Service
@RequiredArgsConstructor
public class StripeCheckoutService {
    private final PagoPedidoPersistenceService persistence;
    private final PedidoService pedidoService;
    private final StripeGateway stripeGateway;

    @Value("${app.stripe.success-url}")
    private String successUrl;

    @Value("${app.stripe.cancel-url}")
    private String cancelUrl;

    public CheckoutSessionResponse crearCheckout(Long clienteId, Long pedidoId) {
        stripeGateway.validarConfiguracionCheckout();
        PagoPedidoPersistenceService.CheckoutPreparation prepared =
                persistence.prepararCheckout(clienteId, pedidoId);
        if (prepared.existingUrl() != null) {
            return CheckoutSessionResponse.builder()
                    .pedidoId(prepared.pedidoId())
                    .checkoutUrl(prepared.existingUrl())
                    .expiresAt(prepared.expiresAt())
                    .build();
        }
        long amount = prepared.importe().setScale(2, RoundingMode.UNNECESSARY)
                .movePointRight(2).longValueExact();
        Session session = stripeGateway.crearSesion(
                prepared.pedidoId(),
                prepared.pagoId(),
                amount,
                prepared.expirationEpochSecond(),
                successUrl,
                cancelUrl);
        return persistence.registrarCheckout(
                prepared.pagoId(), session.getId(), session.getUrl(),
                session.getPaymentIntent());
    }

    @Transactional
    public PedidoResponse cancelarPedido(Long clienteId, Long pedidoId) {
        PagoPedido pago = persistence.buscarPagoParaCancelacion(clienteId, pedidoId);
        if (pago != null) {
            if (pago.getEstado() == EstadoPagoPedido.CREANDO_CHECKOUT) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "El pago se está iniciando; inténtalo de nuevo cuando termine.");
            }
            if (pago.getEstado() == EstadoPagoPedido.CHECKOUT_ABIERTO) {
                stripeGateway.expirarSesion(pago.getStripeSessionId());
                persistence.marcarCheckoutExpirado(pago.getId());
            } else if (pago.getEstado() != EstadoPagoPedido.CHECKOUT_EXPIRADO) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "El pedido no puede cancelarse por su estado de pago.");
            }
        }
        return pedidoService.cancelar(clienteId, pedidoId);
    }

    public void procesarEvento(org.handel.incheki.service.StripeEventData event) {
        persistence.procesarEvento(event);
    }
}
