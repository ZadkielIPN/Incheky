package org.handel.incheki.service.impl;

import lombok.RequiredArgsConstructor;
import org.handel.incheki.dtos.response.DetallePedidoResponse;
import org.handel.incheki.dtos.response.PedidoResponse;
import org.handel.incheki.enums.EstadoPedido;
import org.handel.incheki.exceptions.ResourcesNotFoundException;
import org.handel.incheki.model.*;
import org.handel.incheki.repository.*;
import org.handel.incheki.service.PedidoService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PedidoServiceImpl implements PedidoService {
    private final ClienteRepository clienteRepository;
    private final CarritoRepository carritoRepository;
    private final ProductoRepository productoRepository;
    private final PedidoRepository pedidoRepository;
    private final ReservaStockRepository reservaStockRepository;
    private final TransicionPedidoRepository transicionPedidoRepository;
    private final SucursalRepository sucursalRepository;

    @Value("${app.pedidos.reservation-minutes:30}")
    private long reservationMinutes;

    @Override
    @Transactional
    public PedidoResponse confirmar(Long clienteId, String confirmacionKey) {
        String key = validateKey(confirmacionKey);
        Pedido existente = pedidoRepository
                .findByClienteIdAndConfirmacionKey(clienteId, key)
                .orElse(null);
        if (existente != null) {
            return toResponse(existente);
        }

        Cliente cliente = clienteRepository.findById(clienteId)
                .filter(Cliente::isActivo)
                .filter(Cliente::isEmailVerificado)
                .orElseThrow(() -> new ResourcesNotFoundException("Cliente no encontrado o no disponible."));
        Carrito carrito = carritoRepository.findByClienteIdForUpdate(clienteId)
                .orElseThrow(() -> new ResourcesNotFoundException("No existe un carrito."));
        if (carrito.getDetalles().isEmpty()) {
            throw new IllegalArgumentException("El carrito debe incluir al menos un producto.");
        }

        Sucursal sucursal = resolveSucursal(cliente);
        LocalDateTime now = now();
        Pedido pedido = Pedido.builder()
                .cliente(cliente)
                .sucursal(sucursal)
                .confirmacionKey(key)
                .estado(EstadoPedido.PENDIENTE_PAGO)
                .fechaCreacion(now)
                .fechaActualizacion(now)
                .expiresAt(now.plusMinutes(reservationMinutes))
                .subtotal(BigDecimal.ZERO)
                .descuentoPromociones(BigDecimal.ZERO)
                .descuentoLealtad(BigDecimal.ZERO)
                .descuentoPuntos(BigDecimal.ZERO)
                .impuestoImporte(BigDecimal.ZERO)
                .total(BigDecimal.ZERO)
                .puntosUtilizados(0)
                .puntosGanados(0)
                .detalles(new ArrayList<>())
                .build();

        pedidoRepository.save(pedido);

        BigDecimal subtotalPromociones = BigDecimal.ZERO;
        BigDecimal descuentoPromociones = BigDecimal.ZERO;
        for (DetalleCarrito item : carrito.getDetalles()) {
            Producto producto = productoRepository.findByIdForUpdate(item.getProducto().getId())
                    .orElseThrow(() -> new ResourcesNotFoundException("Producto no encontrado."));
            if (!producto.isActivo()) {
                throw new IllegalArgumentException("El producto " + producto.getNombre() + " está inactivo.");
            }
            if (producto.getStock() < item.getCantidad()) {
                throw new IllegalArgumentException("Stock insuficiente para " + producto.getNombre() + ".");
            }

            Promocion promocion = getPromocionActiva(producto);
            BigDecimal porcentaje = promocion == null
                    ? BigDecimal.ZERO
                    : promocion.getPorcentajeDescuento();
            BigDecimal subtotal = producto.getPrecio()
                    .multiply(BigDecimal.valueOf(item.getCantidad()))
                    .setScale(2, RoundingMode.HALF_UP);
            BigDecimal descuento = subtotal.multiply(porcentaje)
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            BigDecimal total = subtotal.subtract(descuento).setScale(2, RoundingMode.HALF_UP);

            DetallePedido detalle = DetallePedido.builder()
                    .pedido(pedido)
                    .producto(producto)
                    .promocion(promocion)
                    .cantidad(item.getCantidad())
                    .precioUnitario(producto.getPrecio().setScale(2, RoundingMode.HALF_UP))
                    .porcentajeDescuento(porcentaje.setScale(2, RoundingMode.HALF_UP))
                    .descuentoImporte(descuento)
                    .impuestoImporte(BigDecimal.ZERO.setScale(2))
                    .subtotal(subtotal)
                    .total(total)
                    .build();
            pedido.addDetalle(detalle);

            ReservaStock reserva = ReservaStock.builder()
                    .pedido(pedido)
                    .producto(producto)
                    .cantidad(item.getCantidad())
                    .expiresAt(pedido.getExpiresAt())
                    .liberada(false)
                    .fechaCreacion(now)
                    .build();
            reservaStockRepository.save(reserva);

            producto.setStock(producto.getStock() - item.getCantidad());
            productoRepository.save(producto);
            subtotalPromociones = subtotalPromociones.add(total);
            descuentoPromociones = descuentoPromociones.add(descuento);
        }

        BigDecimal descuentoLealtad = subtotalPromociones
                .multiply(cliente.getNivelLealtad().getDescuentoPorcentaje())
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal total = subtotalPromociones.subtract(descuentoLealtad)
                .max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);
        pedido.setSubtotal(subtotalPromociones.add(descuentoPromociones).setScale(2, RoundingMode.HALF_UP));
        pedido.setDescuentoPromociones(descuentoPromociones.setScale(2, RoundingMode.HALF_UP));
        pedido.setDescuentoLealtad(descuentoLealtad.setScale(2, RoundingMode.HALF_UP));
        pedido.setTotal(total);

        transicionPedidoRepository.save(TransicionPedido.builder()
                .pedido(pedido)
                .estadoAnterior(null)
                .estadoNuevo(EstadoPedido.PENDIENTE_PAGO)
                .fecha(now)
                .usuario(cliente)
                .motivo("Confirmación de carrito")
                .build());

        pedidoRepository.save(pedido);
        carrito.getDetalles().clear();
        carrito.setFechaActualizacion(now);
        carritoRepository.save(carrito);
        return toResponse(pedido);
    }

    @Override
    @Transactional(readOnly = true)
    public PedidoResponse findById(Long clienteId, Long pedidoId) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new ResourcesNotFoundException("Pedido no encontrado."));
        if (!pedido.getCliente().getId().equals(clienteId)) {
            throw new ResourcesNotFoundException("Pedido no encontrado.");
        }
        return toResponse(pedido);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PedidoResponse> findByCliente(Long clienteId) {
        return pedidoRepository.findByClienteIdOrderByFechaCreacionDesc(clienteId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public PedidoResponse cancelar(Long clienteId, Long pedidoId) {
        Pedido pedido = pedidoRepository.findByIdForUpdate(pedidoId)
                .orElseThrow(() -> new ResourcesNotFoundException("Pedido no encontrado."));
        if (!pedido.getCliente().getId().equals(clienteId)) {
            throw new ResourcesNotFoundException("Pedido no encontrado.");
        }
        if (pedido.getEstado() != EstadoPedido.PENDIENTE_PAGO) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El pedido no puede cancelarse en su estado actual.");
        }
        liberarReservas(pedido, EstadoPedido.CANCELADO, "Cancelación por el cliente", clienteId);
        return toResponse(pedido);
    }

    @Scheduled(fixedDelayString = "${app.pedidos.expiration-cleanout-ms:60000}")
    @Transactional
    public void expirarReservas() {
        LocalDateTime now = now();
        List<Pedido> pedidos = pedidoRepository.findExpired(EstadoPedido.PENDIENTE_PAGO, now);
        for (Pedido pedido : pedidos) {
            Pedido locked = pedidoRepository.findByIdForUpdate(pedido.getId()).orElse(pedido);
            if (locked.getEstado() == EstadoPedido.PENDIENTE_PAGO) {
                liberarReservas(locked, EstadoPedido.EXPIRADO,
                        "Expiración automática de reserva", null);
            }
        }
    }

    private void liberarReservas(Pedido pedido, EstadoPedido nuevoEstado,
                                 String motivo, Long usuarioId) {
        EstadoPedido anterior = pedido.getEstado();
        for (ReservaStock reserva : reservaStockRepository.findByPedidoIdAndLiberadaFalse(pedido.getId())) {
            Producto producto = productoRepository.findByIdForUpdate(reserva.getProducto().getId())
                    .orElseThrow(() -> new ResourcesNotFoundException("Producto no encontrado."));
            producto.setStock(producto.getStock() + reserva.getCantidad());
            productoRepository.save(producto);
            reserva.setLiberada(true);
            reservaStockRepository.save(reserva);
        }
        pedido.setEstado(nuevoEstado);
        pedido.setFechaActualizacion(now());
        pedidoRepository.save(pedido);
        Usuario usuario = usuarioId == null ? null : clienteRepository.findById(usuarioId).orElse(null);
        transicionPedidoRepository.save(TransicionPedido.builder()
                .pedido(pedido)
                .estadoAnterior(anterior)
                .estadoNuevo(nuevoEstado)
                .fecha(now())
                .usuario(usuario)
                .motivo(motivo)
                .build());
    }

    private Sucursal resolveSucursal(Cliente cliente) {
        Sucursal sucursal = cliente.getSucursal();
        if (sucursal != null && sucursal.isActiva()) {
            return sucursalRepository.findByIdAndActivaTrue(sucursal.getId())
                    .orElseThrow(() -> new ResourcesNotFoundException("La sucursal no está disponible."));
        }
        return sucursalRepository.findByIdAndActivaTrue(1L)
                .orElseThrow(() -> new ResourcesNotFoundException("La sucursal principal no está disponible."));
    }

    private String validateKey(String key) {
        if (key == null || key.trim().isEmpty()) {
            throw new IllegalArgumentException("La clave de confirmación es obligatoria.");
        }
        String trimmed = key.trim();
        if (trimmed.length() > 64) {
            throw new IllegalArgumentException("La clave de confirmación excede 64 caracteres.");
        }
        return trimmed;
    }

    private Promocion getPromocionActiva(Producto producto) {
        LocalDate hoy = LocalDate.now(ZoneId.of("America/Mexico_City"));
        return producto.getPromociones().stream()
                .filter(p -> p.isActiva()
                        && !p.getFechaInicio().isAfter(hoy)
                        && (p.getFechaFin() == null || !p.getFechaFin().isBefore(hoy)))
                .max(Comparator.comparing(Promocion::getPorcentajeDescuento))
                .orElse(null);
    }

    private PedidoResponse toResponse(Pedido pedido) {
        List<DetallePedidoResponse> detalles = pedido.getDetalles().stream()
                .map(d -> DetallePedidoResponse.builder()
                        .productoId(d.getProducto().getId())
                        .productoNombre(d.getProducto().getNombre())
                        .cantidad(d.getCantidad())
                        .precioUnitario(d.getPrecioUnitario())
                        .porcentajeDescuento(d.getPorcentajeDescuento())
                        .descuentoImporte(d.getDescuentoImporte())
                        .impuestoImporte(d.getImpuestoImporte())
                        .subtotal(d.getSubtotal())
                        .total(d.getTotal())
                        .build())
                .toList();
        return PedidoResponse.builder()
                .id(pedido.getId())
                .clienteId(pedido.getCliente().getId())
                .sucursalId(pedido.getSucursal().getId())
                .estado(pedido.getEstado())
                .fechaCreacion(pedido.getFechaCreacion())
                .fechaActualizacion(pedido.getFechaActualizacion())
                .expiresAt(pedido.getExpiresAt())
                .detalles(detalles)
                .subtotal(pedido.getSubtotal())
                .descuentoPromociones(pedido.getDescuentoPromociones())
                .descuentoLealtad(pedido.getDescuentoLealtad())
                .descuentoPuntos(pedido.getDescuentoPuntos())
                .impuestoImporte(pedido.getImpuestoImporte())
                .total(pedido.getTotal())
                .build();
    }

    private LocalDateTime now() {
        return LocalDateTime.now(ZoneId.of("America/Mexico_City"));
    }
}
