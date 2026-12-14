package org.handel.incheki.service.impl;

import lombok.RequiredArgsConstructor;
import org.handel.incheki.dtos.response.CheckoutSessionResponse;
import org.handel.incheki.dtos.response.PagoConciliacionResponse;
import org.handel.incheki.enums.EstadoPagoPedido;
import org.handel.incheki.enums.EstadoPedido;
import org.handel.incheki.exceptions.ResourcesNotFoundException;
import org.handel.incheki.model.PagoPedido;
import org.handel.incheki.model.Pedido;
import org.handel.incheki.model.ReservaStock;
import org.handel.incheki.model.TransicionPedido;
import org.handel.incheki.repository.PagoPedidoRepository;
import org.handel.incheki.repository.PedidoRepository;
import org.handel.incheki.repository.ReservaStockRepository;
import org.handel.incheki.repository.TransicionPedidoRepository;
import org.handel.incheki.service.StripeEventData;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PagoPedidoPersistenceService {
    private static final long CHECKOUT_MINUTES = 31;
    private static final String CURRENCY = "mxn";
    private static final ZoneId ZONE = ZoneId.of("America/Mexico_City");

    private final PagoPedidoRepository pagoRepository;
    private final PedidoRepository pedidoRepository;
    private final ReservaStockRepository reservaRepository;
    private final TransicionPedidoRepository transicionRepository;
    private final JdbcTemplate jdbcTemplate;

    @Transactional
    public CheckoutPreparation prepararCheckout(Long clienteId, Long pedidoId) {
        Pedido pedido = pedidoRepository.findByIdForUpdate(pedidoId)
                .orElseThrow(() -> new ResourcesNotFoundException("Pedido no encontrado."));
        if (!pedido.getCliente().getId().equals(clienteId)) {
            throw new ResourcesNotFoundException("Pedido no encontrado.");
        }
        LocalDateTime now = now();
        if (pedido.getEstado() != EstadoPedido.PENDIENTE_PAGO || !pedido.getExpiresAt().isAfter(now)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El pedido no está disponible para iniciar el pago.");
        }
        if (pedido.getTotal() == null || pedido.getTotal().signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El total del pedido no es válido para procesar el pago.");
        }

        PagoPedido pago = pagoRepository.findFirstByPedidoIdOrderByIdDesc(pedidoId).orElse(null);
        if (pago != null) {
            if (pago.getEstado() == EstadoPagoPedido.CHECKOUT_ABIERTO
                    && pago.getCheckoutUrl() != null
                    && pago.getExpiresAt().isAfter(now)) {
                return CheckoutPreparation.from(pedido, pago);
            }
            if (pago.getEstado() == EstadoPagoPedido.CREANDO_CHECKOUT
                    && pago.getExpiresAt().isAfter(now)) {
                return CheckoutPreparation.from(pedido, pago);
            }
            if (pago.getEstado() != EstadoPagoPedido.CHECKOUT_EXPIRADO) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "El pedido ya tiene un intento de pago que no puede reutilizarse.");
            }
        }

        LocalDateTime expiresAt = now.withNano(0).plusMinutes(CHECKOUT_MINUTES);
        pedido.setExpiresAt(expiresAt);
        pedido.setFechaActualizacion(now);
        pedidoRepository.save(pedido);
        List<ReservaStock> reservas = reservaRepository.findByPedidoIdAndLiberadaFalse(pedidoId);
        if (reservas.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La reserva de inventario del pedido ya no está disponible.");
        }
        reservas.forEach(reserva -> reserva.setExpiresAt(expiresAt));
        reservaRepository.saveAll(reservas);

        pago = PagoPedido.builder()
                .pedido(pedido)
                .estado(EstadoPagoPedido.CREANDO_CHECKOUT)
                .importe(pedido.getTotal())
                .moneda(CURRENCY)
                .importeReembolsado(BigDecimal.ZERO.setScale(2))
                .expiresAt(expiresAt)
                .fechaCreacion(now)
                .fechaActualizacion(now)
                .build();
        pago = pagoRepository.saveAndFlush(pago);
        return CheckoutPreparation.from(pedido, pago);
    }

    @Transactional
    public CheckoutSessionResponse registrarCheckout(Long pagoId, String sessionId, String url,
                                                       String paymentIntentId) {
        PagoPedido pago = pagoRepository.findById(pagoId)
                .orElseThrow(() -> new ResourcesNotFoundException("Intento de pago no encontrado."));
        if (pago.getStripeSessionId() != null && !pago.getStripeSessionId().equals(sessionId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El pedido ya está asociado con otra sesión de pago.");
        }
        pago.setStripeSessionId(sessionId);
        pago.setCheckoutUrl(url);
        if (paymentIntentId != null) {
            pago.setStripePaymentIntentId(paymentIntentId);
        }
        if (pago.getEstado() == EstadoPagoPedido.CREANDO_CHECKOUT) {
            pago.setEstado(EstadoPagoPedido.CHECKOUT_ABIERTO);
        }
        pago.setFechaActualizacion(now());
        pagoRepository.save(pago);
        return CheckoutSessionResponse.builder()
                .pedidoId(pago.getPedido().getId())
                .checkoutUrl(pago.getCheckoutUrl())
                .expiresAt(pago.getExpiresAt())
                .build();
    }

    @Transactional(readOnly = true)
    public PagoPedido buscarPago(Long pedidoId) {
        return pagoRepository.findFirstByPedidoIdOrderByIdDesc(pedidoId).orElse(null);
    }

    @Transactional
    public PagoPedido buscarPagoParaCancelacion(Long clienteId, Long pedidoId) {
        Pedido pedido = pedidoRepository.findByIdForUpdate(pedidoId)
                .orElseThrow(() -> new ResourcesNotFoundException("Pedido no encontrado."));
        if (!pedido.getCliente().getId().equals(clienteId)) {
            throw new ResourcesNotFoundException("Pedido no encontrado.");
        }
        return pagoRepository.findFirstByPedidoIdOrderByIdDesc(pedidoId).orElse(null);
    }

    @Transactional
    public void marcarCheckoutExpirado(Long pagoId) {
        pagoRepository.findById(pagoId).ifPresent(pago -> {
            if (pago.getEstado() == EstadoPagoPedido.CHECKOUT_ABIERTO
                    || pago.getEstado() == EstadoPagoPedido.CREANDO_CHECKOUT) {
                pago.setEstado(EstadoPagoPedido.CHECKOUT_EXPIRADO);
                pago.setCheckoutUrl(null);
                pago.setFechaActualizacion(now());
                pagoRepository.save(pago);
            }
        });
    }

    @Transactional
    public boolean procesarEvento(StripeEventData event) {
        int inserted = jdbcTemplate.update("""
                INSERT IGNORE INTO stripe_webhook_events (event_id, event_type, fecha_procesamiento)
                VALUES (?, ?, ?)
                """, event.id(), event.type(), now());
        if (inserted == 0) {
            return false;
        }

        PagoPedido pago = localizarPago(event);
        if (pago == null) {
            if ("checkout.session.completed".equals(event.type())
                    || "checkout.session.expired".equals(event.type())
                    || ("charge.refunded".equals(event.type()) && event.checkoutAttemptId() != null)) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "No se pudo asociar el evento de Stripe con un intento de pago.");
            }
            return true;
        }

        Pedido pedido = pedidoRepository.findByIdForUpdate(pago.getPedido().getId())
                .orElseThrow(() -> new ResourcesNotFoundException("Pedido asociado al pago no encontrado."));
        pago = pagoRepository.findByIdForUpdate(pago.getId())
                .orElseThrow(() -> new ResourcesNotFoundException("Intento de pago no encontrado."));
        LocalDateTime now = now();
        if ("checkout.session.completed".equals(event.type())) {
            procesarCheckoutCompletado(pago, pedido, event, now);
        } else if ("checkout.session.expired".equals(event.type())) {
            if (pago.getEstado() == EstadoPagoPedido.CHECKOUT_ABIERTO) {
                pago.setEstado(EstadoPagoPedido.CHECKOUT_EXPIRADO);
                pago.setCheckoutUrl(null);
                pago.setFechaActualizacion(now);
            }
        } else if ("charge.refunded".equals(event.type())) {
            procesarReembolso(pago, event, now);
        }
        pagoRepository.save(pago);
        return true;
    }

    private PagoPedido localizarPago(StripeEventData event) {
        if (event.checkoutAttemptId() != null) {
            try {
                return pagoRepository.findById(Long.valueOf(event.checkoutAttemptId())).orElse(null);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        if (event.paymentIntentId() != null) {
            return pagoRepository.findByStripePaymentIntentId(event.paymentIntentId()).orElse(null);
        }
        return null;
    }

    private void procesarCheckoutCompletado(PagoPedido pago, Pedido pedido,
                                             StripeEventData event, LocalDateTime now) {
        if (pago.getStripeSessionId() != null
                && event.checkoutSessionId() != null
                && !pago.getStripeSessionId().equals(event.checkoutSessionId())) {
            pago.setEstado(EstadoPagoPedido.REQUIERE_CONCILIACION);
            pago.setFechaActualizacion(now);
            return;
        }
        if (event.checkoutSessionId() != null) {
            pago.setStripeSessionId(event.checkoutSessionId());
        }
        if (event.paymentIntentId() != null) {
            pago.setStripePaymentIntentId(event.paymentIntentId());
        }
        if (!"paid".equals(event.paymentStatus())) {
            return;
        }
        PagoPedido intentoActual = pagoRepository
                .findFirstByPedidoIdOrderByIdDesc(pedido.getId()).orElse(null);
        if (intentoActual == null || !intentoActual.getId().equals(pago.getId())) {
            pago.setEstado(EstadoPagoPedido.REQUIERE_CONCILIACION);
            pago.setFechaActualizacion(now);
            return;
        }
        boolean matchingAmount = event.amountTotal() != null
                && BigDecimal.valueOf(event.amountTotal(), 2).compareTo(pago.getImporte()) == 0;
        boolean matchingCurrency = CURRENCY.equalsIgnoreCase(event.currency());
        if (pago.getEstado() == EstadoPagoPedido.REEMBOLSADO
                || pago.getEstado() == EstadoPagoPedido.REEMBOLSADO_PARCIAL) {
            pago.setEstado(EstadoPagoPedido.REQUIERE_CONCILIACION);
            pago.setFechaActualizacion(now);
            return;
        }
        if (!matchingAmount || !matchingCurrency
                || pedido.getEstado() != EstadoPedido.PENDIENTE_PAGO
                || !pedido.getExpiresAt().isAfter(now)
                || reservaRepository.findByPedidoIdAndLiberadaFalse(pedido.getId()).isEmpty()) {
            pago.setEstado(EstadoPagoPedido.REQUIERE_CONCILIACION);
            pago.setFechaActualizacion(now);
            return;
        }

        EstadoPedido anterior = pedido.getEstado();
        pedido.setEstado(EstadoPedido.PAGADO);
        pedido.setFechaActualizacion(now);
        pedidoRepository.save(pedido);
        transicionRepository.save(TransicionPedido.builder()
                .pedido(pedido)
                .estadoAnterior(anterior)
                .estadoNuevo(EstadoPedido.PAGADO)
                .fecha(now)
                .motivo("Pago confirmado por Stripe")
                .build());
        pago.setEstado(EstadoPagoPedido.PAGADO);
        pago.setFechaActualizacion(now);
    }

    private void procesarReembolso(PagoPedido pago, StripeEventData event, LocalDateTime now) {
        if (event.amountRefunded() == null || !CURRENCY.equalsIgnoreCase(event.currency())) {
            pago.setEstado(EstadoPagoPedido.REQUIERE_CONCILIACION);
            return;
        }
        BigDecimal reembolsado = BigDecimal.valueOf(event.amountRefunded(), 2);
        if (reembolsado.compareTo(pago.getImporte()) > 0) {
            pago.setEstado(EstadoPagoPedido.REQUIERE_CONCILIACION);
            return;
        }
        reembolsado = reembolsado.max(pago.getImporteReembolsado());
        pago.setImporteReembolsado(reembolsado);
        if (pago.getEstado() != EstadoPagoPedido.REQUIERE_CONCILIACION) {
            pago.setEstado(reembolsado.compareTo(pago.getImporte()) == 0
                    ? EstadoPagoPedido.REEMBOLSADO
                    : EstadoPagoPedido.REEMBOLSADO_PARCIAL);
        }
        pago.setFechaActualizacion(now);
    }

    @Transactional(readOnly = true)
    public List<PagoConciliacionResponse> buscarPagosQueRequierenConciliacion() {
        return pagoRepository.findByEstadoOrderByFechaActualizacionAsc(
                        EstadoPagoPedido.REQUIERE_CONCILIACION).stream()
                .map(pago -> PagoConciliacionResponse.builder()
                        .pagoId(pago.getId())
                        .pedidoId(pago.getPedido().getId())
                        .estado(pago.getEstado())
                        .importe(pago.getImporte())
                        .importeReembolsado(pago.getImporteReembolsado())
                        .moneda(pago.getMoneda())
                        .fechaActualizacion(pago.getFechaActualizacion())
                        .build())
                .toList();
    }

    private LocalDateTime now() {
        return LocalDateTime.now(ZONE);
    }

    public record CheckoutPreparation(
            Long pagoId,
            Long pedidoId,
            BigDecimal importe,
            LocalDateTime expiresAt,
            String existingUrl) {
        private static CheckoutPreparation from(Pedido pedido, PagoPedido pago) {
            return new CheckoutPreparation(pago.getId(), pedido.getId(), pago.getImporte(),
                    pago.getExpiresAt(), pago.getCheckoutUrl());
        }

        public long expirationEpochSecond() {
            return expiresAt.atZone(ZONE).toEpochSecond();
        }
    }
}
