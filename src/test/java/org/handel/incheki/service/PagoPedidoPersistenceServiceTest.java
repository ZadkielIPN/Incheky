package org.handel.incheki.service;

import org.handel.incheki.enums.EstadoPagoPedido;
import org.handel.incheki.enums.EstadoPedido;
import org.handel.incheki.model.*;
import org.handel.incheki.repository.*;
import org.handel.incheki.service.impl.PagoPedidoPersistenceService;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PagoPedidoPersistenceServiceTest {
    private final PagoPedidoRepository pagoRepository = mock(PagoPedidoRepository.class);
    private final PedidoRepository pedidoRepository = mock(PedidoRepository.class);
    private final ReservaStockRepository reservaRepository = mock(ReservaStockRepository.class);
    private final TransicionPedidoRepository transicionRepository = mock(TransicionPedidoRepository.class);
    private final JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
    private final PagoPedidoPersistenceService service = new PagoPedidoPersistenceService(
            pagoRepository, pedidoRepository, reservaRepository, transicionRepository, jdbcTemplate);

    @Test
    void preparaCheckoutConTotalPersistidoYExtiendeLaReservaPorLaDuracionDeStripe() {
        Pedido pedido = pendingOrder();
        ReservaStock reserva = ReservaStock.builder().pedido(pedido).liberada(false).build();
        when(pedidoRepository.findByIdForUpdate(44L)).thenReturn(Optional.of(pedido));
        when(pagoRepository.findFirstByPedidoIdOrderByIdDesc(44L)).thenReturn(Optional.empty());
        when(reservaRepository.findByPedidoIdAndLiberadaFalse(44L)).thenReturn(List.of(reserva));
        when(pagoRepository.saveAndFlush(any(PagoPedido.class))).thenAnswer(invocation -> {
            PagoPedido pago = invocation.getArgument(0);
            pago.setId(9L);
            return pago;
        });

        PagoPedidoPersistenceService.CheckoutPreparation prepared = service.prepararCheckout(12L, 44L);

        assertEquals(9L, prepared.pagoId());
        assertEquals(new BigDecimal("125.50"), prepared.importe());
        ArgumentCaptor<PagoPedido> pagoCaptor = ArgumentCaptor.forClass(PagoPedido.class);
        verify(pagoRepository).saveAndFlush(pagoCaptor.capture());
        assertEquals("mxn", pagoCaptor.getValue().getMoneda());
        assertEquals(pedido.getExpiresAt(), reserva.getExpiresAt());
        assertEquals(EstadoPagoPedido.CREANDO_CHECKOUT, pagoCaptor.getValue().getEstado());
        assertTrue(prepared.expiresAt().isAfter(LocalDateTime.now(ZoneId.of("America/Mexico_City"))
                .plusMinutes(30)));
    }

    @Test
    void ignoraDeFormaIdempotenteUnEventoYaRegistrado() {
        when(jdbcTemplate.update(anyString(), any(), any(), any())).thenReturn(0);

        assertFalse(service.procesarEvento(new StripeEventData(
                "evt-repeat", "checkout.session.completed", "cs_1", "9",
                "pi_1", "paid", 12550L, "mxn", null)));

        verifyNoInteractions(pagoRepository, pedidoRepository, transicionRepository);
    }

    @Test
    void confirmaPedidoSoloConPagoVerificadoYImporteMonedaCoincidentes() {
        Pedido pedido = pendingOrder();
        PagoPedido pago = payment(pedido, EstadoPagoPedido.CHECKOUT_ABIERTO);
        when(jdbcTemplate.update(anyString(), any(), any(), any())).thenReturn(1);
        when(pagoRepository.findById(9L)).thenReturn(Optional.of(pago));
        when(pagoRepository.findFirstByPedidoIdOrderByIdDesc(44L)).thenReturn(Optional.of(pago));
        when(pagoRepository.findByIdForUpdate(9L)).thenReturn(Optional.of(pago));
        when(pedidoRepository.findByIdForUpdate(44L)).thenReturn(Optional.of(pedido));
        when(reservaRepository.findByPedidoIdAndLiberadaFalse(44L))
                .thenReturn(List.of(ReservaStock.builder().liberada(false).build()));

        assertTrue(service.procesarEvento(new StripeEventData(
                "evt-paid", "checkout.session.completed", "cs_1", "9",
                "pi_1", "paid", 12550L, "mxn", null)));

        assertEquals(EstadoPedido.PAGADO, pedido.getEstado());
        assertEquals(EstadoPagoPedido.PAGADO, pago.getEstado());
        verify(transicionRepository).save(argThat(t -> t.getEstadoNuevo() == EstadoPedido.PAGADO));
    }

    @Test
    void noReactivaUnPedidoExpiradoAnteUnPagoTardio() {
        Pedido pedido = pendingOrder();
        pedido.setEstado(EstadoPedido.EXPIRADO);
        PagoPedido pago = payment(pedido, EstadoPagoPedido.CHECKOUT_EXPIRADO);
        when(jdbcTemplate.update(anyString(), any(), any(), any())).thenReturn(1);
        when(pagoRepository.findById(9L)).thenReturn(Optional.of(pago));
        when(pagoRepository.findByIdForUpdate(9L)).thenReturn(Optional.of(pago));
        when(pagoRepository.findFirstByPedidoIdOrderByIdDesc(44L)).thenReturn(Optional.of(pago));
        when(pedidoRepository.findByIdForUpdate(44L)).thenReturn(Optional.of(pedido));

        service.procesarEvento(new StripeEventData(
                "evt-late", "checkout.session.completed", "cs_1", "9",
                "pi_1", "paid", 12550L, "mxn", null));

        assertEquals(EstadoPedido.EXPIRADO, pedido.getEstado());
        assertEquals(EstadoPagoPedido.REQUIERE_CONCILIACION, pago.getEstado());
        verify(transicionRepository, never()).save(any());
    }

    @Test
    void noConfirmaPagoConImporteIncorrecto() {
        Pedido pedido = pendingOrder();
        PagoPedido pago = payment(pedido, EstadoPagoPedido.CHECKOUT_ABIERTO);
        when(jdbcTemplate.update(anyString(), any(), any(), any())).thenReturn(1);
        when(pagoRepository.findById(9L)).thenReturn(Optional.of(pago));
        when(pagoRepository.findByIdForUpdate(9L)).thenReturn(Optional.of(pago));
        when(pagoRepository.findFirstByPedidoIdOrderByIdDesc(44L)).thenReturn(Optional.of(pago));
        when(pedidoRepository.findByIdForUpdate(44L)).thenReturn(Optional.of(pedido));

        service.procesarEvento(new StripeEventData(
                "evt-amount", "checkout.session.completed", "cs_1", "9",
                "pi_1", "paid", 100L, "mxn", null));

        assertEquals(EstadoPedido.PENDIENTE_PAGO, pedido.getEstado());
        assertEquals(EstadoPagoPedido.REQUIERE_CONCILIACION, pago.getEstado());
    }

    @Test
    void creaNuevoIntentoCuandoCheckoutExpiraYLaReservaSigueActiva() {
        Pedido pedido = pendingOrder();
        PagoPedido expirado = payment(pedido, EstadoPagoPedido.CHECKOUT_EXPIRADO);
        ReservaStock reserva = ReservaStock.builder().pedido(pedido).liberada(false).build();
        when(pedidoRepository.findByIdForUpdate(44L)).thenReturn(Optional.of(pedido));
        when(pagoRepository.findFirstByPedidoIdOrderByIdDesc(44L)).thenReturn(Optional.of(expirado));
        when(reservaRepository.findByPedidoIdAndLiberadaFalse(44L)).thenReturn(List.of(reserva));
        when(pagoRepository.saveAndFlush(any(PagoPedido.class))).thenAnswer(invocation -> {
            PagoPedido nuevo = invocation.getArgument(0);
            nuevo.setId(10L);
            return nuevo;
        });

        PagoPedidoPersistenceService.CheckoutPreparation prepared =
                service.prepararCheckout(12L, 44L);

        assertEquals(10L, prepared.pagoId());
        assertNotEquals(expirado.getId(), prepared.pagoId());
        assertEquals(EstadoPagoPedido.CHECKOUT_EXPIRADO, expirado.getEstado());
        assertEquals(pedido.getExpiresAt(), reserva.getExpiresAt());
        verify(pagoRepository).saveAndFlush(argThat(pago ->
                pago.getEstado() == EstadoPagoPedido.CREANDO_CHECKOUT
                        && pago.getPedido().equals(pedido)));
    }

    @Test
    void mandaAPorConciliarUnPagoTardioDeUnIntentoAnterior() {
        Pedido pedido = pendingOrder();
        PagoPedido intentoAntiguo = payment(pedido, EstadoPagoPedido.CHECKOUT_EXPIRADO);
        PagoPedido intentoNuevo = payment(pedido, EstadoPagoPedido.CHECKOUT_ABIERTO);
        intentoNuevo.setId(10L);
        when(jdbcTemplate.update(anyString(), any(), any(), any())).thenReturn(1);
        when(pagoRepository.findById(9L)).thenReturn(Optional.of(intentoAntiguo));
        when(pagoRepository.findByIdForUpdate(9L)).thenReturn(Optional.of(intentoAntiguo));
        when(pedidoRepository.findByIdForUpdate(44L)).thenReturn(Optional.of(pedido));
        when(pagoRepository.findFirstByPedidoIdOrderByIdDesc(44L)).thenReturn(Optional.of(intentoNuevo));

        service.procesarEvento(new StripeEventData(
                "evt-old-attempt", "checkout.session.completed", "cs_old", "9",
                "pi_old", "paid", 12550L, "mxn", null));

        assertEquals(EstadoPedido.PENDIENTE_PAGO, pedido.getEstado());
        assertEquals(EstadoPagoPedido.REQUIERE_CONCILIACION, intentoAntiguo.getEstado());
        verify(transicionRepository, never()).save(any());
    }

    private Pedido pendingOrder() {
        Cliente cliente = new Cliente();
        cliente.setId(12L);
        return Pedido.builder()
                .id(44L)
                .cliente(cliente)
                .estado(EstadoPedido.PENDIENTE_PAGO)
                .expiresAt(LocalDateTime.now(ZoneId.of("America/Mexico_City")).plusMinutes(20))
                .total(new BigDecimal("125.50"))
                .build();
    }

    private PagoPedido payment(Pedido pedido, EstadoPagoPedido state) {
        return PagoPedido.builder()
                .id(9L)
                .pedido(pedido)
                .estado(state)
                .importe(new BigDecimal("125.50"))
                .moneda("mxn")
                .expiresAt(pedido.getExpiresAt())
                .build();
    }
}
